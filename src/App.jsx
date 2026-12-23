import React, { useEffect, useRef, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  ArrowRight,
  CheckCircle2,
  ChevronDown,
  Globe,
  Lock,
  MessageCircle,
  Mic,
  Moon,
  Send,
  Shield,
  ShieldCheck,
  Smartphone,
  Sun,
  Users,
  WifiOff,
  Zap,
} from 'lucide-react';
import { FAQS, FEATURE_TABS, NAV_ITEMS, RELEASE_NOTES, SECURITY_PILLARS, STATS } from './data/content.js';

function AndroidIcon({ size = 18 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M17.523 15.341a.857.857 0 1 1 0-1.714.857.857 0 0 1 0 1.714m-11.046 0a.857.857 0 1 1 0-1.714.857.857 0 0 1 0 1.714m11.404-6.02 1.997-3.46a.416.416 0 0 0-.152-.567.416.416 0 0 0-.568.152L17.136 8.95a11.96 11.96 0 0 0-5.136-1.124c-1.86 0-3.615.405-5.136 1.124L4.842 5.446a.416.416 0 0 0-.568-.152.416.416 0 0 0-.152.567l1.997 3.46C2.688 11.186.343 14.659 0 18.761h24c-.343-4.102-2.688-7.575-6.119-9.44" />
    </svg>
  );
}

function AppStoreBadge({ onClick }) {
  return (
    <a href="#/download" onClick={onClick} className="store-badge-ios" aria-label="Coming soon on the App Store">
      <svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true">
        <path d="M16.365 1.43c0 1.14-.493 2.27-1.177 3.08-.744.9-1.99 1.57-2.987 1.57-.12 0-.23-.02-.3-.03-.01-.06-.04-.22-.04-.39 0-1.15.572-2.27 1.206-2.98.804-.94 2.142-1.64 3.248-1.68.03.13.05.28.05.43zm4.565 15.71c-.03.07-.463 1.58-1.518 3.12-.945 1.34-1.94 2.71-3.43 2.71-1.517 0-1.9-.88-3.63-.88-1.698 0-2.302.91-3.67.91-1.377 0-2.332-1.26-3.428-2.8-1.287-1.82-2.323-4.63-2.323-7.28 0-4.28 2.797-6.55 5.552-6.55 1.448 0 2.675.95 3.6.95.865 0 2.222-1.01 3.902-1.01.613 0 2.886.06 4.374 2.19-.13.09-2.383 1.37-2.383 4.19 0 3.26 2.854 4.42 2.955 4.45z" />
      </svg>
      <span className="store-badge-text">
        <small>Coming soon on the</small>
        <strong>App Store</strong>
      </span>
    </a>
  );
}

const pageMotion = {
  initial: { opacity: 0, y: 16 },
  animate: { opacity: 1, y: 0, transition: { duration: 0.35, ease: [0.22, 1, 0.36, 1] } },
  exit: { opacity: 0, y: -12, transition: { duration: 0.2 } },
};

const REPLIES = [
  'Instant delivery powered by real-time sync.',
  'Bolio is free and open to everyone with zero ads.',
  'Android APK is live right now. iOS is coming very soon.',
];

const APK_META = {
  version: 'v1.0.4',
  size: '23.07 MB',
  sha256: '23F5CEB3E870FBD42F8087F353B25275AFB2BB91E597DB41A982E4D88FFFC288',
};

function getRouteFromHash() {
  const hash = window.location.hash.replace(/^#\/?/, '').trim();
  if (['features', 'security', 'download', 'faq'].includes(hash)) return hash;
  return 'home';
}

export default function App() {
  const [route, setRoute] = useState(getRouteFromHash);
  const [theme, setTheme] = useState(() => localStorage.getItem('bolio-theme') || 'light');
  const [activeTab, setActiveTab] = useState('messaging');
  const [openFaq, setOpenFaq] = useState(0);
  const [copiedHash, setCopiedHash] = useState(false);
  const [downloads, setDownloads] = useState(() => Number(localStorage.getItem('bolio-dl') || 0));
  const [waitlistInput, setWaitlistInput] = useState('');
  const [waitlistSaved, setWaitlistSaved] = useState(false);

  const [messages, setMessages] = useState([
    { id: 1, from: 'in', text: 'Welcome to Bolio. Fast chat & WebRTC calling for everyone.', time: 'Now' },
    { id: 2, from: 'in', text: 'Download the Android APK now. iOS is coming very soon.', time: 'Now' },
  ]);
  const [draft, setDraft] = useState('');
  const replyIdx = useRef(0);
  const feedRef = useRef(null);

  useEffect(() => {
    const onHash = () => {
      setRoute(getRouteFromHash());
      window.scrollTo({ top: 0, behavior: 'smooth' });
    };
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, []);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('bolio-theme', theme);
  }, [theme]);

  useEffect(() => {
    if (feedRef.current) feedRef.current.scrollTop = feedRef.current.scrollHeight;
  }, [messages]);

  const navigate = (id) => {
    window.location.hash = id === 'home' ? '#/' : `#/${id}`;
    setRoute(id);
  };

  const trackDownload = () => {
    const next = downloads + 1;
    setDownloads(next);
    localStorage.setItem('bolio-dl', String(next));
  };

  const copyChecksum = async () => {
    try {
      await navigator.clipboard.writeText(APK_META.sha256);
      setCopiedHash(true);
      setTimeout(() => setCopiedHash(false), 1800);
    } catch {
      setCopiedHash(false);
    }
  };

  const submitWaitlist = (e) => {
    e.preventDefault();
    if (!waitlistInput.trim()) return;
    localStorage.setItem('bolio-ios-waitlist', waitlistInput.trim());
    setWaitlistSaved(true);
    setWaitlistInput('');
  };

  const handleSend = (e) => {
    e.preventDefault();
    const text = draft.trim();
    if (!text) return;
    const now = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    setMessages((prev) => [...prev, { id: Date.now(), from: 'out', text, time: now }]);
    setDraft('');
    setTimeout(() => {
      const reply = REPLIES[replyIdx.current % REPLIES.length];
      replyIdx.current += 1;
      setMessages((prev) => [...prev, { id: Date.now() + 1, from: 'in', text: reply, time: now }]);
    }, 550);
  };

  const currentTab = FEATURE_TABS.find((t) => t.id === activeTab) || FEATURE_TABS[0];

  return (
    <>
      <header className="site-header">
        <div className="container nav-inner">
          <a href="#/" className="brand" onClick={() => navigate('home')}>
            <img src="/assets/bolio-icon.png" alt="Bolio logo" style={{ width: 36, height: 36, borderRadius: 10 }} />
            <span className="brand-name">Bolio</span>
          </a>

          <nav className="nav-pills" aria-label="Main navigation">
            {NAV_ITEMS.map((item) => (
              <a
                key={item.id}
                href={item.path}
                className={`nav-pill-link ${route === item.id ? 'active' : ''}`}
                onClick={() => navigate(item.id)}
              >
                {route === item.id && (
                  <motion.span
                    layoutId="navActivePill"
                    className="nav-pill-bg"
                    transition={{ type: 'spring', stiffness: 420, damping: 32 }}
                  />
                )}
                {item.label}
              </a>
            ))}
          </nav>

          <div className="nav-actions">
            <button
              className="icon-btn"
              onClick={() => setTheme((t) => (t === 'light' ? 'dark' : 'light'))}
              aria-label="Toggle theme"
            >
              {theme === 'light' ? <Moon size={18} /> : <Sun size={18} />}
            </button>
            <a href="/assets/Bolio.apk" download="Bolio.apk" className="btn btn-primary btn-sm">
              <AndroidIcon size={15} />
              Get APK
            </a>
          </div>
        </div>
      </header>

      <main>
        <AnimatePresence mode="wait">
          {route === 'home' && (
            <motion.div key="home" {...pageMotion}>
              <section className="hero">
                <div className="container hero-grid">
                  <div>
                    <span className="eyebrow-pill">
                      <Globe size={14} />
                      Open to everyone &middot; Built in Nepal
                    </span>
                    <h1>
                      Modern chat, <span className="gradient-text">finally clean</span> and private.
                    </h1>
                    <p className="lead">
                      Bolio is a fast, ad-free messaging and WebRTC calling app built in Nepal for
                      everyone. Chat, send voice notes, and make crystal-clear calls. Live on
                      Android now, coming soon to iOS.
                    </p>
                    <div className="cta-row">
                      <a href="/assets/Bolio.apk" download="Bolio.apk" className="btn btn-primary btn-lg">
                        <AndroidIcon size={19} />
                        Download for Android
                      </a>
                      <AppStoreBadge onClick={() => navigate('download')} />
                    </div>
                  </div>

                  <div className="phone-frame" aria-label="Interactive chat preview">
                    <div className="phone-top">
                      <div className="phone-user">
                        <img src="/assets/bolio-icon.png" alt="Bolio" style={{ width: 34, height: 34, borderRadius: 10 }} />
                        <div>
                          <div className="phone-name">Bolio Chat</div>
                          <div className="phone-status">
                            <span className="live-dot" />
                            Synced &middot; Online
                          </div>
                        </div>
                      </div>
                      <Lock size={15} style={{ color: 'var(--text-muted)' }} />
                    </div>

                    <div className="chat-feed" ref={feedRef}>
                      {messages.map((m) => (
                        <div key={m.id} className={`msg ${m.from === 'out' ? 'msg-out' : 'msg-in'}`}>
                          {m.text}
                          <span className="msg-time">{m.time}</span>
                        </div>
                      ))}
                    </div>

                    <form className="chat-bar" onSubmit={handleSend}>
                      <input
                        type="text"
                        value={draft}
                        onChange={(e) => setDraft(e.target.value)}
                        placeholder="Type a message..."
                      />
                      <button type="submit" className="send-btn" aria-label="Send message">
                        <Send size={16} />
                      </button>
                    </form>
                  </div>
                </div>

                <div className="container">
                  <div className="stats-grid">
                    {STATS.map((s) => (
                      <div className="stat-card" key={s.label}>
                        <strong>{s.value}</strong>
                        <span>{s.label}</span>
                      </div>
                    ))}
                  </div>
                </div>
              </section>

              <section className="page-section">
                <div className="container">
                  <div className="grid-3">
                    <div className="card">
                      <div className="icon-box"><Zap size={22} /></div>
                      <h3>Lightning Fast</h3>
                      <p>Instant delivery tuned for both fast Wi-Fi and low-bandwidth mobile data.</p>
                    </div>
                    <div className="card">
                      <div className="icon-box"><ShieldCheck size={22} /></div>
                      <h3>Private by Default</h3>
                      <p>Strict Firestore security rules and direct WebRTC calling keep chats yours.</p>
                    </div>
                    <div className="card">
                      <div className="icon-box"><Users size={22} /></div>
                      <h3>Built for Everyone</h3>
                      <p>Simple enough for family chats, organized enough for large groups.</p>
                    </div>
                  </div>

                  <div className="gallery-row">
                    <div className="gallery-card">
                      <img src="/assets/bolio-welcome.jpg" alt="Bolio app welcome preview" />
                      <div className="gallery-caption">Real Bolio mobile welcome artwork designed for clean, fast chats.</div>
                    </div>
                    <div className="gallery-card">
                      <img src="/assets/bolio-icon.png" alt="Bolio app icon" style={{ objectFit: 'contain', padding: '1.5rem', background: 'var(--bg-subtle)' }} />
                      <div className="gallery-caption">Official Bolio Android app icon — native iOS release coming very soon.</div>
                    </div>
                  </div>

                  <div className="banner-cta">
                    <h2>Ready to start chatting on Bolio?</h2>
                    <p>Download the Android APK right now. The iPhone App Store release is coming very soon.</p>
                    <div className="cta-row cta-center">
                      <a href="/assets/Bolio.apk" download="Bolio.apk" className="btn btn-primary btn-lg">
                        <AndroidIcon size={19} />
                        Download for Android
                      </a>
                      <AppStoreBadge onClick={() => navigate('download')} />
                    </div>
                  </div>
                </div>
              </section>
            </motion.div>
          )}

          {route === 'features' && (
            <motion.section key="features" className="page-section" {...pageMotion}>
              <div className="container">
                <div className="page-header">
                  <span className="eyebrow-pill"><Zap size={14} /> Features</span>
                  <h1>Everything you need to stay connected.</h1>
                  <p>Real-time chats, WebRTC voice &amp; video calls, voice notes, and clean group rooms.</p>
                </div>

                <div className="tabs-wrap">
                  <div className="tabs-bar">
                    {FEATURE_TABS.map((tab) => (
                      <button
                        key={tab.id}
                        className={`tab-btn ${activeTab === tab.id ? 'active' : ''}`}
                        onClick={() => setActiveTab(tab.id)}
                      >
                        {activeTab === tab.id && (
                          <motion.span layoutId="featureTab" className="tab-pill" transition={{ type: 'spring', stiffness: 420, damping: 32 }} />
                        )}
                        {tab.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tab-panel">
                  <div>
                    <h3>{currentTab.title}</h3>
                    <p className="lead" style={{ marginBottom: 0 }}>{currentTab.description}</p>
                    <ul className="check-list">
                      {currentTab.bullets.map((b) => (
                        <li key={b}>
                          <CheckCircle2 size={18} className="check-icon" />
                          <span>{b}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                  <div className="chat-feed" style={{ borderRadius: 20, border: '1px solid var(--border)' }}>
                    {currentTab.preview.map((m, idx) => (
                      <div key={idx} className={`msg ${m.from === 'out' ? 'msg-out' : 'msg-in'}`}>
                        {m.text}
                        <span className="msg-time">{m.time}</span>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="grid-3" style={{ marginTop: '1.5rem' }}>
                  <div className="card">
                    <div className="icon-box"><Mic size={22} /></div>
                    <h3>Clear Voice Notes</h3>
                    <p>Record and send smooth audio memos with fast scrubbing and playback.</p>
                  </div>
                  <div className="card">
                    <div className="icon-box"><WifiOff size={22} /></div>
                    <h3>Background Sync</h3>
                    <p>Reliable sync keeps your messages and call alerts up to date.</p>
                  </div>
                  <div className="card">
                    <div className="icon-box"><Smartphone size={22} /></div>
                    <h3>Light &amp; Dark Mode</h3>
                    <p>Comfortable themes crafted for both bright daylight and late-night chats.</p>
                  </div>
                </div>
              </div>
            </motion.section>
          )}

          {route === 'security' && (
            <motion.section key="security" className="page-section" {...pageMotion}>
              <div className="container">
                <div className="page-header">
                  <span className="eyebrow-pill"><Shield size={14} /> Security &amp; Privacy</span>
                  <h1>Your conversations belong strictly to you.</h1>
                  <p>Secure Google Sign-In, strict Firestore rules, and zero third-party ad tracking.</p>
                </div>

                <div className="grid-2">
                  {SECURITY_PILLARS.map((item) => (
                    <div className="card" key={item.title}>
                      <div className="icon-box"><Lock size={22} /></div>
                      <h3>{item.title}</h3>
                      <p>{item.desc}</p>
                    </div>
                  ))}
                </div>
              </div>
            </motion.section>
          )}

          {route === 'download' && (
            <motion.section key="download" className="page-section" {...pageMotion}>
              <div className="container">
                <div className="page-header">
                  <span className="eyebrow-pill"><Smartphone size={14} /> Download Bolio</span>
                  <h1>Get Bolio on Android today.</h1>
                  <p>Download the official Bolio Android APK right now. The native iOS App Store release is coming very soon.</p>
                </div>

                <div className="banner-cta" style={{ marginTop: 0 }}>
                  <div className="cta-row cta-center">
                    <a href="/assets/Bolio.apk" download="Bolio.apk" onClick={trackDownload} className="btn btn-primary btn-lg">
                      <AndroidIcon size={20} />
                      Download Bolio.apk ({APK_META.size})
                      <ArrowRight size={17} />
                    </a>
                    <AppStoreBadge />
                  </div>
                  <p style={{ marginTop: '1.25rem', marginBottom: 0, fontSize: '0.9rem' }}>
                    Direct Android APK install &middot; Free download &middot; Zero ads
                  </p>
                </div>

                <div className="apk-meta-grid">
                  <div className="apk-meta-box">
                    <small>Version</small>
                    <strong>{APK_META.version}</strong>
                  </div>
                  <div className="apk-meta-box">
                    <small>APK Size</small>
                    <strong>{APK_META.size}</strong>
                  </div>
                  <div className="apk-meta-box">
                    <small>Downloads (this browser)</small>
                    <strong>{downloads}</strong>
                  </div>
                </div>

                <div className="checksum-row">
                  <span>SHA-256: {APK_META.sha256}</span>
                  <button type="button" className="copy-chip" onClick={copyChecksum}>
                    {copiedHash ? 'Copied' : 'Copy'}
                  </button>
                </div>

                <div className="waitlist-card">
                  <h3 style={{ fontSize: '1.25rem', marginBottom: '0.35rem' }}>Get notified when iOS launches</h3>
                  <p style={{ color: 'var(--text-muted)', fontSize: '0.92rem' }}>
                    Drop your email or phone number and we will alert you on App Store launch day.
                  </p>
                  {waitlistSaved ? (
                    <p style={{ color: 'var(--accent)', fontWeight: 700, marginTop: '1rem' }}>
                      You are on the iOS waitlist!
                    </p>
                  ) : (
                    <form className="waitlist-form" onSubmit={submitWaitlist}>
                      <input
                        type="text"
                        placeholder="Email or +977 phone number"
                        value={waitlistInput}
                        onChange={(e) => setWaitlistInput(e.target.value)}
                      />
                      <button type="submit" className="btn btn-primary btn-sm">Notify me</button>
                    </form>
                  )}
                </div>

                <div className="release-list">
                  {RELEASE_NOTES.map((r) => (
                    <div className="release-item" key={r.version}>
                      <div>
                        <h3 style={{ fontSize: '1.08rem', marginBottom: '0.25rem' }}>{r.version}</h3>
                        <p style={{ color: 'var(--text-muted)', fontSize: '0.94rem' }}>{r.note}</p>
                      </div>
                      <span className="release-tag">{r.date}</span>
                    </div>
                  ))}
                </div>
              </div>
            </motion.section>
          )}

          {route === 'faq' && (
            <motion.section key="faq" className="page-section" {...pageMotion}>
              <div className="container">
                <div className="page-header">
                  <span className="eyebrow-pill"><MessageCircle size={14} /> Help &amp; FAQ</span>
                  <h1>Frequently asked questions.</h1>
                  <p>Quick answers about Bolio availability, privacy, and how to get started.</p>
                </div>

                <div className="faq-list">
                  {FAQS.map((item, idx) => {
                    const isOpen = openFaq === idx;
                    return (
                      <div className={`faq-item ${isOpen ? 'open' : ''}`} key={item.q}>
                        <button className="faq-trigger" onClick={() => setOpenFaq(isOpen ? -1 : idx)}>
                          <span>{item.q}</span>
                          <motion.span animate={{ rotate: isOpen ? 180 : 0 }} transition={{ duration: 0.2 }}>
                            <ChevronDown size={18} />
                          </motion.span>
                        </button>
                        <AnimatePresence initial={false}>
                          {isOpen && (
                            <motion.div
                              initial={{ height: 0, opacity: 0 }}
                              animate={{ height: 'auto', opacity: 1 }}
                              exit={{ height: 0, opacity: 0 }}
                              transition={{ duration: 0.2 }}
                              style={{ overflow: 'hidden' }}
                            >
                              <div className="faq-answer">{item.a}</div>
                            </motion.div>
                          )}
                        </AnimatePresence>
                      </div>
                    );
                  })}
                </div>
              </div>
            </motion.section>
          )}
        </AnimatePresence>
      </main>

      <footer className="site-footer">
        <div className="container footer-inner">
          <a href="#/" className="brand" onClick={() => navigate('home')}>
            <img src="/assets/bolio-icon.png" alt="Bolio logo" style={{ width: 28, height: 28, borderRadius: 8 }} />
            <span className="brand-name">Bolio</span>
          </a>
          <p className="footer-copy">2026 Bolio. Made in Nepal for everyone. Android live, iOS coming soon.</p>
          <div className="footer-links">
            {NAV_ITEMS.map((item) => (
              <a key={item.id} href={item.path} onClick={() => navigate(item.id)}>
                {item.label}
              </a>
            ))}
          </div>
        </div>
      </footer>
    </>
  );
}
