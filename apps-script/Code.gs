/**
 * Kalakshetra booking approvals, run from a Google Sheet.
 *
 * Pending bookings are pulled into the sheet. The owner types Approve or Reject in the
 * Action column, and the script writes the decision back to Firestore.
 *
 * There is no service account key anywhere. The script authenticates as whoever
 * authorises it, using ScriptApp.getOAuthToken() with the datastore scope. That account
 * must have Editor or Owner on the Firebase project. Because this is server-side access
 * with Google credentials, it bypasses the security rules, which is why the app itself
 * can stay locked down and unable to confirm its own bookings.
 */

const PROJECT_ID = 'kalakshetra-app';
const FIRESTORE = 'https://firestore.googleapis.com/v1/projects/' + PROJECT_ID +
  '/databases/(default)/documents';

const SHEET_NAME = 'Bookings';

// Column order in the sheet. Booking ID must stay first: it is the key used to match
// a row back to its Firestore document.
const HEADERS = [
  'Booking ID',
  'Submitted',
  'Type',
  'Name',
  'WhatsApp',
  'Programme',
  'Event date',
  'Slot',
  'Amount',
  'Payment date',
  'Status',
  'Action',
  'Last synced'
];

const COL = {};
HEADERS.forEach(function (name, index) {
  COL[name] = index + 1;
});

/** Adds the Kalakshetra menu when the sheet opens. */
function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('Kalakshetra')
    .addItem('Refresh bookings', 'syncFromFirestore')
    .addItem('Apply approvals', 'applyApprovals')
    .addSeparator()
    .addItem('Check events', 'checkEvents')
    .addItem('Seed events', 'seedEvents')
    .addToUi();
}

/**
 * Installs the one trigger this app actually needs: payment recovery.
 *
 * Run once from the editor. Existing triggers are cleared first so running it twice
 * does not stack duplicates.
 *
 * reconcileUnpaidBookings catches money that arrived while the app was closing, and
 * releaseExpiredHolds gives back seats reserved by payments that were abandoned.
 *
 * reconcileUnpaidBookings catches money that arrived while the app was closing. The
 * booking is created before payment and confirmed by the app reporting the signature
 * back; if the app dies in between, the payment succeeded at Razorpay but the booking
 * still reads "pending". This asks Razorpay directly and confirms it.
 *
 * The sheet-approval triggers are deliberately absent: payments confirm bookings
 * automatically now, so nothing is waiting to be approved by hand.
 */
function installTriggers() {
  ScriptApp.getProjectTriggers().forEach(function (trigger) {
    ScriptApp.deleteTrigger(trigger);
  });

  ScriptApp.newTrigger('reconcileUnpaidBookings').timeBased().everyHours(1).create();

  // Runs more often than reconciliation: a seat held by an abandoned payment should
  // come back within minutes, not hours.
  ScriptApp.newTrigger('releaseExpiredHolds').timeBased().everyMinutes(15).create();
}

// ---------------------------------------------------------------- pull

/** Pulls bookings into the sheet, adding new rows and refreshing statuses. */
function syncFromFirestore() {
  const sheet = getSheet();
  const documents = listDocuments('bookings');

  const existingRows = {};
  const lastRow = sheet.getLastRow();

  if (lastRow > 1) {
    const ids = sheet.getRange(2, COL['Booking ID'], lastRow - 1, 1).getValues();
    ids.forEach(function (row, index) {
      if (row[0]) {
        existingRows[row[0]] = index + 2;
      }
    });
  }

  const newRows = [];

  documents.forEach(function (doc) {
    const booking = readFields(doc);
    const id = booking.bookingId || lastPathSegment(doc.name);
    const rowIndex = existingRows[id];

    if (rowIndex) {
      // Only the status is refreshed. Anything the owner typed is left alone.
      sheet.getRange(rowIndex, COL['Status']).setValue(booking.status || '');
      return;
    }

    newRows.push([
      id,
      booking.createdAt ? new Date(Number(booking.createdAt)) : '',
      readableType(booking.bookingType),
      booking.fullName || '',
      booking.phoneNumber || '',
      booking.programName || booking.eventType || '',
      booking.eventDate || '',
      booking.selectedTimeSlot || '',
      booking.totalAmount || 0,
      booking.paymentDate || '',
      booking.status || '',
      '',
      new Date()
    ]);
  });

  if (newRows.length > 0) {
    sheet
      .getRange(sheet.getLastRow() + 1, 1, newRows.length, HEADERS.length)
      .setValues(newRows);
  }

  applyActionValidation(sheet);
}

// ---------------------------------------------------------------- push

/**
 * Writes every pending Approve/Reject back to Firestore, then clears the Action cell
 * so the same decision is never applied twice.
 */
function applyApprovals() {
  const sheet = getSheet();
  const lastRow = sheet.getLastRow();

  if (lastRow < 2) {
    return;
  }

  const rows = sheet.getRange(2, 1, lastRow - 1, HEADERS.length).getValues();

  rows.forEach(function (row, index) {
    const rowNumber = index + 2;
    const bookingId = row[COL['Booking ID'] - 1];
    const action = String(row[COL['Action'] - 1] || '').trim().toLowerCase();

    if (!bookingId || !action) {
      return;
    }

    if (action !== 'approve' && action !== 'reject') {
      return;
    }

    const status = action === 'approve' ? 'confirmed' : 'cancelled';

    try {
      const booking = readFields(getDocument('bookings/' + bookingId));

      patchDocument('bookings/' + bookingId, { status: { stringValue: status } });

      if (action === 'approve') {
        onApproved(booking);
      } else {
        onRejected(booking);
      }

      sheet.getRange(rowNumber, COL['Status']).setValue(status);
      sheet.getRange(rowNumber, COL['Action']).clearContent();
      sheet.getRange(rowNumber, COL['Last synced']).setValue(new Date());
    } catch (error) {
      sheet.getRange(rowNumber, COL['Status']).setValue('ERROR: ' + error.message);
    }
  });
}

/** Membership approvals also grant the membership on the user document. */
function onApproved(booking) {
  const type = booking.bookingType;

  if (type !== 'karaoke_membership' && type !== 'karaoke_monthly') {
    return;
  }

  const paidAt = Date.now();
  const nextDue = addOneMonth(paidAt);

  const fields = {
    lastPaymentAt: { integerValue: String(paidAt) },
    nextPaymentDueAt: { integerValue: String(nextDue) }
  };

  if (type === 'karaoke_membership') {
    fields.karaokeBatchMember = { booleanValue: true };
    fields.karaokeBatchId = { stringValue: booking.batchId || '' };
    fields.admissionFeePaid = { booleanValue: true };
    fields.membershipStartedAt = { integerValue: String(paidAt) };
  }

  patchDocument('users/' + booking.userId, fields);
}

/** Rejecting an event registration gives the held seat back. */
function onRejected(booking) {
  if (booking.bookingType !== 'event_participation') {
    return;
  }

  const counterId = booking.eventId + '_' +
    dateKey(Number(booking.eventDateMillis)) + '_' + booking.slotId;

  let counter;

  try {
    counter = readFields(getDocument('eventCounters/' + counterId));
  } catch (error) {
    return; // No counter to decrement.
  }

  const fields = {
    count: { integerValue: String(Math.max(0, Number(counter.count || 0) - 1)) }
  };

  if (booking.gender === 'male') {
    fields.maleCount = {
      integerValue: String(Math.max(0, Number(counter.maleCount || 0) - 1))
    };
  } else if (booking.gender === 'female') {
    fields.femaleCount = {
      integerValue: String(Math.max(0, Number(counter.femaleCount || 0) - 1))
    };
  }

  patchDocument('eventCounters/' + counterId, fields);
}

// ---------------------------------------------------------------- events

/**
 * The "events" collection, written from here rather than typed into the console.
 *
 * This exists because the security rules read events/{eventId} to verify a booking's
 * price and seat limit. If a document is missing, or if baseAmount or a slot limit was
 * entered as text instead of a number, every registration is denied with "Missing or
 * insufficient permissions" while the app still looks healthy: EventRepository quietly
 * falls back to its local copy when the collection fails to load.
 *
 * Writing the type tags explicitly is the whole point. Keep in step with
 * data/source/EventDataSource.kt and firestore/events.seed.json.
 */
function eventSeed() {
  return {
    'aarkum-paadam': {
      title: str('Aarkum Paadam'),
      description: str('Live music program with YouTube streaming, open to all.'),
      day: str('Every Sunday'),
      time: str('10:00 AM - 1:00 PM and 2:00 PM - 5:00 PM'),
      location: str('Main Stage'),
      category: str('Live Stream'),
      live: bool(true),
      bookable: bool(true),
      baseAmount: int(100),
      recurrence: str('weekly'),
      dayOfWeek: int(1),
      weekOfMonth: int(0),
      sortOrder: int(1),
      imageUrl: str(''),
      slots: map({
        slot1: map({ label: str('10:00 AM - 1:00 PM'), limit: int(15) }),
        slot2: map({ label: str('2:00 PM - 5:00 PM'), limit: int(20) })
      })
    },

    ganamela: {
      title: str('Ganamela'),
      description: str('Monthly music gathering with a limited performer line-up.'),
      day: str('Every 2nd Saturday'),
      time: str('2:00 PM - 5:00 PM'),
      location: str('Main Stage'),
      category: str('Monthly'),
      live: bool(false),
      bookable: bool(true),
      baseAmount: int(600),
      recurrence: str('monthly_nth_weekday'),
      dayOfWeek: int(7),
      weekOfMonth: int(2),
      sortOrder: int(2),
      imageUrl: str(''),
      slots: map({
        slot1: map({
          label: str('2:00 PM - 5:00 PM'),
          limit: int(10),
          maleLimit: int(6),
          femaleLimit: int(4)
        })
      })
    },

    'special-event': {
      title: str('Special Event'),
      description: str('Occasional special programs with limited participation.'),
      day: str('Announced monthly'),
      time: str('2:00 PM - 5:00 PM'),
      location: str('Main Stage'),
      category: str('Special'),
      live: bool(false),
      bookable: bool(true),
      baseAmount: int(600),
      recurrence: str('on_request'),
      dayOfWeek: int(0),
      weekOfMonth: int(0),
      sortOrder: int(3),
      imageUrl: str(''),
      slots: map({
        slot1: map({ label: str('2:00 PM - 5:00 PM'), limit: int(10) })
      })
    },

    'kelkkatha-shabdam': {
      title: str('Kelkkatha Shabdam'),
      description: str('One hour interview program, recorded for broadcast.'),
      day: str('By appointment'),
      time: str('1 hour'),
      location: str('Studio'),
      category: str('Interview'),
      live: bool(false),
      bookable: bool(true),
      baseAmount: int(5000),
      recurrence: str('on_request'),
      dayOfWeek: int(0),
      weekOfMonth: int(0),
      sortOrder: int(4),
      imageUrl: str(''),
      slots: map({
        slot1: map({ label: str('1 hour session'), limit: int(1) })
      })
    }
  };
}

/**
 * Writes every seed event, creating documents that are missing and correcting the types
 * on ones that already exist. Safe to run more than once.
 */
function seedEvents() {
  const seed = eventSeed();
  const written = [];

  Object.keys(seed).forEach(function (eventId) {
    patchDocument('events/' + eventId, seed[eventId]);
    written.push(eventId);
  });

  const message = 'Wrote ' + written.length + ' events: ' + written.join(', ');
  Logger.log(message);
  return message;
}

/**
 * Reports what the "events" collection actually contains, without changing anything.
 *
 * Checks the three things the security rules depend on: the document exists, baseAmount
 * is a number, and every slot carries a numeric limit. Run this first to confirm a
 * booking failure really is the events data before writing anything.
 */
function checkEvents() {
  const seed = eventSeed();
  const problems = [];

  Object.keys(seed).forEach(function (eventId) {
    let doc;

    try {
      doc = getDocument('events/' + eventId);
    } catch (error) {
      problems.push(eventId + ': document is missing');
      return;
    }

    const fields = (doc && doc.fields) || {};

    if (!fields.baseAmount) {
      problems.push(eventId + ': baseAmount is missing');
    } else if (!('integerValue' in fields.baseAmount)) {
      problems.push(
        eventId + ': baseAmount is ' + Object.keys(fields.baseAmount)[0] +
        ', the rules need integerValue'
      );
    }

    // EventRepository orders by sortOrder, and a Firestore orderBy silently excludes
    // documents that lack the field. A missing sortOrder hides the event from the app
    // entirely, which sends it to the local fallback and denies bookings just the same.
    if (!fields.sortOrder) {
      problems.push(eventId + ': sortOrder is missing, the app will not list this event');
    } else if (!('integerValue' in fields.sortOrder)) {
      problems.push(
        eventId + ': sortOrder is ' + Object.keys(fields.sortOrder)[0] +
        ', the app needs integerValue'
      );
    }

    if (!fields.slots || !fields.slots.mapValue) {
      problems.push(eventId + ': slots is missing or is not a map');
      return;
    }

    const slots = fields.slots.mapValue.fields || {};

    if (Object.keys(slots).length === 0) {
      problems.push(eventId + ': slots map is empty');
    }

    Object.keys(slots).forEach(function (slotId) {
      const slot = (slots[slotId].mapValue && slots[slotId].mapValue.fields) || {};

      if (!slot.limit) {
        problems.push(eventId + '.' + slotId + ': limit is missing');
      } else if (!('integerValue' in slot.limit)) {
        problems.push(
          eventId + '.' + slotId + ': limit is ' + Object.keys(slot.limit)[0] +
          ', the rules need integerValue'
        );
      }
    });
  });

  const message = problems.length === 0
    ? 'All events look correct. Bookings are not being denied by the events data.'
    : 'Problems found:\n' + problems.join('\n') + '\n\nRun "Seed events" to fix these.';

  Logger.log(message);
  return message;
}

// ------------------------------------------------------------ firestore

/** Firestore tags every value with its type; these build the tags for a write. */
function str(value) {
  return { stringValue: String(value) };
}

function int(value) {
  return { integerValue: String(value) };
}

function bool(value) {
  return { booleanValue: Boolean(value) };
}

function map(fields) {
  return { mapValue: { fields: fields } };
}

function authHeaders() {
  return {
    Authorization: 'Bearer ' + ScriptApp.getOAuthToken(),
    'Content-Type': 'application/json'
  };
}

function listDocuments(collection) {
  let documents = [];
  let pageToken = '';

  do {
    const url = FIRESTORE + '/' + collection + '?pageSize=300' +
      (pageToken ? '&pageToken=' + pageToken : '');

    const response = UrlFetchApp.fetch(url, {
      method: 'get',
      headers: authHeaders(),
      muteHttpExceptions: true
    });

    if (response.getResponseCode() !== 200) {
      throw new Error('Firestore list failed: ' + response.getContentText());
    }

    const body = JSON.parse(response.getContentText());
    documents = documents.concat(body.documents || []);
    pageToken = body.nextPageToken || '';
  } while (pageToken);

  return documents;
}

function getDocument(path) {
  const response = UrlFetchApp.fetch(FIRESTORE + '/' + path, {
    method: 'get',
    headers: authHeaders(),
    muteHttpExceptions: true
  });

  if (response.getResponseCode() !== 200) {
    throw new Error('Firestore ' + response.getResponseCode() + ' on ' + path + ' :: ' + response.getContentText().slice(0, 300));
  }

  return JSON.parse(response.getContentText());
}

/** Patches only the named fields, leaving the rest of the document untouched. */
function patchDocument(path, fields) {
  const mask = Object.keys(fields)
    .map(function (name) { return 'updateMask.fieldPaths=' + name; })
    .join('&');

  const response = UrlFetchApp.fetch(FIRESTORE + '/' + path + '?' + mask, {
    method: 'patch',
    headers: authHeaders(),
    payload: JSON.stringify({ fields: fields }),
    muteHttpExceptions: true
  });

  if (response.getResponseCode() !== 200) {
    throw new Error('Update failed: ' + response.getContentText());
  }
}

/** Firestore wraps every value in a type tag; this unwraps them. */
function readFields(doc) {
  const out = {};
  const fields = (doc && doc.fields) || {};

  Object.keys(fields).forEach(function (name) {
    const value = fields[name];

    if ('stringValue' in value) out[name] = value.stringValue;
    else if ('integerValue' in value) out[name] = value.integerValue;
    else if ('booleanValue' in value) out[name] = value.booleanValue;
    else if ('doubleValue' in value) out[name] = value.doubleValue;
    else out[name] = '';
  });

  return out;
}

// --------------------------------------------------------------- helpers

function getSheet() {
  const spreadsheet = SpreadsheetApp.getActiveSpreadsheet();
  let sheet = spreadsheet.getSheetByName(SHEET_NAME);

  if (!sheet) {
    sheet = spreadsheet.insertSheet(SHEET_NAME);
  }

  if (sheet.getLastRow() === 0) {
    sheet.getRange(1, 1, 1, HEADERS.length).setValues([HEADERS]).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }

  return sheet;
}

/** Turns the Action column into a dropdown so nobody has to spell it correctly. */
function applyActionValidation(sheet) {
  const lastRow = Math.max(sheet.getLastRow(), 2);

  const rule = SpreadsheetApp.newDataValidation()
    .requireValueInList(['Approve', 'Reject'], true)
    .setAllowInvalid(false)
    .build();

  sheet.getRange(2, COL['Action'], lastRow - 1, 1).setDataValidation(rule);
}

function readableType(type) {
  switch (type) {
    case 'event_participation': return 'Event registration';
    case 'hall_rental': return 'Studio booking';
    case 'karaoke_membership': return 'Karaoke joining';
    case 'karaoke_monthly': return 'Karaoke monthly';
    default: return type || '';
  }
}

function addOneMonth(millis) {
  const date = new Date(Number(millis));
  date.setMonth(date.getMonth() + 1);
  return date.getTime();
}

/** Must match SlotCounter.dateKey in the app: yyyyMMdd, local time. */
function dateKey(millis) {
  const date = new Date(Number(millis));
  const month = ('0' + (date.getMonth() + 1)).slice(-2);
  const day = ('0' + date.getDate()).slice(-2);
  return '' + date.getFullYear() + month + day;
}

function lastPathSegment(name) {
  const parts = String(name).split('/');
  return parts[parts.length - 1];
}
