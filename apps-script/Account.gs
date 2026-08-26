/**
 * Account deletion.
 *
 * Google Play requires any app with sign-up to offer deletion from inside the app and
 * at a public URL. That public page is deletePage() in Pages.gs, which took over doGet
 * when the Razorpay policy pages needed the same deployment: Apps Script allows only
 * one doGet per project. This file kept the deletion itself.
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

