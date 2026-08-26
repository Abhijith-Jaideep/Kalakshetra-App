/**
 * Razorpay backend for the Kalakshetra Android app.
 *
 * Razorpay needs a server for two things the app must never be trusted with:
 * deciding the amount, and deciding whether a payment really happened. This is that
 * server. It runs on Apps Script so no Blaze plan is needed.
 *
 * Two endpoints, both POSTed to the /exec deployment URL with a JSON body:
 *
 *   { "action": "createOrder",    "bookingId": "..." }
 *   { "action": "verifyPayment",  "bookingId": "...", "razorpay_order_id": "...",
 *     "razorpay_payment_id": "...", "razorpay_signature": "..." }
 *
 * SETUP — Project Settings > Script Properties:
 *   RAZORPAY_KEY_ID      rzp_test_...
 *   RAZORPAY_KEY_SECRET  (never appears in this file or in the app)
 *
 * NOTE ON WEBHOOKS: Apps Script cannot read request headers, so Razorpay's
 * X-Razorpay-Signature webhook cannot be verified here. Instead the app relays the
 * signature Razorpay hands it, in the request body, and this script verifies it with
 * the secret. That signature is unforgeable without the secret, so it is equally
 * trustworthy. reconcileUnpaidBookings() covers the case where the app dies before it
 * can report back.
 */

const RAZORPAY_API = 'https://api.razorpay.com/v1';

/**
 * How long a seat stays held while someone pays. Long enough for a slow bank page or
 * an OTP that takes a while to arrive; short enough that abandoned attempts do not
 * lock up a Sunday.
 */
const HOLD_MINUTES = 10;

function razorpayKeyId() {
  return PropertiesService.getScriptProperties().getProperty('RAZORPAY_KEY_ID');
}

function razorpayKeySecret() {
  return PropertiesService.getScriptProperties().getProperty('RAZORPAY_KEY_SECRET');
}

function razorpayAuthHeader() {
  return 'Basic ' + Utilities.base64Encode(razorpayKeyId() + ':' + razorpayKeySecret());
}

/** Single entry point for the app. */
function doPost(e) {
  try {
    const body = JSON.parse(e.postData.contents);

    switch (body.action) {
      case 'createOrder':
        return jsonReply(createOrder(body));
      case 'debugScopes':
        return jsonReply(debugScopes());
      case 'verifyPayment':
        return jsonReply(verifyPayment(body));
      case 'deleteAccount':
        return jsonReply(deleteAccount(body));
      default:
        return jsonReply({ success: false, error: 'Unknown action' });
    }
  } catch (error) {
    return jsonReply({ success: false, error: String(error.message || error) });
  }
}

/**
 * Creates a Razorpay order for a booking.
 *
 * The amount comes from the booking document in Firestore, never from the request.
 * That is the whole point: a tampered app can ask to pay for booking X, but not to
 * decide what booking X costs.
 */
function createOrder(body) {
  const bookingId = body.bookingId;

  if (!bookingId) {
    return { success: false, error: 'Missing bookingId' };
  }

  const booking = readFields(getDocument('bookings/' + bookingId));

  if (!booking.totalAmount) {
    return { success: false, error: 'Booking has no amount' };
  }

  if (!isAwaitingPayment(booking)) {
    return { success: false, error: 'This booking is not awaiting payment' };
  }

  const amountInPaise = Number(booking.totalAmount) * 100;

  if (amountInPaise < 100) {
    return { success: false, error: 'Amount is below the 100 paise minimum' };
  }

  const response = UrlFetchApp.fetch(RAZORPAY_API + '/orders', {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: razorpayAuthHeader() },
    payload: JSON.stringify({
      amount: amountInPaise,
      currency: 'INR',
      // Razorpay caps receipt at 56 characters and our booking ids can reach 57.
      // Trimmed from the front so the readable end (event, date, slot) survives;
      // the full id is carried in notes below, which has no length limit.
      receipt: bookingId.slice(-56),
      notes: { bookingId: bookingId }
    }),
    muteHttpExceptions: true
  });

  const code = response.getResponseCode();

  if (code === 401) {
    return { success: false, error: 'Razorpay rejected the API key' };
  }

  if (code !== 200) {
    return { success: false, error: 'Razorpay error: ' + response.getContentText() };
  }

  const order = JSON.parse(response.getContentText());

  // Recorded so reconcileUnpaidBookings can match a payment back to its booking.
  patchDocument('bookings/' + bookingId, {
    razorpayOrderId: { stringValue: order.id }
  });

  return {
    success: true,
    orderId: order.id,
    amount: order.amount,
    currency: order.currency,
    keyId: razorpayKeyId()
  };
}

/**
 * Verifies the signature Razorpay returned to the app, and confirms the booking.
 *
 * The signature is HMAC-SHA256 of "order_id|payment_id" using the key secret, so only
 * something holding the secret could produce it. The app cannot fake a payment.
 */
function verifyPayment(body) {
  const bookingId = body.bookingId;
  const orderId = body.razorpay_order_id;
  const paymentId = body.razorpay_payment_id;
  const signature = body.razorpay_signature;

  if (!bookingId || !orderId || !paymentId || !signature) {
    return { success: false, error: 'Missing payment fields' };
  }

  if (!signaturesMatch(orderId + '|' + paymentId, signature)) {
    // Deliberately does NOT mark the booking paid.
    return { success: false, error: 'Signature mismatch' };
  }

  const booking = readFields(getDocument('bookings/' + bookingId));

  // A valid signature only proves SOME payment happened - not that it was for THIS
  // booking. Without this check, one genuine 100 rupee payment could be replayed to
  // confirm any number of other bookings, including a 12,000 rupee hall hire.
  //
  // createOrder wrote razorpayOrderId onto the booking, so the order and the booking
  // are bound together and the pairing can be insisted on here.
  if (!booking.razorpayOrderId) {
    return { success: false, error: 'No payment was started for this booking' };
  }

  if (booking.razorpayOrderId !== orderId) {
    return { success: false, error: 'This payment belongs to a different booking' };
  }

  // Already settled: nothing to do, and re-confirming would re-grant membership.
  if (booking.status === 'confirmed') {
    return { success: true, status: 'confirmed' };
  }

  if (!isAwaitingPayment(booking)) {
    return { success: false, error: 'This booking is not awaiting payment' };
  }

  confirmBooking(bookingId, paymentId, orderId);

  return { success: true, status: 'confirmed' };
}

/**
 * Whether money is still owed on this booking and the app may take it.
 *
 * 'pending' covers events and memberships, which are created immediately before
 * payment. 'approved' covers a studio booking the owner has accepted while the app is
 * set to collect its payment; it is only ever written by applyApprovals, so accepting
 * it here does not let a client make its own booking payable.
 *
 * A studio booking still at 'requested' is deliberately absent: nobody should be able
 * to pay for a date the owner has not yet agreed to.
 */
function isAwaitingPayment(booking) {
  return booking.status === 'pending' || booking.status === 'approved';
}

function signaturesMatch(payload, signature) {
  const bytes = Utilities.computeHmacSha256Signature(payload, razorpayKeySecret());

  const expected = bytes
    .map(function (byte) {
      // Apps Script bytes are signed; mask back to 0-255 before hex encoding.
      return ('0' + (byte & 0xff).toString(16)).slice(-2);
    })
    .join('');

  return expected === String(signature).toLowerCase();
}

function confirmBooking(bookingId, paymentId, orderId) {
  patchDocument('bookings/' + bookingId, {
    status: { stringValue: 'confirmed' },
    razorpayPaymentId: { stringValue: paymentId },
    razorpayOrderId: { stringValue: orderId },
    paidAt: { integerValue: String(Date.now()) }
  });

  // Approving a membership payment also grants the membership, exactly as an approval
  // from the sheet would have.
  const booking = readFields(getDocument('bookings/' + bookingId));
  onApproved(booking);
}

/**
 * Catches payments that succeeded while the app was closing.
 *
 * Run hourly from a trigger. Any booking that has an order id but is still pending is
 * checked against Razorpay directly; if a payment was captured, the booking is
 * confirmed.
 */
function reconcileUnpaidBookings() {
  const documents = listDocuments('bookings');

  documents.forEach(function (doc) {
    const booking = readFields(doc);

    if (!isAwaitingPayment(booking) || !booking.razorpayOrderId) {
      return;
    }

    const response = UrlFetchApp.fetch(
      RAZORPAY_API + '/orders/' + booking.razorpayOrderId + '/payments',
      {
        method: 'get',
        headers: { Authorization: razorpayAuthHeader() },
        muteHttpExceptions: true
      }
    );

    if (response.getResponseCode() !== 200) {
      return;
    }

    const payments = JSON.parse(response.getContentText()).items || [];
    const id = booking.bookingId || lastPathSegment(doc.name);

    const captured = payments.filter(function (payment) {
      return payment.status === 'captured';
    })[0];

    if (captured) {
      confirmBooking(id, captured.id, booking.razorpayOrderId);
      return;
    }

    // An "authorized" payment means the customer's money is held but never taken. If
    // the Razorpay account is not set to capture automatically, payments sit here and
    // expire after a few days: the customer has been charged in every way that matters
    // to them, yet the booking would stay pending forever. Capturing it settles both.
    const authorized = payments.filter(function (payment) {
      return payment.status === 'authorized';
    })[0];

    if (authorized) {
      const captureResponse = UrlFetchApp.fetch(
        RAZORPAY_API + '/payments/' + authorized.id + '/capture',
        {
          method: 'post',
          contentType: 'application/json',
          headers: { Authorization: razorpayAuthHeader() },
          payload: JSON.stringify({
            amount: authorized.amount,
            currency: authorized.currency || 'INR'
          }),
          muteHttpExceptions: true
        }
      );

      if (captureResponse.getResponseCode() === 200) {
        confirmBooking(id, authorized.id, booking.razorpayOrderId);
      }
    }
  });
}

/**
 * Releases seats held by registrations that were never paid for.
 *
 * A registration reserves its seat before payment, which is what makes overbooking
 * impossible. The cost is that an abandoned payment would otherwise hold that seat
 * forever, and enough abandoned attempts could fill a Sunday without a rupee changing
 * hands. This gives those seats back.
 *
 * Run every 15 minutes from a trigger, after reconcileUnpaidBookings has had its say -
 * a booking that was genuinely paid for gets confirmed there and is skipped here.
 */
function releaseExpiredHolds() {
  const cutoff = Date.now() - HOLD_MINUTES * 60 * 1000;
  const documents = listDocuments('bookings');
  let released = 0;

  documents.forEach(function (doc) {
    const booking = readFields(doc);

    if (booking.status !== 'pending') {
      return;
    }

    if (booking.bookingType !== 'event_participation') {
      return; // Only event registrations occupy a seat.
    }

    if (!booking.createdAt || Number(booking.createdAt) > cutoff) {
      return; // Still inside its window.
    }

    const id = booking.bookingId || lastPathSegment(doc.name);

    // Marked rather than deleted, so an unpaid attempt still leaves a trace and the
    // person can see what happened rather than finding their booking vanished.
    patchDocument('bookings/' + id, {
      status: { stringValue: 'expired' }
    });

    releaseSeat(booking);
    released++;
  });

  return released;
}

/** Gives one seat back to its counter. */
function releaseSeat(booking) {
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

function jsonReply(payload) {
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

/**
 * Reports which OAuth scopes the running token actually holds.
 *
 * Diagnostic only. Firestore access needs .../auth/datastore to appear in this list;
 * if it does not, the manifest scope was never granted, whatever the manifest says.
 */
function debugScopes() {
  const token = ScriptApp.getOAuthToken();

  const response = UrlFetchApp.fetch(
    'https://www.googleapis.com/oauth2/v1/tokeninfo?access_token=' + token,
    { muteHttpExceptions: true }
  );

  const info = JSON.parse(response.getContentText());
  const granted = String(info.scope || '');

  const result = {
    success: true,
    scopes: granted.split(' '),
    hasDatastore: granted.indexOf('datastore') !== -1
  };

  // Logged as well as returned, so this is worth running straight from the editor:
  // the return value of a function run by hand goes nowhere visible.
  Logger.log(
    'Identity Toolkit granted: ' + result.hasIdentityToolkit +
    '\nDatastore granted: ' + result.hasDatastore +
    '\n\nAll granted scopes:\n  ' + result.scopes.join('\n  ')
  );

  return result;
}
