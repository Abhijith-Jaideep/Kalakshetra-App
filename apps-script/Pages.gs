/**
 * The public web pages, served from this Apps Script deployment.
 *
 * Razorpay's activation review requires About Us, Contact Us, Privacy Policy, Terms
 * and Conditions and a Cancellation/Refund policy at a public URL. Google Play
 * separately requires the privacy policy. Both are satisfied from here, so there is
 * one place to change and no hosting to pay for.
 *
 * Routed by ?page= on the deployment URL:
 *
 *   /exec                 the index, linking to everything
 *   /exec?page=about      About Us
 *   /exec?page=contact    Contact Us
 *   /exec?page=privacy    Privacy Policy
 *   /exec?page=terms      Terms and Conditions
 *   /exec?page=refunds    Cancellation and Refunds
 *   /exec?page=delete     Deleting your account (was the whole of doGet before)
 *
 * Kept in one file so the wording of the five policies sits together; they cross
 * reference each other and drift apart when they are separated.
 */

const BUSINESS_NAME = 'The Kalakshetra Events Hub';
const BUSINESS_ADDRESS =
  'First Floor, No. 14/6B, near Govt. Hospital, Mattoor, Kalady, Kerala 683574, India';
const BUSINESS_EMAIL = 'kalakshetra.events.hub@gmail.com';
const BUSINESS_PHONE = '+91 81389 69095';

/** Every page, so the index and the footer stay in step with what exists. */
/**
 * A link to another page here.
 *
 * Both halves of this matter, and a plain <a href="?page=x"> fails on both counts.
 * Apps Script serves the page inside an iframe on googleusercontent.com, so a
 * relative href resolves against the iframe's own URL rather than /exec and lands
 * on nothing -- a blank page. getUrl() gives the real /exec address, and target
 * _top navigates the outer window instead of the frame we are trapped in.
 */
function pageLink(id, text) {
  return '<a target="_top" href="' + ScriptApp.getService().getUrl() +
    '?page=' + id + '">' + text + '</a>';
}

function pageIndex() {
  return [
    { id: 'about', title: 'About Us' },
    { id: 'contact', title: 'Contact Us' },
    { id: 'privacy', title: 'Privacy Policy' },
    { id: 'terms', title: 'Terms and Conditions' },
    { id: 'refunds', title: 'Cancellation and Refunds' },
    { id: 'delete', title: 'Deleting your account' }
  ];
}

function doGet(e) {
  const page = (e && e.parameter && e.parameter.page) || '';

  const body = page === 'about' ? aboutPage()
    : page === 'contact' ? contactPage()
    : page === 'privacy' ? privacyPage()
    : page === 'terms' ? termsPage()
    : page === 'refunds' ? refundsPage()
    : page === 'delete' ? deletePage()
    : indexPage();

  const match = pageIndex().filter(function (p) { return p.id === page; })[0];
  const title = match ? match.title + ' - ' + BUSINESS_NAME : BUSINESS_NAME;

  return HtmlService.createHtmlOutput(pageShell(title, body))
    .setTitle(title)
    .addMetaTag('viewport', 'width=device-width, initial-scale=1');
}

/**
 * One stylesheet for every page.
 *
 * Plain and readable rather than branded: these are documents a reviewer and an
 * occasional customer read, and the app is where the black and gold belongs.
 */
function pageShell(title, body) {
  const links = pageIndex().map(function (p) {
    return pageLink(p.id, p.title);
  }).join(' &middot; ');

  return '<!doctype html><html lang="en"><head><meta charset="utf-8">' +
    '<meta name="viewport" content="width=device-width,initial-scale=1">' +
    '<title>' + title + '</title>' +
    '<style>*{box-sizing:border-box}' +
    'body{margin:0 auto;max-width:42rem;padding:2rem 1rem 4rem;' +
    'font-family:system-ui,-apple-system,sans-serif;line-height:1.65;color:#1a1a1a}' +
    'h1{font-size:1.6rem;margin:0 0 .25rem}' +
    'h2{font-size:1.15rem;margin:2rem 0 .5rem}' +
    '.sub{color:#666;margin:0 0 2rem}' +
    'li{margin:.35rem 0}' +
    'a{color:#0b5cab}' +
    'nav{margin-top:3rem;padding-top:1rem;border-top:1px solid #ddd;' +
    'font-size:.85rem;line-height:2;color:#666}' +
    'nav a{color:#666}' +
    'table{border-collapse:collapse;width:100%;margin:1rem 0}' +
    'th,td{text-align:left;padding:.5rem .6rem;border-bottom:1px solid #e5e5e5;' +
    'vertical-align:top}' +
    'th{font-weight:600}' +
    '</style></head><body>' +
    body +
    '<nav>' + links + '</nav>' +
    '</body></html>';
}

function indexPage() {
  const links = pageIndex().map(function (p) {
    return '<li>' + pageLink(p.id, p.title) + '</li>';
  }).join('');

  return '<h1>' + BUSINESS_NAME + '</h1>' +
    '<p class="sub">Kalady, Kerala</p>' +
    '<p>An arts and cultural centre running live music programmes, karaoke ' +
    'training batches and hall hire. Our Android app is where members see what is ' +
    'on and register for it.</p>' +
    '<ul>' + links + '</ul>';
}

function aboutPage() {
  return '<h1>About Us</h1>' +
    '<p class="sub">' + BUSINESS_NAME + ', Kalady, Kerala</p>' +

    '<p>The Kalakshetra Events Hub is an arts and cultural centre in Kalady. We run ' +
    'regular music programmes, karaoke training batches, and hire our hall out for ' +
    'other people\'s events.</p>' +

    '<h2>What we do</h2>' +
    '<ul>' +
    '<li><strong>Aarkum Paadam</strong> - a live music programme every Sunday, open ' +
    'to anyone who wants to sing, and streamed on YouTube.</li>' +
    '<li><strong>Ganamela</strong> - a monthly music evening on the second Saturday, ' +
    'with a limited line-up of performers.</li>' +
    '<li><strong>Karaoke practice batches</strong> - Tuesdays and Fridays, in a ' +
    'general batch and a ladies-only batch.</li>' +
    '<li><strong>Kelkkatha Shabdam</strong> - a recorded interview programme, by ' +
    'appointment.</li>' +
    '<li><strong>Hall hire</strong> - our hall, sound system and air conditioning, ' +
    'for concerts, workshops and meetings.</li>' +
    '</ul>' +

    '<h2>Our aim</h2>' +
    '<p>To create a cultural centre that grows artistic talent, respects the variety ' +
    'of people who come to it, and brings the community together through the ' +
    'performing arts.</p>' +

    '<h2>The app</h2>' +
    '<p>Our Android app shows what is on, takes registrations, manages karaoke ' +
    'membership, and carries photographs from past programmes. It is available in ' +
    'English and Malayalam.</p>';
}

function contactPage() {
  return '<h1>Contact Us</h1>' +
    '<p class="sub">We would rather hear from you than have you guess.</p>' +

    '<table>' +
    '<tr><th>Address</th><td>' + BUSINESS_ADDRESS + '</td></tr>' +
    '<tr><th>Phone</th><td><a href="tel:+918138969095">' + BUSINESS_PHONE +
    '</a></td></tr>' +
    '<tr><th>Email</th><td><a href="mailto:' + BUSINESS_EMAIL + '">' +
    BUSINESS_EMAIL + '</a></td></tr>' +
    '</table>' +

    '<h2>When we are open</h2>' +
    '<p>Our hours follow the programmes themselves rather than an office day:</p>' +
    '<table>' +
    '<tr><th>Sunday</th><td>10:00 AM - 1:00 PM, 2:00 PM - 5:00 PM</td></tr>' +
    '<tr><th>Tuesday and Friday</th><td>3:00 PM - 5:00 PM, 6:00 PM - 9:00 PM</td></tr>' +
    '<tr><th>Second Saturday</th><td>2:00 PM - 5:00 PM</td></tr>' +
    '<tr><th>Other times</th><td>By appointment</td></tr>' +
    '</table>' +

    '<h2>Hall hire and recordings</h2>' +
    '<p>Send a request through the app or email us. We answer every request by hand, ' +
    'usually within a day, and confirm the date with you directly.</p>';
}

function privacyPage() {
  return '<h1>Privacy Policy</h1>' +
    '<p class="sub">How ' + BUSINESS_NAME + ' handles your information. ' +
    'Last updated 26 August 2026.</p>' +

    '<h2>What we collect</h2>' +
    '<p>When you create an account in our app we ask for, and store:</p>' +
    '<ul>' +
    '<li>your name;</li>' +
    '<li>your phone number, which is how we reach you about a booking;</li>' +
    '<li>your email address, which is how you sign in;</li>' +
    '<li>your gender, used only where a programme has separate limits for men and ' +
    'women, as Ganamela does.</li>' +
    '</ul>' +
    '<p>When you register for a programme or pay a membership fee we also store the ' +
    'booking itself: which programme, which date and sitting, the amount, and ' +
    'whether it has been paid.</p>' +
    '<p>We do not collect your location, your contacts, your photographs, or ' +
    'anything from other apps. We do not track you across other services, and we ' +
    'show no advertising.</p>' +

    '<h2>Card and payment details</h2>' +
    '<p>We never see or store your card, UPI or bank details. Payments are handled ' +
    'entirely by Razorpay, who are certified to handle them. Our app hands you to ' +
    'Razorpay and is told only whether the payment succeeded.</p>' +

    '<h2>Where it is kept, and who can see it</h2>' +
    '<p>Your account and bookings are stored in Google Firebase. Access is ' +
    'restricted so that you can read your own records and nobody else\'s. Bookings ' +
    'awaiting approval are also copied into a private Google Sheet that only we can ' +
    'open, because hall hire is approved by hand.</p>' +
    '<p>We do not sell your information, and we do not share it with anyone except ' +
    'the services needed to run the app: Google Firebase for the app itself and ' +
    'Razorpay for payment. We will disclose information if the law requires it.</p>' +

    '<h2>Notifications</h2>' +
    '<p>The app can remind you about a programme you registered for, about the live ' +
    'stream, and about a karaoke fee falling due. These reminders are worked out and ' +
    'shown by the app on your own phone. Nothing is sent to us, and no message is ' +
    'pushed from our servers. You can refuse the notification permission, or turn ' +
    'reminders off in Android settings, and the rest of the app works as before.</p>' +

    '<h2>How long we keep it</h2>' +
    '<p>Your account and bookings are kept while your account exists. Records of ' +
    'payments already made are kept for as long as tax and accounting rules require, ' +
    'even after an account is deleted: those are records of a completed transaction ' +
    'rather than part of your account.</p>' +

    '<h2>Deleting your account</h2>' +
    '<p>You can delete your account from inside the app, at Profile then Delete ' +
    'account. It removes your profile, your bookings and your karaoke membership, ' +
    'and gives back any seat you were holding. It cannot be undone. If you no longer ' +
    'have the app, email us from your registered address and we will do it for you ' +
    'within 30 days. Full instructions are on the ' +
    pageLink('delete', 'account deletion page') + '.</p>' +

    '<h2>Children</h2>' +
    '<p>The app is not aimed at children under 13, and we do not knowingly create ' +
    'accounts for them. If you believe a child has an account with us, tell us and ' +
    'we will remove it.</p>' +

    '<h2>Changes</h2>' +
    '<p>If this policy changes we will update this page and the date at the top of ' +
    'it.</p>' +

    '<h2>Asking us about your information</h2>' +
    '<p>Write to <a href="mailto:' + BUSINESS_EMAIL + '">' + BUSINESS_EMAIL +
    '</a> and we will answer.</p>';
}

function termsPage() {
  return '<h1>Terms and Conditions</h1>' +
    '<p class="sub">The terms you agree to by using our app or attending our ' +
    'programmes. Last updated 26 August 2026.</p>' +

    '<h2>Who we are</h2>' +
    '<p>' + BUSINESS_NAME + ', ' + BUSINESS_ADDRESS + '. In these terms "we" and ' +
    '"us" mean The Kalakshetra Events Hub, and "you" means the person using the app ' +
    'or attending a programme.</p>' +

    '<h2>Your account</h2>' +
    '<p>You need an account to register for a programme. Give us details that are ' +
    'true, and keep your password to yourself: anything done through your account is ' +
    'treated as done by you. Tell us if you think someone else has got into it.</p>' +

    '<h2>Registering for a programme</h2>' +
    '<p>Places are limited and are given out in the order they are taken. A ' +
    'registration is confirmed when payment has gone through, not when the form is ' +
    'submitted. Where a programme has separate limits for men and women, your ' +
    'registration counts against the limit that applies to you.</p>' +
    '<p>You may register once for a given programme, date and sitting.</p>' +

    '<h2>Prices</h2>' +
    '<p>Every price shown in the app is in Indian Rupees and includes GST. The ' +
    'amount you are shown is the amount you are charged; nothing is added at the ' +
    'end.</p>' +

    '<h2>Karaoke membership</h2>' +
    '<p>Joining a karaoke batch costs a one-time admission fee plus the first ' +
    'month\'s fee. After that a monthly fee keeps your place in the batch. If the ' +
    'monthly fee is not paid within the grace period shown in the app, your place ' +
    'may be given to somebody else.</p>' +
    '<p>The pink batch is for women only.</p>' +

    '<h2>Hall hire</h2>' +
    '<p>Hall bookings are requests, not confirmations. We look at each one and ' +
    'either accept it or turn it down, and we will tell you which. <strong>No ' +
    'payment for hall hire is taken through the app.</strong> Once a date is agreed, ' +
    'payment is arranged with us directly.</p>' +

    '<h2>Behaviour at our programmes</h2>' +
    '<p>We may ask anybody to leave, or refuse a future registration, if they behave ' +
    'in a way that spoils a programme for other people or puts anyone at risk.</p>' +

    '<h2>Photographs and recording</h2>' +
    '<p>Our programmes are photographed, and some are streamed or recorded. By ' +
    'attending you accept that you may appear in those pictures or recordings, and ' +
    'that we may use them to show what we do. If you would rather not appear, tell ' +
    'us and we will keep you out of them.</p>' +

    '<h2>Changes to a programme</h2>' +
    '<p>We may have to change a date, a time or a line-up. If we do, we will tell ' +
    'you as early as we can. If we cancel a programme you have paid for, you get ' +
    'your money back in full; see ' +
    pageLink('refunds', 'Cancellation and Refunds') + '.</p>' +

    '<h2>The app itself</h2>' +
    '<p>We do our best to keep the app working and its information correct, but we ' +
    'do not promise it will always be available or free of mistakes. The live stream ' +
    'depends on YouTube, and payment depends on Razorpay; neither is ours to ' +
    'guarantee.</p>' +

    '<h2>Governing law</h2>' +
    '<p>These terms are governed by the law of India, and any dispute belongs to the ' +
    'courts of Ernakulam, Kerala.</p>' +

    '<h2>Questions</h2>' +
    '<p>Write to <a href="mailto:' + BUSINESS_EMAIL + '">' + BUSINESS_EMAIL +
    '</a>.</p>';
}

function refundsPage() {
  return '<h1>Cancellation and Refunds</h1>' +
    '<p class="sub">Please read this before you pay. Last updated 26 August 2026.</p>' +

    '<h2>The short version</h2>' +
    '<p>Fees paid through the app are <strong>not refunded if you change your ' +
    'mind</strong>. They are refunded in full if <strong>we</strong> cancel.</p>' +

    '<h2>Programme registrations</h2>' +
    '<p>Places are capped, and taking one means turning somebody else away. A ' +
    'participation fee is therefore <strong>not refundable</strong> once your ' +
    'registration is confirmed, and this applies whether or not you attend.</p>' +
    '<p>You are welcome to tell us you cannot come, and we would rather know, but no ' +
    'refund is due.</p>' +

    '<h2>Karaoke membership</h2>' +
    '<p>The one-time admission fee and the monthly fee are <strong>not ' +
    'refundable</strong>. The monthly fee covers your place in the batch for that ' +
    'month whether or not you attend the sessions.</p>' +
    '<p>You can stop at any time by not paying the next month. Nothing continues ' +
    'automatically and no card is kept on file.</p>' +

    '<h2>Hall hire</h2>' +
    '<p><strong>No payment for hall hire is taken through the app or through ' +
    'Razorpay.</strong> A hall booking made in the app is a request; we approve it by ' +
    'hand and settle payment with you directly. Cancelling is a matter to raise with ' +
    'us, and anything already paid is dealt with between us.</p>' +

    '<h2>If we cancel</h2>' +
    '<p>If we cancel a programme, or move it to a date you cannot make, you get a ' +
    '<strong>full refund</strong>. You do not have to ask.</p>' +

    '<h2>If something went wrong with a payment</h2>' +
    '<p>If money left your account and your booking was not confirmed, we will ' +
    'refund it in full. Our system checks for this by itself every hour and settles ' +
    'most cases without anyone needing to do anything. If it has not sorted itself ' +
    'out, write to us.</p>' +

    '<h2>How a refund reaches you</h2>' +
    '<p>Refunds go back to the same card, UPI or account the payment came from. We ' +
    'cannot send it anywhere else. Once we start a refund, Razorpay and your bank ' +
    'usually take <strong>5 to 7 working days</strong> to put the money back.</p>' +

    '<h2>Asking for a refund</h2>' +
    '<p>Email <a href="mailto:' + BUSINESS_EMAIL + '">' + BUSINESS_EMAIL +
    '</a> from the address on your account, or call ' +
    '<a href="tel:+918138969095">' + BUSINESS_PHONE + '</a>. Tell us which booking ' +
    'it is about. We answer every request, usually within two working days.</p>';
}

/**
 * The account deletion page, required by Google Play for any app with sign-up.
 *
 * A body fragment rather than a whole document: doGet in Pages.gs wraps every page
 * in the same shell, so this carries the wording and nothing else. It used to be
 * this project's only web page and owned doGet itself.
 */
function deletePage() {
  return '<h1>Delete your Kalakshetra account</h1>' +
    '<p class="sub">' + BUSINESS_NAME + ', Kalady.</p>' +

    '<h2>From the app</h2>' +
    '<p>Open the app, go to <strong>Profile</strong>, and choose ' +
    '<strong>Delete account</strong>. You will be asked for your password to confirm ' +
    'it is you. Deletion happens immediately and cannot be undone.</p>' +

    '<h2>If you no longer have the app</h2>' +
    '<p>Email <a href="mailto:' + BUSINESS_EMAIL + '">' + BUSINESS_EMAIL + '</a> ' +
    'from the address you registered with, asking us to delete your account. We will ' +
    'do it within 30 days and reply to confirm.</p>' +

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
    'on request. See the ' + pageLink('privacy', 'Privacy Policy') + '.</p>';
}
