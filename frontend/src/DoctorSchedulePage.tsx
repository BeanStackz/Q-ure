import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import {
  isDoctorProfile,
  isDoctorWeeklySchedule,
  isDoctorWeeklyScheduleList,
} from './lib/doctorApi'
import type {
  DoctorProfile,
  DoctorWeeklySchedule,
  DoctorWeeklyScheduleInput,
} from './lib/doctorApi'

const weekdays = [
  { value: 'MONDAY', label: 'Monday' },
  { value: 'TUESDAY', label: 'Tuesday' },
  { value: 'WEDNESDAY', label: 'Wednesday' },
  { value: 'THURSDAY', label: 'Thursday' },
  { value: 'FRIDAY', label: 'Friday' },
  { value: 'SATURDAY', label: 'Saturday' },
  { value: 'SUNDAY', label: 'Sunday' },
]

type ScheduleForm = {
  dayOfWeek: string
  startTime: string
  endTime: string
  slotDurationMinutes: string
  bufferMinutes: string
  breaks: Array<{ startTime: string; endTime: string }>
}

const emptyForm: ScheduleForm = {
  dayOfWeek: 'MONDAY',
  startTime: '09:00',
  endTime: '17:00',
  slotDurationMinutes: '30',
  bufferMinutes: '0',
  breaks: [],
}

function formatTime(value: string): string {
  const [hours, minutes] = value.split(':')
  return hours && minutes ? `${hours}:${minutes}` : value
}

function validateSchedule(form: ScheduleForm): string {
  if (!form.startTime || !form.endTime || form.startTime >= form.endTime) {
    return 'The session end time must be later than its start time.'
  }

  const sortedBreaks = [...form.breaks].sort((a, b) =>
    a.startTime.localeCompare(b.startTime),
  )

  for (const scheduleBreak of sortedBreaks) {
    if (
      !scheduleBreak.startTime ||
      !scheduleBreak.endTime ||
      scheduleBreak.startTime >= scheduleBreak.endTime
    ) {
      return 'Each break needs a valid start and end time.'
    }
    if (
      scheduleBreak.startTime < form.startTime ||
      scheduleBreak.endTime > form.endTime
    ) {
      return 'Breaks must fall inside the working session.'
    }
  }

  for (let index = 1; index < sortedBreaks.length; index += 1) {
    if (sortedBreaks[index].startTime < sortedBreaks[index - 1].endTime) {
      return 'Breaks cannot overlap.'
    }
  }

  return ''
}

function toScheduleInput(form: ScheduleForm): DoctorWeeklyScheduleInput {
  return {
    dayOfWeek: form.dayOfWeek,
    startTime: form.startTime,
    endTime: form.endTime,
    slotDurationMinutes: Number(form.slotDurationMinutes),
    bufferMinutes: Number(form.bufferMinutes),
    breaks: form.breaks,
  }
}

export default function DoctorSchedulePage() {
  const {
    authenticatedApiPost,
    authenticatedDelete,
    authenticatedGet,
    authenticatedPut,
    session,
  } = useAuth()
  const [profile, setProfile] = useState<DoctorProfile | null>(null)
  const [profileError, setProfileError] = useState('')
  const [schedules, setSchedules] = useState<DoctorWeeklySchedule[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [loadAttempt, setLoadAttempt] = useState(0)
  const [form, setForm] = useState<ScheduleForm>(emptyForm)
  const [formOpen, setFormOpen] = useState(false)
  const [editingId, setEditingId] = useState('')
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [pendingDeactivateId, setPendingDeactivateId] = useState('')
  const [deactivatingId, setDeactivatingId] = useState('')
  const approved = profile?.profileStatus === 'APPROVED'

  useEffect(() => {
    document.title = 'Manage availability | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    let active = true
    authenticatedGet<unknown>('/api/v1/doctors/me/profile')
      .then((response) => {
        if (!isDoctorProfile(response)) {
          throw new Error('Q-ure returned unexpected doctor profile details.')
        }
        if (active) setProfile(response)
      })
      .catch((error: unknown) => {
        if (active) {
          setProfileError(
            error instanceof Error
              ? error.message
              : 'Unable to load your doctor profile.',
          )
        }
      })

    return () => {
      active = false
    }
  }, [authenticatedGet])

  useEffect(() => {
    let active = true
    authenticatedGet<unknown>('/api/v1/doctors/me/schedules')
      .then((response) => {
        if (!isDoctorWeeklyScheduleList(response)) {
          throw new Error('Q-ure returned unexpected availability details.')
        }
        if (active) {
          setSchedules(response)
          setLoadError('')
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setLoadError(
            error instanceof Error
              ? error.message
              : 'Unable to load your weekly availability.',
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

  function openCreateForm() {
    setForm(emptyForm)
    setEditingId('')
    setActionError('')
    setNotice('')
    setFormOpen(true)
  }

  function openEditForm(schedule: DoctorWeeklySchedule) {
    setForm({
      dayOfWeek: schedule.dayOfWeek,
      startTime: schedule.startTime.slice(0, 5),
      endTime: schedule.endTime.slice(0, 5),
      slotDurationMinutes: String(schedule.slotDurationMinutes),
      bufferMinutes: String(schedule.bufferMinutes),
      breaks: schedule.breaks.map((scheduleBreak) => ({
        startTime: scheduleBreak.startTime.slice(0, 5),
        endTime: scheduleBreak.endTime.slice(0, 5),
      })),
    })
    setEditingId(schedule.id)
    setActionError('')
    setNotice('')
    setFormOpen(true)
  }

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const validationError = validateSchedule(form)
    if (validationError) {
      setActionError(validationError)
      return
    }

    setSaving(true)
    setActionError('')
    setNotice('')
    try {
      const path = editingId
        ? `/api/v1/doctors/me/schedules/${encodeURIComponent(editingId)}`
        : '/api/v1/doctors/me/schedules'
      const response = editingId
        ? await authenticatedPut<unknown>(path, toScheduleInput(form))
        : await authenticatedApiPost<unknown>(path, toScheduleInput(form))

      if (!isDoctorWeeklySchedule(response)) {
        throw new Error('Q-ure returned unexpected saved availability details.')
      }

      setNotice(
        editingId
          ? 'Weekly availability updated.'
          : 'Weekly availability added.',
      )
      setFormOpen(false)
      setEditingId('')
      setForm(emptyForm)
      setLoadAttempt((attempt) => attempt + 1)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to save weekly availability.',
      )
    } finally {
      setSaving(false)
    }
  }

  async function deactivateSchedule(scheduleId: string) {
    setDeactivatingId(scheduleId)
    setActionError('')
    setNotice('')
    try {
      await authenticatedDelete<unknown>(
        `/api/v1/doctors/me/schedules/${encodeURIComponent(scheduleId)}`,
      )
      setNotice('Weekly availability deactivated.')
      setPendingDeactivateId('')
      setLoadAttempt((attempt) => attempt + 1)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to deactivate this schedule.',
      )
    } finally {
      setDeactivatingId('')
    }
  }

  function updateBreak(
    index: number,
    field: 'startTime' | 'endTime',
    value: string,
  ) {
    setForm((current) => ({
      ...current,
      breaks: current.breaks.map((scheduleBreak, breakIndex) =>
        breakIndex === index
          ? { ...scheduleBreak, [field]: value }
          : scheduleBreak,
      ),
    }))
  }

  if (!session || session.role !== 'DOCTOR') return null

  return (
    <main className="doctor-schedule-page">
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
        <Link className="profile-account-link" to="/doctor/workspace">
          Doctor workspace
        </Link>
      </header>

      <div className="doctor-schedule-content">
        <section className="doctor-schedule-heading">
          <div>
            <p className="eyebrow">DOCTOR WORKSPACE</p>
            <h1>Weekly availability</h1>
            <p>Set your recurring hours, appointment length, and breaks.</p>
          </div>
          <button
            className="button"
            type="button"
            disabled={!approved}
            onClick={openCreateForm}
          >
            Add working session
          </button>
        </section>

        {profileError && (
          <p className="form-notice form-notice--error" role="alert">
            {profileError}
          </p>
        )}
        {profile && !approved && (
          <p className="doctor-workspace-review-note" role="status">
            Your doctor profile is {profile.profileStatus.toLowerCase()}.
            Availability can be managed after approval.
          </p>
        )}
        {notice && (
          <p className="form-notice form-notice--success" role="status">
            {notice}
          </p>
        )}
        {actionError && (
          <p className="form-notice form-notice--error" role="alert">
            {actionError}
          </p>
        )}

        {formOpen && (
          <section className="doctor-schedule-form-panel">
            <div className="doctor-schedule-form-heading">
              <h2>{editingId ? 'Edit working session' : 'New working session'}</h2>
              <button
                className="button button--outline"
                type="button"
                disabled={saving}
                onClick={() => {
                  setFormOpen(false)
                  setActionError('')
                }}
              >
                Close
              </button>
            </div>
            <form className="doctor-schedule-form" onSubmit={handleSave}>
              <label>
                <span>Day of week</span>
                <select
                  value={form.dayOfWeek}
                  onChange={(event) =>
                    setForm((current) => ({
                      ...current,
                      dayOfWeek: event.target.value,
                    }))
                  }
                >
                  {weekdays.map((day) => (
                    <option key={day.value} value={day.value}>
                      {day.label}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                <span>Start time</span>
                <input
                  type="time"
                  value={form.startTime}
                  required
                  onChange={(event) =>
                    setForm((current) => ({
                      ...current,
                      startTime: event.target.value,
                    }))
                  }
                />
              </label>
              <label>
                <span>End time</span>
                <input
                  type="time"
                  value={form.endTime}
                  required
                  onChange={(event) =>
                    setForm((current) => ({
                      ...current,
                      endTime: event.target.value,
                    }))
                  }
                />
              </label>
              <label>
                <span>Appointment length (minutes)</span>
                <input
                  type="number"
                  min="5"
                  max="240"
                  required
                  value={form.slotDurationMinutes}
                  onChange={(event) =>
                    setForm((current) => ({
                      ...current,
                      slotDurationMinutes: event.target.value,
                    }))
                  }
                />
              </label>
              <label>
                <span>Buffer between appointments (minutes)</span>
                <input
                  type="number"
                  min="0"
                  max="60"
                  required
                  value={form.bufferMinutes}
                  onChange={(event) =>
                    setForm((current) => ({
                      ...current,
                      bufferMinutes: event.target.value,
                    }))
                  }
                />
              </label>

              <fieldset className="doctor-schedule-breaks">
                <legend>Breaks</legend>
                {form.breaks.length ? (
                  form.breaks.map((scheduleBreak, index) => (
                    <div className="doctor-schedule-break-row" key={index}>
                      <label>
                        <span>Break starts</span>
                        <input
                          type="time"
                          value={scheduleBreak.startTime}
                          required
                          onChange={(event) =>
                            updateBreak(index, 'startTime', event.target.value)
                          }
                        />
                      </label>
                      <label>
                        <span>Break ends</span>
                        <input
                          type="time"
                          value={scheduleBreak.endTime}
                          required
                          onChange={(event) =>
                            updateBreak(index, 'endTime', event.target.value)
                          }
                        />
                      </label>
                      <button
                        className="button button--outline"
                        type="button"
                        onClick={() =>
                          setForm((current) => ({
                            ...current,
                            breaks: current.breaks.filter(
                              (_, breakIndex) => breakIndex !== index,
                            ),
                          }))
                        }
                      >
                        Remove break
                      </button>
                    </div>
                  ))
                ) : (
                  <p>No breaks added to this session.</p>
                )}
                <button
                  className="button button--outline"
                  type="button"
                  onClick={() =>
                    setForm((current) => ({
                      ...current,
                      breaks: [
                        ...current.breaks,
                        { startTime: '', endTime: '' },
                      ],
                    }))
                  }
                >
                  Add break
                </button>
              </fieldset>

              <div className="doctor-schedule-form-actions">
                <button
                  className="button button--outline"
                  type="button"
                  disabled={saving}
                  onClick={() => {
                    setFormOpen(false)
                    setActionError('')
                  }}
                >
                  Cancel
                </button>
                <button className="button" type="submit" disabled={saving}>
                  {saving
                    ? 'Saving…'
                    : editingId
                      ? 'Save changes'
                      : 'Add availability'}
                </button>
              </div>
            </form>
          </section>
        )}

        <section className="doctor-schedule-list-panel">
          <div className="doctor-schedule-list-heading">
            <div>
              <h2>Your working sessions</h2>
              <p>Active sessions determine the times patients can book.</p>
            </div>
            <button
              className="button button--outline"
              type="button"
              onClick={() => setLoadAttempt((attempt) => attempt + 1)}
            >
              Refresh
            </button>
          </div>

          {loading ? (
            <p className="doctor-workspace-state" role="status">
              Loading weekly availability…
            </p>
          ) : loadError ? (
            <div className="doctor-workspace-error">
              <p className="form-notice form-notice--error" role="alert">
                {loadError}
              </p>
              <button
                className="button button--outline"
                type="button"
                onClick={() => setLoadAttempt((attempt) => attempt + 1)}
              >
                Try again
              </button>
            </div>
          ) : schedules.length ? (
            <div className="doctor-schedule-list">
              {schedules.map((schedule) => (
                <article className="doctor-schedule-row" key={schedule.id}>
                  <div className="doctor-schedule-day">
                    <strong>
                      {weekdays.find((day) => day.value === schedule.dayOfWeek)
                        ?.label ?? schedule.dayOfWeek}
                    </strong>
                    <span>
                      {formatTime(schedule.startTime)} –{' '}
                      {formatTime(schedule.endTime)}
                    </span>
                  </div>
                  <div className="doctor-schedule-details">
                    <span>
                      {schedule.slotDurationMinutes}-minute appointments
                      {schedule.bufferMinutes
                        ? ` · ${schedule.bufferMinutes}-minute buffer`
                        : ''}
                    </span>
                    <span>
                      {schedule.breaks.length
                        ? schedule.breaks
                            .map(
                              (scheduleBreak) =>
                                `${formatTime(scheduleBreak.startTime)}–${formatTime(scheduleBreak.endTime)}`,
                            )
                            .join(', ')
                        : 'No breaks'}
                    </span>
                  </div>
                  <span
                    className={`appointment-status appointment-status--${schedule.active ? 'open' : 'cancelled'}`}
                  >
                    {schedule.active ? 'Active' : 'Inactive'}
                  </span>
                  {schedule.active && approved && (
                    <div className="doctor-schedule-row-actions">
                      {pendingDeactivateId === schedule.id ? (
                        <>
                          <span>Deactivate this session?</span>
                          <button
                            className="button button--outline"
                            type="button"
                            onClick={() => setPendingDeactivateId('')}
                          >
                            Keep active
                          </button>
                          <button
                            className="button"
                            type="button"
                            disabled={deactivatingId === schedule.id}
                            onClick={() => void deactivateSchedule(schedule.id)}
                          >
                            {deactivatingId === schedule.id
                              ? 'Deactivating…'
                              : 'Confirm'}
                          </button>
                        </>
                      ) : (
                        <>
                          <button
                            className="button button--outline"
                            type="button"
                            onClick={() => openEditForm(schedule)}
                          >
                            Edit
                          </button>
                          <button
                            className="button button--outline"
                            type="button"
                            onClick={() =>
                              setPendingDeactivateId(schedule.id)
                            }
                          >
                            Deactivate
                          </button>
                        </>
                      )}
                    </div>
                  )}
                </article>
              ))}
            </div>
          ) : (
            <p className="doctor-workspace-state">
              No weekly working sessions yet. Add one to make appointment
              times available to patients.
            </p>
          )}
        </section>
      </div>
    </main>
  )
}
