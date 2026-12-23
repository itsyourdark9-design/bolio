export const NAV_ITEMS = [
  { id: 'home', label: 'Home', path: '#/' },
  { id: 'features', label: 'Features', path: '#/features' },
  { id: 'security', label: 'Security', path: '#/security' },
  { id: 'download', label: 'Download', path: '#/download' },
  { id: 'faq', label: 'FAQ', path: '#/faq' },
];

export const STATS = [
  { value: 'Free', label: 'Open for everyone' },
  { value: 'WebRTC', label: 'Voice & video calls' },
  { value: '0', label: 'Ads or tracking' },
  { value: 'Android', label: 'APK ready to install' },
];

export const FEATURE_TABS = [
  {
    id: 'messaging',
    label: 'Chats',
    title: 'Real-time chats with rich media & voice notes.',
    description:
      'Built for instant conversations with threaded replies, photo & file attachments, voice audio messages, and clean custom badges.',
    bullets: [
      'Real-time 1-on-1 and group chat rooms powered by instant sync',
      'Voice notes, image attachments, and rich message previews',
      'Background sync service keeps notifications fast and reliable',
    ],
    preview: [
      { from: 'in', text: 'Just installed Bolio on Android. It feels super fast.', time: '16:12' },
      { from: 'out', text: 'Try the voice note or start a call right from the chat.', time: '16:13' },
      { from: 'in', text: 'Crystal clear. Love how clean the UI is.', time: '16:13' },
    ],
  },
  {
    id: 'calls',
    label: 'Calls',
    title: 'Low-latency voice & video calls powered by WebRTC.',
    description:
      'Jump straight from a chat into a crisp voice or video call with native Android call notifications and instant answer controls.',
    bullets: [
      'Peer-to-peer WebRTC voice and video calling',
      'Dedicated Calls history tab and quick redial',
      'Native incoming call notifications with answer and decline actions',
    ],
    preview: [
      { from: 'in', text: 'Incoming audio call · 02:14', time: '11:04' },
      { from: 'out', text: 'Audio was super clear even on mobile data.', time: '11:06' },
      { from: 'in', text: 'WebRTC makes a huge difference.', time: '11:06' },
    ],
  },
  {
    id: 'groups',
    label: 'Groups',
    title: 'Organized rooms, contacts, and user badges.',
    description:
      'Manage group conversations easily with dedicated Contacts and Chats tabs, room management sheets, and verified user badges.',
    bullets: [
      'Dedicated Chats, Calls, and Contacts panes',
      'Clean room management controls for admins',
      'Fast Google Sign-In and simple profile setup',
    ],
    preview: [
      { from: 'in', text: 'Added everyone to the weekend trip room.', time: '09:00' },
      { from: 'out', text: 'Nice, I will drop the photos right here.', time: '09:04' },
      { from: 'in', text: 'All set and notifications are working great.', time: '09:06' },
    ],
  },
];

export const SECURITY_PILLARS = [
  {
    title: 'Secure Google Sign-In',
    desc: 'Fast, verified authentication keeps your profile protected with zero messy password resets.',
  },
  {
    title: 'Strict Firestore Rules',
    desc: 'Server-side security rules ensure only authorized members can read or post inside private rooms.',
  },
  {
    title: 'Zero Ad Profiles',
    desc: 'Bolio contains no ads, no third-party data brokers, and no sneaky behavioral tracking.',
  },
  {
    title: 'Direct WebRTC Calling',
    desc: 'Voice and video calls connect efficiently with clean call controls and reliable background handling.',
  },
];

export const RELEASE_NOTES = [
  { version: 'Bolio Android APK', date: 'Available Now', note: 'Direct install from this site with real-time chats, WebRTC calls, voice notes, and background sync.' },
  { version: 'Bolio iOS', date: 'Coming Soon', note: 'Native iPhone App Store build is in preparation and coming very soon.' },
];

export const FAQS = [
  {
    q: 'Is Bolio free for everyone?',
    a: 'Yes. Bolio is a public messaging and calling app built in Nepal for everyone—completely free with zero ads.',
  },
  {
    q: 'How do I download Bolio on Android?',
    a: 'Click any Download for Android button on this website to download Bolio.apk directly and install it on your phone.',
  },
  {
    q: 'When is Bolio coming to iPhone (iOS)?',
    a: 'Bolio is currently available on Android only. The iOS App Store version is coming very soon.',
  },
  {
    q: 'Does Bolio support voice and video calls?',
    a: 'Yes. Bolio includes built-in WebRTC voice and video calling with a dedicated Calls tab and incoming call notifications.',
  },
  {
    q: 'How do I sign in?',
    a: 'Bolio supports fast Google Sign-In so you can set up your profile and start chatting in seconds.',
  },
];
