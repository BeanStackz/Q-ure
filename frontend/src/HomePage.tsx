import { useState } from 'react'
import { Link } from 'react-router-dom'
import './App.css'

const navigation = [
  { label: 'Find care', href: '#care-options' },
  { label: 'How it works', href: '#how-it-works' },
  { label: 'For providers', href: '#for-providers' },
]

const careOptions = [
  {
    number: '01',
    title: 'Find the right doctor',
    description:
      'Explore care options and choose a doctor who feels right for you.',
    className: 'care-card--mint',
  },
  {
    number: '02',
    title: 'Book on your time',
    description:
      'See available appointment times and book without the back-and-forth.',
    className: 'care-card--peach',
  },
  {
    number: '03',
    title: 'Keep care connected',
    description:
      'Bring appointments, health details and follow-ups together in one place.',
    className: 'care-card--lavender',
  },
]

const careSteps = [
  {
    number: '1',
    title: 'Create your account',
    description: 'Set up your profile and tell us a little about yourself.',
  },
  {
    number: '2',
    title: 'Choose your doctor',
    description: 'Browse doctors and find an appointment that works for you.',
  },
  {
    number: '3',
    title: 'Stay on top of care',
    description: 'View appointments and keep your health information handy.',
  },
]

function BrandMark() {
  return (
    <span className="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 40 40" fill="none">
        <path
          d="M20 3.5a16.5 16.5 0 1 0 11.67 4.83"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
        />
        <path
          d="M20 12v16M12 20h16"
          stroke="currentColor"
          strokeWidth="3.5"
          strokeLinecap="round"
        />
      </svg>
    </span>
  )
}

function ArrowIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 20 20" fill="none">
      <path
        d="M4.2 10h11.6m-4.8-4.8 4.8 4.8-4.8 4.8"
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function HomePage() {
  const [menuOpen, setMenuOpen] = useState(false)

  const closeMenu = () => setMenuOpen(false)

  return (
    <div className="site-shell">
      <header className="site-header">
        <Link className="brand" to="/" aria-label="Q-ure home" onClick={closeMenu}>
          <BrandMark />
          <span>Q-ure</span>
        </Link>

        <button
          className="menu-toggle"
          type="button"
          aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
          aria-expanded={menuOpen}
          aria-controls="primary-navigation"
          onClick={() => setMenuOpen((open) => !open)}
        >
          <span />
          <span />
        </button>

        <nav
          className={`primary-navigation${menuOpen ? ' is-open' : ''}`}
          id="primary-navigation"
          aria-label="Main navigation"
        >
          {navigation.map((item) => (
            <a key={item.href} href={item.href} onClick={closeMenu}>
              {item.label}
            </a>
          ))}
          <Link className="auth-nav-link" to="/login" onClick={closeMenu}>
            Sign in
          </Link>
          <Link className="mobile-nav-cta" to="/signup" onClick={closeMenu}>
            Get started <ArrowIcon />
          </Link>
        </nav>

        <Link className="button button--small header-cta" to="/signup">
          Get started <ArrowIcon />
        </Link>
      </header>

      <main>
        <section className="hero-section" id="home">
          <div className="hero-copy">
            <p className="eyebrow">
              <span className="eyebrow-dot" />
              A more thoughtful way to care
            </p>
            <h1>
              Your health,
              <br />
              <span>in good hands.</span>
            </h1>
            <p className="hero-description">
              Find a doctor, book an appointment and keep your care moving
              forward — all in one calm, simple place.
            </p>
            <div className="hero-actions">
              <a className="button" href="#care-options">
                Find your care team <ArrowIcon />
              </a>
              <a className="text-link" href="#how-it-works">
                See how it works
              </a>
            </div>
            <div className="hero-reassurance">
              <span className="reassurance-icon" aria-hidden="true">
                <svg viewBox="0 0 20 20" fill="none">
                  <path
                    d="m5 10.2 3.1 3.1L15.5 6"
                    stroke="currentColor"
                    strokeWidth="1.8"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </span>
              Care that puts people first, at every step
            </div>
          </div>

          <div className="hero-visual" aria-label="A preview of the Q-ure care experience">
            <div className="visual-orbit visual-orbit--one" />
            <div className="visual-orbit visual-orbit--two" />
            <div className="visual-spark visual-spark--one">✳</div>
            <div className="visual-spark visual-spark--two">✳</div>

            <div className="floating-note floating-note--top">
              <span className="note-icon" aria-hidden="true">
                <svg viewBox="0 0 20 20" fill="none">
                  <path
                    d="M10 17s-6.5-3.8-6.5-8.5a3.5 3.5 0 0 1 6.5-1.8 3.5 3.5 0 0 1 6.5 1.8C16.5 13.2 10 17 10 17Z"
                    stroke="currentColor"
                    strokeWidth="1.5"
                    strokeLinejoin="round"
                  />
                </svg>
              </span>
              <span>
                <strong>Care, made personal</strong>
                <small>Built around you</small>
              </span>
            </div>

            <div className="appointment-preview">
              <div className="preview-heading">
                <span>YOUR CARE, AT A GLANCE</span>
                <span className="preview-status">
                  <span /> Preview
                </span>
              </div>
              <div className="preview-greeting">
                <span className="preview-sun" aria-hidden="true">☀</span>
                <div>
                  <p>A little more peace of mind</p>
                  <span>Your care journey starts here.</span>
                </div>
              </div>
              <div className="preview-divider" />
              <div className="next-visit-label">A BETTER WAY TO GET CARE</div>
              <div className="doctor-preview">
                <div className="doctor-avatar" aria-hidden="true">
                  <span>MD</span>
                  <i />
                </div>
                <div className="doctor-details">
                  <strong>Care that fits you</strong>
                  <span>Find a doctor who gets it</span>
                </div>
                <span className="doctor-arrow" aria-hidden="true">
                  <ArrowIcon />
                </span>
              </div>
              <a className="preview-link" href="#care-options">
                Explore your options <ArrowIcon />
              </a>
            </div>

            <div className="floating-note floating-note--bottom">
              <span className="calendar-icon" aria-hidden="true">
                <svg viewBox="0 0 22 22" fill="none">
                  <rect
                    x="3.25"
                    y="5"
                    width="15.5"
                    height="13.5"
                    rx="2.5"
                    stroke="currentColor"
                    strokeWidth="1.5"
                  />
                  <path
                    d="M7.5 3.5v3M14.5 3.5v3M3.5 9h15"
                    stroke="currentColor"
                    strokeWidth="1.5"
                    strokeLinecap="round"
                  />
                  <path
                    d="m8.5 13 1.5 1.5 3.5-3.5"
                    stroke="currentColor"
                    strokeWidth="1.5"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </span>
              <span>
                <strong>Care on your schedule</strong>
                <small>Appointments made simpler</small>
              </span>
            </div>
          </div>
        </section>

        <section className="trust-strip" aria-label="Q-ure care benefits">
          <p>Good care should feel easier</p>
          <div className="trust-items">
            <span><i /> Thoughtful care</span>
            <span><i /> Less to manage</span>
            <span><i /> More peace of mind</span>
          </div>
        </section>

        <section className="care-section section-wrap" id="care-options">
          <div className="section-heading">
            <p className="eyebrow">CARE THAT CONNECTS</p>
            <div className="section-heading-row">
              <h2>Everything you need to feel good about your care.</h2>
              <p>
                The little things add up. We bring the important parts of your
                healthcare experience together, so you can focus on you.
              </p>
            </div>
          </div>

          <div className="care-grid">
            {careOptions.map((option) => (
              <article className={`care-card ${option.className}`} key={option.number}>
                <span className="card-number">{option.number}</span>
                <div className="card-decoration" aria-hidden="true">
                  {option.number === '01' ? (
                    <svg viewBox="0 0 64 64" fill="none">
                      <circle cx="27" cy="27" r="15" stroke="currentColor" strokeWidth="3" />
                      <path d="m38 38 13 13M21 27h12m-6-6v12" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
                    </svg>
                  ) : option.number === '02' ? (
                    <svg viewBox="0 0 64 64" fill="none">
                      <rect x="12" y="15" width="40" height="37" rx="8" stroke="currentColor" strokeWidth="3" />
                      <path d="M21 10v11m22-11v11M12 26h40m-27 12 5 5 10-10" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
                    </svg>
                  ) : (
                    <svg viewBox="0 0 64 64" fill="none">
                      <path d="M32 53S9 40 9 23a12 12 0 0 1 23-5 12 12 0 0 1 23 5c0 17-23 30-23 30Z" stroke="currentColor" strokeWidth="3" strokeLinejoin="round" />
                      <path d="M22 31h7l4-8 5 17 4-9h7" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
                    </svg>
                  )}
                </div>
                <h3>{option.title}</h3>
                <p>{option.description}</p>
                <a className="card-link" href="#get-started" aria-label={`Learn more: ${option.title}`}>
                  <ArrowIcon />
                </a>
              </article>
            ))}
          </div>
        </section>

        <section className="steps-section" id="how-it-works">
          <div className="steps-inner section-wrap">
            <div className="steps-intro">
              <p className="eyebrow">A FEW SIMPLE STEPS</p>
              <h2>Better care, without the extra steps.</h2>
              <p>
                Getting started should feel easy. Q-ure helps you move from
                searching for care to feeling supported.
              </p>
              <a className="text-link" href="#get-started">
                Start your care journey <ArrowIcon />
              </a>
            </div>
            <div className="steps-list">
              {careSteps.map((step) => (
                <article className="step-item" key={step.number}>
                  <span className="step-number">{step.number}</span>
                  <div>
                    <h3>{step.title}</h3>
                    <p>{step.description}</p>
                  </div>
                  {step.number !== '3' && <span className="step-connector" aria-hidden="true" />}
                </article>
              ))}
            </div>
          </div>
        </section>

        <section className="provider-section section-wrap" id="for-providers">
          <div className="provider-art" aria-hidden="true">
            <div className="provider-art-circle">
              <span className="provider-cross">+</span>
              <span className="provider-art-dot provider-art-dot--one" />
              <span className="provider-art-dot provider-art-dot--two" />
              <span className="provider-art-dot provider-art-dot--three" />
            </div>
            <div className="provider-art-caption">
              <BrandMark />
              <span>Care works better, together.</span>
            </div>
          </div>
          <div className="provider-copy">
            <p className="eyebrow">FOR CARE PROVIDERS</p>
            <h2>More time for the people who count on you.</h2>
            <p>
              A clearer view of appointments, patient visits and follow-ups
              helps you spend less time juggling and more time caring.
            </p>
            <Link className="button button--light" to="/signup?role=doctor">
              Discover Q-ure for providers <ArrowIcon />
            </Link>
          </div>
        </section>

        <section className="closing-section section-wrap" id="get-started">
          <div className="closing-content">
            <p className="eyebrow">YOUR NEXT STEP, MADE SIMPLE</p>
            <h2>Let’s make your care feel more connected.</h2>
            <p>
              Whether you’re looking for care or providing it, a better
              healthcare experience starts here.
            </p>
            <div className="closing-actions">
              <Link className="button" to="/signup">
                Explore patient care <ArrowIcon />
              </Link>
              <Link className="button button--outline" to="/signup?role=doctor">
                I’m a care provider
              </Link>
            </div>
          </div>
          <div className="closing-decoration" aria-hidden="true">
            <BrandMark />
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <Link className="brand footer-brand" to="/">
          <BrandMark />
          <span>Q-ure</span>
        </Link>
        <p>Thoughtful care, made easier.</p>
        <a className="back-to-top" href="#home">
          Back to top <span aria-hidden="true">↑</span>
        </a>
        <small>© 2026 Q-ure. All rights reserved.</small>
      </footer>
    </div>
  )
}

export default HomePage
