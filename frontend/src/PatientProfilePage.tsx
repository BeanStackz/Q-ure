import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AuthApiError } from './lib/authApi'
import type { PatientProfile, PatientProfileInput } from './lib/patientApi'
import { useAuth } from './auth/useAuth'

type ProfileFields = {
  firstName: string
  lastName: string
  dateOfBirth: string
  gender: string
  phoneNumber: string
  addressLine: string
  city: string
  state: string
  postalCode: string
}

const emptyProfile: ProfileFields = {
  firstName: '',
  lastName: '',
  dateOfBirth: '',
  gender: '',
  phoneNumber: '',
  addressLine: '',
  city: '',
  state: '',
  postalCode: '',
}

function mapProfile(profile: PatientProfile): ProfileFields {
  return {
    firstName: profile.firstName,
    lastName: profile.lastName,
    dateOfBirth: profile.dateOfBirth ?? '',
    gender: profile.gender ?? '',
    phoneNumber: profile.phoneNumber ?? '',
    addressLine: profile.addressLine ?? '',
    city: profile.city ?? '',
    state: profile.state ?? '',
    postalCode: profile.postalCode ?? '',
  }
}

function optionalValue(value: string): string | null {
  const trimmed = value.trim()
  return trimmed ? trimmed : null
}

function getYesterday(): string {
  const yesterday = new Date()
  yesterday.setDate(yesterday.getDate() - 1)
  const year = yesterday.getFullYear()
  const month = String(yesterday.getMonth() + 1).padStart(2, '0')
  const day = String(yesterday.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export default function PatientProfilePage() {
  const { authenticatedGet, authenticatedPut, session } = useAuth()
  const navigate = useNavigate()
  const [fields, setFields] = useState<ProfileFields>(emptyProfile)
  const [profileExists, setProfileExists] = useState(false)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [saveError, setSaveError] = useState('')
  const [saving, setSaving] = useState(false)
  const [loadAttempt, setLoadAttempt] = useState(0)

  useEffect(() => {
    let active = true
    authenticatedGet<PatientProfile>('/api/v1/patients/me')
      .then((profile) => {
        if (!active) return
        setFields(mapProfile(profile))
        setProfileExists(true)
      })
      .catch((error: unknown) => {
        if (!active) return
        if (error instanceof AuthApiError && error.status === 404) {
          setFields(emptyProfile)
          setProfileExists(false)
        } else {
          setLoadError(
            error instanceof Error
              ? error.message
              : 'Unable to load your profile. Please try again.',
          )
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [authenticatedGet, loadAttempt])

  useEffect(() => {
    document.title = profileExists
      ? 'Patient profile | Q-ure'
      : 'Set up your profile | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [profileExists])

  function updateField(field: keyof ProfileFields, value: string) {
    setFields((current) => ({ ...current, [field]: value }))
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSaveError('')
    setSaving(true)

    const profile: PatientProfileInput = {
      firstName: fields.firstName.trim(),
      lastName: fields.lastName.trim(),
      dateOfBirth: optionalValue(fields.dateOfBirth),
      gender: optionalValue(fields.gender),
      phoneNumber: optionalValue(fields.phoneNumber),
      addressLine: optionalValue(fields.addressLine),
      city: optionalValue(fields.city),
      state: optionalValue(fields.state),
      postalCode: optionalValue(fields.postalCode),
    }

    try {
      await authenticatedPut<PatientProfile>('/api/v1/patients/me', profile)
      navigate('/account', {
        replace: true,
        state: { notice: 'Your patient profile has been saved.' },
      })
    } catch (error) {
      setSaveError(
        error instanceof Error
          ? error.message
          : 'Unable to save your profile. Please try again.',
      )
    } finally {
      setSaving(false)
    }
  }

  if (!session || session.role !== 'PATIENT') {
    return null
  }

  return (
    <main className="profile-page">
      <header className="account-header">
        <Link className="brand" to="/" aria-label="Q-ure home">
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
          <span>Q-ure</span>
        </Link>
        <Link className="profile-account-link" to="/account">
          Account
        </Link>
      </header>

      <section className="profile-card">
        <p className="eyebrow">PATIENT PROFILE</p>
        <h1>{profileExists ? 'Your information' : 'Let’s get to know you'}</h1>
        <p className="profile-intro">
          Add the details needed to manage your appointments. You can update
          them later.
        </p>

        {loading ? (
          <div className="profile-loading" role="status">
            Loading your profile…
          </div>
        ) : loadError ? (
          <div className="profile-load-error">
            <p className="form-notice form-notice--error" role="alert">
              {loadError}
            </p>
            <button
              className="button"
              type="button"
              onClick={() => {
                setLoading(true)
                setLoadError('')
                setLoadAttempt((attempt) => attempt + 1)
              }}
            >
              Try again
            </button>
          </div>
        ) : (
          <form className="profile-form" onSubmit={handleSubmit}>
            <div className="profile-name-fields">
              <label className="auth-field" htmlFor="profile-first-name">
                <span>First name</span>
                <input
                  id="profile-first-name"
                  name="firstName"
                  value={fields.firstName}
                  onChange={(event) => updateField('firstName', event.target.value)}
                  autoComplete="given-name"
                  maxLength={100}
                  required
                />
              </label>
              <label className="auth-field" htmlFor="profile-last-name">
                <span>Last name</span>
                <input
                  id="profile-last-name"
                  name="lastName"
                  value={fields.lastName}
                  onChange={(event) => updateField('lastName', event.target.value)}
                  autoComplete="family-name"
                  maxLength={100}
                  required
                />
              </label>
            </div>

            <div className="profile-name-fields">
              <label className="auth-field" htmlFor="profile-date-of-birth">
                <span>Date of birth <small>(optional)</small></span>
                <input
                  id="profile-date-of-birth"
                  name="dateOfBirth"
                  type="date"
                  value={fields.dateOfBirth}
                  onChange={(event) => updateField('dateOfBirth', event.target.value)}
                  max={getYesterday()}
                  autoComplete="bday"
                />
              </label>
              <label className="auth-field" htmlFor="profile-gender">
                <span>Gender <small>(optional)</small></span>
                <select
                  id="profile-gender"
                  name="gender"
                  value={fields.gender}
                  onChange={(event) => updateField('gender', event.target.value)}
                >
                  <option value="">Select gender</option>
                  <option value="FEMALE">Female</option>
                  <option value="MALE">Male</option>
                  <option value="NON_BINARY">Non-binary</option>
                  <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                </select>
              </label>
            </div>

            <label className="auth-field" htmlFor="profile-phone">
              <span>Phone number <small>(optional)</small></span>
              <input
                id="profile-phone"
                name="phoneNumber"
                type="tel"
                value={fields.phoneNumber}
                onChange={(event) => updateField('phoneNumber', event.target.value)}
                placeholder="+1 555 123 4567"
                autoComplete="tel"
                maxLength={21}
                pattern="^\+?[0-9][0-9() .-]{6,19}$"
                title="Enter a valid phone number."
              />
            </label>

            <label className="auth-field" htmlFor="profile-address">
              <span>Address <small>(optional)</small></span>
              <input
                id="profile-address"
                name="addressLine"
                value={fields.addressLine}
                onChange={(event) => updateField('addressLine', event.target.value)}
                autoComplete="street-address"
                maxLength={255}
              />
            </label>

            <div className="profile-location-fields">
              <label className="auth-field" htmlFor="profile-city">
                <span>City <small>(optional)</small></span>
                <input
                  id="profile-city"
                  name="city"
                  value={fields.city}
                  onChange={(event) => updateField('city', event.target.value)}
                  autoComplete="address-level2"
                  maxLength={100}
                />
              </label>
              <label className="auth-field" htmlFor="profile-state">
                <span>State / region <small>(optional)</small></span>
                <input
                  id="profile-state"
                  name="state"
                  value={fields.state}
                  onChange={(event) => updateField('state', event.target.value)}
                  autoComplete="address-level1"
                  maxLength={100}
                />
              </label>
              <label className="auth-field" htmlFor="profile-postal-code">
                <span>Postal code <small>(optional)</small></span>
                <input
                  id="profile-postal-code"
                  name="postalCode"
                  value={fields.postalCode}
                  onChange={(event) => updateField('postalCode', event.target.value)}
                  autoComplete="postal-code"
                  maxLength={15}
                />
              </label>
            </div>

            <p className="profile-privacy-note">
              Only share the information you’re comfortable providing. Your
              details are used to support your care.
            </p>
            {saveError && (
              <p className="form-notice form-notice--error" role="alert">
                {saveError}
              </p>
            )}
            <button className="auth-submit" type="submit" disabled={saving}>
              {saving
                ? 'Saving…'
                : profileExists
                  ? 'Save changes'
                  : 'Save and continue'}
            </button>
          </form>
        )}
      </section>
    </main>
  )
}
