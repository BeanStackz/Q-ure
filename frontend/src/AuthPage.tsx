import { useEffect, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import {
  Link,
  useLocation,
  useNavigate,
  useSearchParams,
} from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import {
  requestPasswordReset,
  login,
  registerDoctor,
  registerPatient,
  resendVerification,
  resetPassword,
  verifyEmail,
} from './lib/authApi'

type AuthMode =
  | 'login'
  | 'signup'
  | 'verify'
  | 'forgot'
  | 'reset'
  | 'password-change'
type AccountRole = 'patient' | 'doctor'

type DoctorFields = {
  displayName: string
  specialization: string
  qualifications: string
  experienceYears: string
  bio: string
  department: string
  consultationFee: string
  clinicAddress: string
}

const emptyDoctorFields: DoctorFields = {
  displayName: '',
  specialization: '',
  qualifications: '',
  experienceYears: '',
  bio: '',
  department: '',
  consultationFee: '',
  clinicAddress: '',
}

function getNavigationNotice(state: unknown): string {
  if (typeof state === 'object' && state !== null && 'notice' in state) {
    const notice = (state as { notice?: unknown }).notice
    return typeof notice === 'string' ? notice : ''
  }
  return ''
}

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

function AuthLayout({
  mode,
  children,
}: {
  mode: AuthMode
  children: ReactNode
}) {
  const panelMessage =
    mode === 'login'
      ? 'A more thoughtful way to manage your health.'
      : mode === 'signup'
        ? 'Small steps toward care that feels more connected.'
        : mode === 'password-change'
          ? 'Keep your account safe with a password only you know.'
          : mode === 'forgot' || mode === 'reset'
            ? 'A secure way to get back to your care.'
            : 'One last step to make your care feel more connected.'

  return (
    <div className="auth-page">
      <aside className="auth-aside">
        <Link className="auth-brand" to="/" aria-label="Q-ure home">
          <BrandMark />
          <span>Q-ure</span>
        </Link>
        <div className="auth-aside-copy">
          <p className="auth-aside-eyebrow">CARE THAT FEELS LIKE CARE</p>
          <h1>{panelMessage}</h1>
          <p>
            Find your way to better care with a little more ease and a lot more
            peace of mind.
          </p>
        </div>
        <div className="auth-aside-art" aria-hidden="true">
          <span className="auth-art-ring auth-art-ring--outer" />
          <span className="auth-art-ring auth-art-ring--inner" />
          <span className="auth-art-cross">+</span>
          <span className="auth-art-spark auth-art-spark--one">✳</span>
          <span className="auth-art-spark auth-art-spark--two">✳</span>
        </div>
        <p className="auth-aside-foot">Thoughtful care, made easier.</p>
      </aside>

      <main className="auth-main">
        <Link className="auth-back-link" to="/">
          <span aria-hidden="true">←</span> Back to home
        </Link>
        <div className="auth-form-wrap">{children}</div>
      </main>
    </div>
  )
}

function Field({
  label,
  name,
  type = 'text',
  value,
  onChange,
  placeholder,
  required = false,
  min,
  maxLength,
  autoComplete,
}: {
  label: string
  name: string
  type?: string
  value: string
  onChange: (value: string) => void
  placeholder?: string
  required?: boolean
  min?: number
  maxLength?: number
  autoComplete?: string
}) {
  return (
    <label className="auth-field" htmlFor={name}>
      <span>{label}</span>
      <input
        id={name}
        name={name}
        type={type}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        required={required}
        min={min}
        maxLength={maxLength}
        autoComplete={autoComplete}
      />
    </label>
  )
}

function FormNotice({
  error,
  success,
}: {
  error: string
  success: string
}) {
  if (!error && !success) {
    return null
  }

  return (
    <div
      className={`form-notice${error ? ' form-notice--error' : ' form-notice--success'}`}
      role={error ? 'alert' : 'status'}
      aria-live="polite"
    >
      {error || success}
    </div>
  )
}

function LoginForm() {
  const navigate = useNavigate()
  const location = useLocation()
  const { signIn, sessionNotice } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState(
    getNavigationNotice(location.state) || sessionNotice,
  )
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setNotice('')
    setSubmitting(true)

    try {
      const response = await login(email.trim(), password)
      const session = signIn(response)
      navigate(
        session.mustChangePassword
          ? '/change-password?required=1'
          : '/account',
        { replace: true },
      )
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to sign in. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout mode="login">
      <div className="auth-heading">
        <p className="eyebrow">WELCOME BACK</p>
        <h2>Sign in to Q-ure</h2>
        <p>Your care journey is right where you left it.</p>
      </div>

      <form className="auth-form" onSubmit={handleSubmit}>
        <Field
          label="Email address"
          name="login-email"
          type="email"
          value={email}
          onChange={setEmail}
          placeholder="you@example.com"
          required
          autoComplete="email"
        />
        <Field
          label="Password"
          name="login-password"
          type="password"
          value={password}
          onChange={setPassword}
          placeholder="Enter your password"
          required
          autoComplete="current-password"
        />
        <div className="forgot-link-row">
          <Link to="/forgot-password">Forgot your password?</Link>
        </div>
        <FormNotice error={error} success={notice} />
        <button className="auth-submit" type="submit" disabled={submitting}>
          {submitting ? 'Signing in…' : 'Sign in'} <ArrowIcon />
        </button>
      </form>

      <p className="auth-switch">
        New to Q-ure? <Link to="/signup">Create an account</Link>
      </p>
      <p className="auth-secure-note">
        Your health information is handled with care.
      </p>
    </AuthLayout>
  )
}

function SignupForm() {
  const [searchParams] = useSearchParams()
  const [role, setRole] = useState<AccountRole>(
    searchParams.get('role') === 'doctor' ? 'doctor' : 'patient',
  )
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [doctor, setDoctor] = useState<DoctorFields>(emptyDoctorFields)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState(false)
  const [resendMessage, setResendMessage] = useState('')
  const [resending, setResending] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  function updateDoctorField(field: keyof DoctorFields, value: string) {
    setDoctor((current) => ({ ...current, [field]: value }))
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setResendMessage('')

    if (password !== confirmPassword) {
      setError('Your passwords do not match.')
      return
    }
    if (password.length < 8 || password.length > 72) {
      setError('Password must be between 8 and 72 characters.')
      return
    }

    setSubmitting(true)
    try {
      if (role === 'patient') {
        await registerPatient({ email: email.trim(), password })
      } else {
        await registerDoctor({
          email: email.trim(),
          password,
          profile: {
            displayName: doctor.displayName.trim(),
            specialization: doctor.specialization.trim(),
            qualifications: doctor.qualifications.trim(),
            experienceYears: Number(doctor.experienceYears),
            bio: doctor.bio.trim(),
            department: doctor.department.trim(),
            consultationFee: Number(doctor.consultationFee),
            clinicAddress: doctor.clinicAddress.trim(),
          },
        })
      }
      setSuccess(true)
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to create your account. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleResendVerification() {
    setResendMessage('')
    setError('')
    setResending(true)
    try {
      await resendVerification(email.trim())
      setResendMessage(
        'If your account still needs verification, a new email is on its way.',
      )
    } catch (resendError) {
      setError(
        resendError instanceof Error
          ? resendError.message
          : 'Unable to request another verification email.',
      )
    } finally {
      setResending(false)
    }
  }

  if (success) {
    return (
      <AuthLayout mode="signup">
        <div className="auth-success-mark" aria-hidden="true">
          <svg viewBox="0 0 32 32" fill="none">
            <path
              d="m7 16 6 6L25 10"
              stroke="currentColor"
              strokeWidth="2.5"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
        </div>
        <div className="auth-heading">
          <p className="eyebrow">YOU’RE ALMOST THERE</p>
          <h2>Check your inbox</h2>
          <p>
            We’ve sent a verification link to <strong>{email}</strong>. Verify
            your email to activate your {role} account.
          </p>
        </div>
        <FormNotice error={error} success={resendMessage} />
        <button
          className="auth-secondary-action"
          type="button"
          onClick={handleResendVerification}
          disabled={resending}
        >
          {resending ? 'Sending…' : 'Resend verification email'}
        </button>
        <p className="auth-switch">
          Already verified? <Link to="/login">Sign in</Link>
        </p>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout mode="signup">
      <div className="auth-heading">
        <p className="eyebrow">GET STARTED WITH Q-URE</p>
        <h2>Create your account</h2>
        <p>Choose your account type and we’ll take it from there.</p>
      </div>

      <div className="role-switch" role="group" aria-label="Choose account type">
        <button
          type="button"
          className={role === 'patient' ? 'is-selected' : ''}
          aria-pressed={role === 'patient'}
          onClick={() => setRole('patient')}
        >
          I’m a patient
        </button>
        <button
          type="button"
          className={role === 'doctor' ? 'is-selected' : ''}
          aria-pressed={role === 'doctor'}
          onClick={() => setRole('doctor')}
        >
          I’m a doctor
        </button>
      </div>

      <form className="auth-form signup-form" onSubmit={handleSubmit}>
        <Field
          label="Email address"
          name="signup-email"
          type="email"
          value={email}
          onChange={setEmail}
          placeholder="you@example.com"
          required
          autoComplete="email"
        />

        {role === 'doctor' && (
          <div className="doctor-signup-fields">
            <p className="form-section-label">Professional details</p>
            <Field
              label="Display name"
              name="doctor-name"
              value={doctor.displayName}
              onChange={(value) => updateDoctorField('displayName', value)}
              placeholder="Dr. Alex Morgan"
              required
              maxLength={150}
              autoComplete="name"
            />
            <div className="auth-field-row">
              <Field
                label="Specialization"
                name="doctor-specialization"
                value={doctor.specialization}
                onChange={(value) => updateDoctorField('specialization', value)}
                placeholder="Cardiology"
                required
                maxLength={150}
              />
              <Field
                label="Qualifications"
                name="doctor-qualifications"
                value={doctor.qualifications}
                onChange={(value) => updateDoctorField('qualifications', value)}
                placeholder="MD"
                required
                maxLength={500}
              />
            </div>
            <div className="auth-field-row">
              <Field
                label="Years of experience"
                name="doctor-experience"
                type="number"
                value={doctor.experienceYears}
                onChange={(value) => updateDoctorField('experienceYears', value)}
                placeholder="0"
                required
                min={0}
              />
              <Field
                label="Consultation fee"
                name="doctor-fee"
                type="number"
                value={doctor.consultationFee}
                onChange={(value) => updateDoctorField('consultationFee', value)}
                placeholder="0"
                required
                min={0}
              />
            </div>
            <Field
              label="Department (optional)"
              name="doctor-department"
              value={doctor.department}
              onChange={(value) => updateDoctorField('department', value)}
              placeholder="Department"
              maxLength={150}
            />
            <Field
              label="Clinic address (optional)"
              name="doctor-clinic-address"
              value={doctor.clinicAddress}
              onChange={(value) => updateDoctorField('clinicAddress', value)}
              placeholder="Street, city"
              maxLength={5000}
            />
            <label className="auth-field" htmlFor="doctor-bio">
              <span>About your practice (optional)</span>
              <textarea
                id="doctor-bio"
                name="doctor-bio"
                value={doctor.bio}
                onChange={(event) => updateDoctorField('bio', event.target.value)}
                placeholder="A short introduction for your patients"
                maxLength={5000}
                rows={3}
              />
            </label>
          </div>
        )}

        <Field
          label="Password"
          name="signup-password"
          type="password"
          value={password}
          onChange={setPassword}
          placeholder="At least 8 characters"
          required
          autoComplete="new-password"
        />
        <Field
          label="Confirm password"
          name="signup-confirm-password"
          type="password"
          value={confirmPassword}
          onChange={setConfirmPassword}
          placeholder="Re-enter your password"
          required
          autoComplete="new-password"
        />
        <p className="password-help">Use 8–72 characters.</p>
        <FormNotice error={error} success="" />
        <button className="auth-submit" type="submit" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Create account'} <ArrowIcon />
        </button>
        <p className="terms-copy">
          By creating an account, you agree to use Q-ure responsibly and keep
          your sign-in details private.
        </p>
      </form>

      <p className="auth-switch">
        Already have an account? <Link to="/login">Sign in</Link>
      </p>
    </AuthLayout>
  )
}

function VerifyEmailForm() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const [token, setToken] = useState(searchParams.get('token') ?? '')
  const [error, setError] = useState('')
  const [verified, setVerified] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await verifyEmail(token.trim())
      setVerified(true)
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to verify your email. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout mode="verify">
      <div className={`auth-success-mark${verified ? '' : ' auth-success-mark--soft'}`} aria-hidden="true">
        <svg viewBox="0 0 32 32" fill="none">
          <path
            d="m7 16 6 6L25 10"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </div>
      <div className="auth-heading">
        <p className="eyebrow">{verified ? 'EMAIL VERIFIED' : 'EMAIL VERIFICATION'}</p>
        <h2>{verified ? 'You’re all set' : 'Confirm your email'}</h2>
        <p>
          {verified
            ? 'Your email is verified. Sign in to continue to Q-ure.'
            : 'Follow the link in your email to verify your Q-ure account.'}
        </p>
      </div>

      {!verified ? (
        <form className="auth-form" onSubmit={handleSubmit}>
          <Field
            label="Verification token"
            name="verification-token"
            value={token}
            onChange={setToken}
            placeholder="Paste your verification token"
            required
          />
          <FormNotice error={error} success="" />
          <button className="auth-submit" type="submit" disabled={submitting}>
            {submitting ? 'Verifying…' : 'Verify email'} <ArrowIcon />
          </button>
        </form>
      ) : (
        <button className="auth-submit" type="button" onClick={() => navigate('/login')}>
          Continue to sign in <ArrowIcon />
        </button>
      )}

      {!verified && (
        <p className="auth-switch">
          Need an account? <Link to="/signup">Create one</Link>
        </p>
      )}
    </AuthLayout>
  )
}

function ForgotPasswordForm() {
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSuccess('')
    setSubmitting(true)
    try {
      await requestPasswordReset(email.trim())
      setSuccess(
        'If an account exists for that email, password reset instructions will be sent.',
      )
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to request a password reset. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout mode="forgot">
      <div className="auth-heading">
        <p className="eyebrow">ACCOUNT RECOVERY</p>
        <h2>Forgot your password?</h2>
        <p>
          Enter your email and, if there’s an account for it, we’ll send a
          password reset link.
        </p>
      </div>
      <form className="auth-form" onSubmit={handleSubmit}>
        <Field
          label="Email address"
          name="forgot-email"
          type="email"
          value={email}
          onChange={setEmail}
          placeholder="you@example.com"
          required
          autoComplete="email"
        />
        <FormNotice error={error} success={success} />
        <button className="auth-submit" type="submit" disabled={submitting}>
          {submitting ? 'Sending…' : 'Send reset link'} <ArrowIcon />
        </button>
      </form>
      <p className="auth-switch">
        Remembered it? <Link to="/login">Back to sign in</Link>
      </p>
    </AuthLayout>
  )
}

function ResetPasswordForm() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const { clearSession } = useAuth()
  const token = searchParams.get('token') ?? ''
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')

    if (!token) {
      setError('This reset link is missing its token. Request a new link.')
      return
    }
    if (password.length < 12 || password.length > 72) {
      setError('Password must be between 12 and 72 characters.')
      return
    }
    if (password !== confirmPassword) {
      setError('Your passwords do not match.')
      return
    }

    setSubmitting(true)
    try {
      await resetPassword(token, password)
      clearSession()
      navigate('/login', {
        replace: true,
        state: { notice: 'Password reset. Sign in with your new password.' },
      })
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to reset your password. Request a new reset link.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout mode="reset">
      <div className="auth-heading">
        <p className="eyebrow">CHOOSE A NEW PASSWORD</p>
        <h2>Reset your password</h2>
        <p>Choose a new password to secure your Q-ure account.</p>
      </div>
      {!token && (
        <FormNotice
          error="This reset link is missing its token. Request a new link to continue."
          success=""
        />
      )}
      <form className="auth-form" onSubmit={handleSubmit}>
        <Field
          label="New password"
          name="reset-password"
          type="password"
          value={password}
          onChange={setPassword}
          placeholder="At least 12 characters"
          required
          maxLength={72}
          autoComplete="new-password"
        />
        <Field
          label="Confirm new password"
          name="reset-confirm-password"
          type="password"
          value={confirmPassword}
          onChange={setConfirmPassword}
          placeholder="Re-enter your new password"
          required
          maxLength={72}
          autoComplete="new-password"
        />
        <p className="password-help">Use 12–72 characters.</p>
        <FormNotice error={error} success="" />
        <button
          className="auth-submit"
          type="submit"
          disabled={submitting || !token}
        >
          {submitting ? 'Updating…' : 'Set new password'} <ArrowIcon />
        </button>
      </form>
      <p className="auth-switch">
        Need a fresh link? <Link to="/forgot-password">Request a reset</Link>
      </p>
    </AuthLayout>
  )
}

function ChangePasswordForm() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const { authenticatedPost, clearSession, session, signOut } = useAuth()
  const forcedChange =
    searchParams.get('required') === '1' || session?.mustChangePassword === true
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')

    if (newPassword.length < 12 || newPassword.length > 72) {
      setError('New password must be between 12 and 72 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Your new passwords do not match.')
      return
    }
    if (newPassword === currentPassword) {
      setError('Choose a new password different from your current one.')
      return
    }

    setSubmitting(true)
    try {
      await authenticatedPost<null>('/change-password', {
        currentPassword,
        newPassword,
      })
      clearSession()
      navigate('/login', {
        replace: true,
        state: {
          notice: 'Password changed. Sign in again with your new password.',
        },
      })
    } catch (submitError) {
      setError(
        submitError instanceof Error
          ? submitError.message
          : 'Unable to change your password. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleSignOut() {
    try {
      await signOut()
      navigate('/login', {
        replace: true,
        state: { notice: 'You have signed out of this device.' },
      })
    } catch (signOutError) {
      navigate('/login', {
        replace: true,
        state: {
          notice:
            signOutError instanceof Error
              ? `You are signed out here, but the server could not revoke the refresh token: ${signOutError.message}`
              : 'You are signed out here, but the server could not revoke the refresh token.',
        },
      })
    }
  }

  return (
    <AuthLayout mode="password-change">
      <div className="auth-heading">
        <p className="eyebrow">
          {forcedChange ? 'ACTION REQUIRED' : 'ACCOUNT SECURITY'}
        </p>
        <h2>{forcedChange ? 'Update your password' : 'Change password'}</h2>
        <p>
          {forcedChange
            ? 'Your account needs a new password before you can continue.'
            : 'Choose a new password you haven’t used for this account.'}
        </p>
      </div>
      <form className="auth-form" onSubmit={handleSubmit}>
        <Field
          label="Current password"
          name="current-password"
          type="password"
          value={currentPassword}
          onChange={setCurrentPassword}
          placeholder="Enter your current password"
          required
          autoComplete="current-password"
        />
        <Field
          label="New password"
          name="new-password"
          type="password"
          value={newPassword}
          onChange={setNewPassword}
          placeholder="At least 12 characters"
          required
          maxLength={72}
          autoComplete="new-password"
        />
        <Field
          label="Confirm new password"
          name="confirm-new-password"
          type="password"
          value={confirmPassword}
          onChange={setConfirmPassword}
          placeholder="Re-enter your new password"
          required
          maxLength={72}
          autoComplete="new-password"
        />
        <p className="password-help">Use 12–72 characters.</p>
        <FormNotice error={error} success="" />
        <button className="auth-submit" type="submit" disabled={submitting}>
          {submitting ? 'Updating…' : 'Update password'} <ArrowIcon />
        </button>
      </form>
      {forcedChange ? (
        <button className="auth-secondary-action" type="button" onClick={handleSignOut}>
          Sign out instead
        </button>
      ) : (
        <p className="auth-switch">
          <Link to="/account">Back to account</Link>
        </p>
      )}
    </AuthLayout>
  )
}

export default function AuthPage({ mode }: { mode: AuthMode }) {
  useEffect(() => {
    const titles: Record<AuthMode, string> = {
      login: 'Sign in | Q-ure',
      signup: 'Create account | Q-ure',
      verify: 'Verify email | Q-ure',
      forgot: 'Reset password | Q-ure',
      reset: 'Choose a new password | Q-ure',
      'password-change': 'Change password | Q-ure',
    }
    document.title = titles[mode]

    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [mode])

  if (mode === 'login') {
    return <LoginForm />
  }
  if (mode === 'signup') {
    return <SignupForm />
  }
  if (mode === 'verify') {
    return <VerifyEmailForm />
  }
  if (mode === 'forgot') {
    return <ForgotPasswordForm />
  }
  if (mode === 'reset') {
    return <ResetPasswordForm />
  }
  return <ChangePasswordForm />
}
