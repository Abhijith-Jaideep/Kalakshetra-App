/**
 * Account deletion.
 *
 * Google Play requires any app with sign-up to offer deletion from inside the app and
 * at a public URL. doGet below serves that URL from this same web app, which is why
 * the app needs no website of its own.
 *
 * The deletion itself has to happen here rather than in the app: the security rules
 * forbid a client from deleting a booking, deliberately, so nothing in the app can
 * remove its own records. This runs with Google credentials and bypasses the rules.
 */

const DELETION_REQUESTS = 'deletionRequests';

/** A request is only good for a few minutes, so a leaked token is not a standing key. */
const DELETION_TOKEN_MINUTES = 10;

/**
 * Deletes everything belonging to a user.
 *
 * Authorisation is the interesting part. This endpoint is unauthenticated -- anyone
 * who knows the /exec URL can call it -- so a user id alone must never be enough, or
 * knowing somebody's id would be enough to erase them.
 *
 * Instead the app first writes deletionRequests/{uid} holding a random token. The
 * security rules only allow that document to be created by the signed-in owner, so a
 * caller who can quote the token has already proved, through Firestore, that they
 * could authenticate as that account. This checks the token and its age.
 */
function deleteAccount(body) {
  const userId = body.userId;
  const token = String(body.token || '');

  if (!userId || !token) {
    return { success: false, error: 'Missing userId or token' };
  }

  let request;

  try {
    request = readFields(getDocument(DELETION_REQUESTS + '/' + userId));
  } catch (error) {
    return { success: false, error: 'No deletion was requested for this account.' };
  }

  if (request.token !== token) {
    return { success: false, error: 'This deletion request is not valid.' };
  }

  const age = Date.now() - Number(request.requestedAt || 0);

  if (age > DELETION_TOKEN_MINUTES * 60 * 1000) {
    deleteDocument(DELETION_REQUESTS + '/' + userId);
    return { success: false, error: 'That request expired. Please try again.' };
  }

  const removed = purgeUser(userId);

  deleteDocument(DELETION_REQUESTS + '/' + userId);

  return { success: true, bookingsDeleted: removed };
}

/**
 * Removes a user's records, giving back any seat they were holding.
 *
 * Seats are released first and deliberately: a registration that simply vanished
 * would leave its event counted as full for a person who no longer exists, and no
 * later process would ever notice, because the booking it was counting is gone.
 */
function purgeUser(userId) {
  const documents = listDocuments('bookings');
  let deleted = 0;

  documents.forEach(function (doc) {
    const booking = readFields(doc);

    if (booking.userId !== userId) {
      return;
    }

    const id = booking.bookingId || lastPathSegment(doc.name);

    if (booking.bookingType === 'event_participation' &&
        (booking.status === 'pending' || booking.status === 'confirmed')) {
      releaseSeat(booking);
    }

    deleteDocument('bookings/' + id);
    deleted++;
  });

  // Any unspent verification code, then the profile itself.
  deleteDocument(OTP_COLLECTION + '/' + userId);
  deleteDocument('users/' + userId);

  return deleted;
}

/**
 * The public account deletion page, served at the web app's URL.
 *
 * Play wants somewhere a person can find out how to delete their account without
 * having the app installed, and this is a business with no website. It is deliberately
 * plain text in plain HTML: no styling to maintain, nothing to break, and it says what
 * goes and what stays.
 */
function doGet() {
  const html =
    '<!doctype html><html lang="en"><head><meta charset="utf-8">' +
    '<meta name="viewport" content="width=device-width,initial-scale=1">' +
    '<title>Delete your Kalakshetra account</title>' +
    '<style>*{box-sizing:border-box}html{height:100%}' +
    'body{min-height:100%;margin:0;font-family:system-ui,sans-serif;' +
    'max-width:38rem;margin:0 auto;padding:2rem 1rem;line-height:1.6;' +
    'color:#1a1a1a}h1{font-size:1.5rem;margin-top:0}' +
    'h2{font-size:1.1rem;margin-top:2rem}li{margin:.3rem 0}' +
    'code{background:#f2f2f2;padding:.1rem .3rem;border-radius:3px}</style>' +
    '</head><body>' +
    '<h1>Delete your Kalakshetra account</h1>' +
    '<p>The Kalakshetra Events Hub, Kalady.</p>' +

    '<h2>From the app</h2>' +
    '<p>Open the app, go to <strong>Profile</strong>, and choose ' +
    '<strong>Delete account</strong>. You will be asked for your password to confirm ' +
    'it is you. Deletion happens immediately and cannot be undone.</p>' +

    '<h2>If you no longer have the app</h2>' +
    '<p>Email <a href="mailto:kalakshetra.events.hub@gmail.com">' +
    'kalakshetra.events.hub@gmail.com</a> from the address you registered with, ' +
    'asking us to delete your account. We will do it within 30 days and reply to ' +
    'confirm.</p>' +

    '<h2>What is deleted</h2>' +
    '<ul>' +
    '<li>Your login and password</li>' +
    '<li>Your name, phone number, email address and gender</li>' +
    '<li>Your event registrations, studio bookings and karaoke membership</li>' +
    '<li>Any seat you were holding, which is returned to the event</li>' +
    '</ul>' +

    '<h2>What is kept, and why</h2>' +
    '<p>Records of payments already made are kept by our payment provider, and by us ' +
    'where we are required to keep them for tax and accounting. These are financial ' +
    'records of a completed transaction, not an account, and they cannot be deleted ' +
    'on request.</p>' +

    '</body></html>';

  return HtmlService.createHtmlOutput(html)
    .setTitle('Delete your Kalakshetra account')
    .addMetaTag('viewport', 'width=device-width, initial-scale=1');
}
