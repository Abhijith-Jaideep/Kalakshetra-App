/**
 * Email verification codes for new signups.
 *
 * An account is created unverified. This mails a six digit code to the address the
 * person signed up with, and marks the account verified when they type it back. That
 * is also the only honest test of whether an address exists: no lookup can prove an
 * inbox is real and reachable, but a code read out of it can.
 *
 * Phone OTP was the alternative and would need billing enabled on Firebase. Apps
 * Script sends mail on the free tier, at roughly 100 messages a day for a consumer
 * Gmail account, which is well above the signup rate this app will see.
 */

const OTP_TTL_MINUTES = 10;
const OTP_MAX_ATTEMPTS = 5;
const OTP_RESEND_SECONDS = 60;
const OTP_COLLECTION = 'emailOtps';

/**
 * Mails a fresh code to a user's registered address.
 *
 * The address comes from the user document, never from the request: otherwise anyone
 * could point somebody else's verification at an inbox of their choosing.
 */
function sendOtp(body) {
  const userId = body.userId;

  if (!userId) {
    return { success: false, error: 'Missing userId' };
  }

  let user;

  try {
    user = readFields(getDocument('users/' + userId));
  } catch (error) {
    return { success: false, error: 'No such account' };
  }

  if (user.emailVerified === true) {
    return { success: true, alreadyVerified: true };
  }

  const email = user.email;

  if (!email) {
    return { success: false, error: 'That account has no email address' };
  }

  // Resend throttle. Without it this endpoint is a way to have someone else's inbox
  // filled on demand, since a user id is not a secret.
  const existing = readOtp(userId);

  if (existing && existing.sentAt &&
      Date.now() - Number(existing.sentAt) < OTP_RESEND_SECONDS * 1000) {
    return {
      success: false,
      error: 'A code was just sent. Please wait a minute before asking for another.'
    };
  }

  const code = randomCode();

  // Only the hash is stored. A code readable from the database would make the
  // database, rather than the inbox, the thing that proves the address.
  patchDocument(OTP_COLLECTION + '/' + userId, {
    codeHash: { stringValue: hashOtp(userId, code) },
    expiresAt: { integerValue: String(Date.now() + OTP_TTL_MINUTES * 60 * 1000) },
    attempts: { integerValue: '0' },
    sentAt: { integerValue: String(Date.now()) }
  });

  MailApp.sendEmail(withSender({
    to: email,
    subject: code + ' is your Kalakshetra verification code',
    body: 'Your verification code is ' + code + '.\n\n' +
      'It expires in ' + OTP_TTL_MINUTES + ' minutes.\n\n' +
      'If you did not create a Kalakshetra account, you can ignore this email.\n\n' +
      'The Kalakshetra Events Hub, Kalady'
  }));

  return { success: true };
}

/** Checks a code and, if it matches, marks the account verified. */
function verifyOtp(body) {
  const userId = body.userId;
  const code = String(body.code || '').trim();

  if (!userId || !code) {
    return { success: false, error: 'Missing userId or code' };
  }

  const otp = readOtp(userId);

  if (!otp) {
    return { success: false, error: 'No code was requested. Ask for a new one.' };
  }

  const attempts = Number(otp.attempts || 0);

  if (attempts >= OTP_MAX_ATTEMPTS) {
    return {
      success: false,
      error: 'Too many incorrect attempts. Ask for a new code.'
    };
  }

  if (Date.now() > Number(otp.expiresAt || 0)) {
    return { success: false, error: 'That code has expired. Ask for a new one.' };
  }

  if (hashOtp(userId, code) !== otp.codeHash) {
    // Counted before the reply, so a wrong guess costs an attempt whatever the
    // caller does with the response.
    patchDocument(OTP_COLLECTION + '/' + userId, {
      attempts: { integerValue: String(attempts + 1) }
    });

    const left = OTP_MAX_ATTEMPTS - (attempts + 1);

    return {
      success: false,
      error: left > 0
        ? 'That code is not right. ' + left + ' attempts left.'
        : 'That code is not right. Ask for a new code.'
    };
  }

  patchDocument('users/' + userId, { emailVerified: { booleanValue: true } });

  // Consumed, so the same code cannot be replayed.
  deleteDocument(OTP_COLLECTION + '/' + userId);

  return { success: true };
}

/**
 * Adds the sending identity to a mail.
 *
 * Apps Script sends as whoever authorised the project, which would be a personal
 * account. Set MAIL_FROM in Script Properties to the Kalakshetra address to send as
 * that instead. The address must already be a verified alias on the sending account
 * ("Send mail as" in Gmail settings, under Accounts): Google will not let a script
 * send from an address the account cannot prove it owns, and an unverified one throws
 * rather than falling back.
 *
 * The display name is set either way, so the mail reads as being from The Kalakshetra
 * even before an alias is configured.
 */
function withSender(message) {
  message.name = 'The Kalakshetra';

  const from = PropertiesService.getScriptProperties().getProperty('MAIL_FROM');

  if (from) {
    message.from = from;
    message.replyTo = from;
  }

  return message;
}

/** Six digits, from a generator meant for keys rather than dice. */
function randomCode() {
  const bytes = Utilities.getUuid().replace(/-/g, '');
  let value = 0;

  for (let i = 0; i < 8; i++) {
    value = (value * 16 + parseInt(bytes.charAt(i), 16)) % 1000000;
  }

  return ('00000' + value).slice(-6);
}

/**
 * Hashes a code with the user id and a pepper, so two people holding the same code at
 * the same moment do not share a hash, and a leaked database is not a list of codes.
 *
 * Set OTP_PEPPER in Script Properties. The fallback keeps this working before that is
 * done, but it is public knowledge, so set it.
 */
function hashOtp(userId, code) {
  const pepper = PropertiesService.getScriptProperties()
    .getProperty('OTP_PEPPER') || 'kalakshetra-otp';

  const digest = Utilities.computeDigest(
    Utilities.DigestAlgorithm.SHA_256,
    userId + ':' + code + ':' + pepper,
    Utilities.Charset.UTF_8
  );

  return digest
    .map(function (byte) { return ('0' + (byte & 0xff).toString(16)).slice(-2); })
    .join('');
}

function readOtp(userId) {
  try {
    return readFields(getDocument(OTP_COLLECTION + '/' + userId));
  } catch (error) {
    return null;
  }
}

/**
 * Clears codes left behind by people who never finished signing up.
 *
 * They are harmless once expired, but there is no reason to keep a growing list of
 * hashes for accounts that walked away.
 */
function purgeExpiredOtps() {
  const documents = listDocuments(OTP_COLLECTION);
  let removed = 0;

  documents.forEach(function (doc) {
    const otp = readFields(doc);

    if (Date.now() > Number(otp.expiresAt || 0)) {
      deleteDocument(OTP_COLLECTION + '/' + lastPathSegment(doc.name));
      removed++;
    }
  });

  Logger.log('Purged ' + removed + ' expired codes');
  return removed;
}
