import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import { AuthApiError } from './lib/authApi'
import {
  doctorAppointmentConsultationPath,
  isDoctorAppointment,
  isDoctorClinicalNote,
  isDoctorClinicalRecords,
  isDoctorConsultationVitals,
  isDoctorDiagnosis,
  isDoctorPrescription,
} from './lib/doctorApi'
import type {
  DoctorAppointment,
  DoctorClinicalNote,
  DoctorClinicalRecords,
  DoctorConsultationVitals,
  DoctorDiagnosis,
  DoctorPrescription,
} from './lib/doctorApi'

type ClinicalNoteDraft = Pick<
  DoctorClinicalNote,
  | 'chiefComplaint'
  | 'historyOfPresentIllness'
  | 'examinationNotes'
  | 'assessment'
  | 'treatmentPlan'
  | 'followUpInstructions'
>

type VitalsDraft = Record<
  | 'systolicBp'
  | 'diastolicBp'
  | 'heartRate'
  | 'temperatureCelsius'
  | 'respiratoryRate'
  | 'oxygenSaturation'
  | 'heightCm'
  | 'weightKg',
  string
>

type DiagnosisDraft = {
  diagnosisName: string
  diagnosisType: 'PRIMARY' | 'SECONDARY'
  clinicalNotes: string
}

type PrescriptionItemDraft = {
  medicineName: string
  strength: string
  dosage: string
  route: string
  frequency: string
  durationDays: string
  quantity: string
  instructions: string
}

const emptyClinicalNote: ClinicalNoteDraft = {
  chiefComplaint: '',
  historyOfPresentIllness: '',
  examinationNotes: '',
  assessment: '',
  treatmentPlan: '',
  followUpInstructions: '',
}

const emptyVitals: VitalsDraft = {
  systolicBp: '',
  diastolicBp: '',
  heartRate: '',
  temperatureCelsius: '',
  respiratoryRate: '',
  oxygenSaturation: '',
  heightCm: '',
  weightKg: '',
}

const emptyDiagnosis: DiagnosisDraft = {
  diagnosisName: '',
  diagnosisType: 'PRIMARY',
  clinicalNotes: '',
}

const emptyPrescriptionItem: PrescriptionItemDraft = {
  medicineName: '',
  strength: '',
  dosage: '',
  route: '',
  frequency: '',
  durationDays: '',
  quantity: '',
  instructions: '',
}

const noteFields: Array<{
  key: keyof ClinicalNoteDraft
  label: string
  rows: number
}> = [
  { key: 'chiefComplaint', label: 'Chief complaint', rows: 2 },
  { key: 'historyOfPresentIllness', label: 'History of present illness', rows: 4 },
  { key: 'examinationNotes', label: 'Examination notes', rows: 4 },
  { key: 'assessment', label: 'Assessment', rows: 3 },
  { key: 'treatmentPlan', label: 'Treatment plan', rows: 3 },
  { key: 'followUpInstructions', label: 'Follow-up instructions', rows: 3 },
]

const vitalFields: Array<{
  key: keyof VitalsDraft
  label: string
  min: number
  max: number
  step: number
}> = [
  { key: 'systolicBp', label: 'Systolic BP (mmHg)', min: 40, max: 300, step: 1 },
  { key: 'diastolicBp', label: 'Diastolic BP (mmHg)', min: 20, max: 200, step: 1 },
  { key: 'heartRate', label: 'Heart rate (bpm)', min: 20, max: 300, step: 1 },
  { key: 'temperatureCelsius', label: 'Temperature (°C)', min: 25, max: 45, step: 0.1 },
  { key: 'respiratoryRate', label: 'Respiratory rate (/min)', min: 1, max: 100, step: 1 },
  { key: 'oxygenSaturation', label: 'Oxygen saturation (%)', min: 0, max: 100, step: 0.1 },
  { key: 'heightCm', label: 'Height (cm)', min: 20, max: 250, step: 0.1 },
  { key: 'weightKg', label: 'Weight (kg)', min: 0.2, max: 500, step: 0.1 },
]

function toNoteDraft(note: DoctorClinicalNote | null): ClinicalNoteDraft {
  if (!note) return { ...emptyClinicalNote }
  return {
    chiefComplaint: note.chiefComplaint ?? '',
    historyOfPresentIllness: note.historyOfPresentIllness ?? '',
    examinationNotes: note.examinationNotes ?? '',
    assessment: note.assessment ?? '',
    treatmentPlan: note.treatmentPlan ?? '',
    followUpInstructions: note.followUpInstructions ?? '',
  }
}

function toVitalsDraft(vitals: DoctorConsultationVitals | null): VitalsDraft {
  if (!vitals) return { ...emptyVitals }
  return {
    systolicBp: vitals.systolicBp?.toString() ?? '',
    diastolicBp: vitals.diastolicBp?.toString() ?? '',
    heartRate: vitals.heartRate?.toString() ?? '',
    temperatureCelsius: vitals.temperatureCelsius?.toString() ?? '',
    respiratoryRate: vitals.respiratoryRate?.toString() ?? '',
    oxygenSaturation: vitals.oxygenSaturation?.toString() ?? '',
    heightCm: vitals.heightCm?.toString() ?? '',
    weightKg: vitals.weightKg?.toString() ?? '',
  }
}

function optionalNumber(value: string): number | null {
  if (!value.trim()) return null
  const parsed = Number(value)
  if (!Number.isFinite(parsed)) {
    throw new Error('Enter a valid number for each measurement.')
  }
  return parsed
}

function formatAppointmentTime(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Time unavailable'
    : new Intl.DateTimeFormat(undefined, {
        dateStyle: 'medium',
        timeStyle: 'short',
      }).format(date)
}

function isOptionalResourceNotFound(error: unknown): boolean {
  return error instanceof AuthApiError && error.status === 404
}

function consultationPath(consultationId: string, resource: string): string {
  return `/api/v1/doctors/me/consultations/${encodeURIComponent(consultationId)}/${resource}`
}

function formatDiagnosisType(diagnosis: DoctorDiagnosis): string {
  return diagnosis.diagnosisType === 'PRIMARY'
    ? 'Primary diagnosis'
    : 'Secondary diagnosis'
}

function measurement(value: number | null, unit: string): string {
  return value === null ? 'Not recorded' : `${value} ${unit}`
}

export default function DoctorConsultationPage() {
  const { appointmentId } = useParams()
  const {
    authenticatedApiPost,
    authenticatedDelete,
    authenticatedGet,
    authenticatedPut,
    authenticatedRawGet,
    session,
  } = useAuth()
  const [appointment, setAppointment] = useState<DoctorAppointment | null>(null)
  const [consultationId, setConsultationId] = useState('')
  const [clinicalRecords, setClinicalRecords] =
    useState<DoctorClinicalRecords | null>(null)
  const [vitals, setVitals] = useState<DoctorConsultationVitals | null>(null)
  const [prescription, setPrescription] =
    useState<DoctorPrescription | null>(null)
  const [noteDraft, setNoteDraft] =
    useState<ClinicalNoteDraft>(emptyClinicalNote)
  const [vitalsDraft, setVitalsDraft] = useState<VitalsDraft>(emptyVitals)
  const [diagnosisDraft, setDiagnosisDraft] =
    useState<DiagnosisDraft>(emptyDiagnosis)
  const [itemDraft, setItemDraft] =
    useState<PrescriptionItemDraft>(emptyPrescriptionItem)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [activeAction, setActiveAction] = useState('')
  const [confirmFinalize, setConfirmFinalize] = useState(false)
  const [confirmRemoveItem, setConfirmRemoveItem] = useState('')
  const readOnly = appointment?.status === 'COMPLETED'
  const hasPrimaryDiagnosis = Boolean(
    clinicalRecords?.diagnoses.some(
      (diagnosis) => diagnosis.diagnosisType === 'PRIMARY',
    ),
  )

  useEffect(() => {
    document.title = 'Consultation | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    if (!appointmentId || session?.role !== 'DOCTOR') return
    const requestedAppointmentId = appointmentId
    let active = true

    async function loadConsultation() {
      setLoading(true)
      setLoadError('')
      try {
        const appointmentResponse = await authenticatedRawGet<unknown>(
          `/api/v1/doctors/me/appointments/${encodeURIComponent(requestedAppointmentId)}`,
        )
        if (!isDoctorAppointment(appointmentResponse)) {
          throw new Error('Q-ure returned unexpected appointment details.')
        }
        if (
          appointmentResponse.status !== 'IN_PROGRESS' &&
          appointmentResponse.status !== 'COMPLETED'
        ) {
          throw new Error(
            'A consultation is available only after the visit has started.',
          )
        }

        const consultationResponse = await authenticatedGet<unknown>(
          doctorAppointmentConsultationPath(requestedAppointmentId),
        )
        if (
          typeof consultationResponse !== 'string' ||
          consultationResponse.length === 0
        ) {
          throw new Error('Q-ure returned an invalid consultation identifier.')
        }

        const recordsPath = consultationPath(
          consultationResponse,
          'clinical-records',
        )
        const [recordsResponse, vitalsResponse, prescriptionResponse] =
          await Promise.all([
            authenticatedGet<unknown>(recordsPath),
            authenticatedGet<unknown>(
              consultationPath(consultationResponse, 'vitals'),
            ).catch((error: unknown) => {
              if (isOptionalResourceNotFound(error)) return null
              throw error
            }),
            authenticatedGet<unknown>(
              consultationPath(consultationResponse, 'prescription'),
            ).catch((error: unknown) => {
              if (isOptionalResourceNotFound(error)) return null
              throw error
            }),
          ])

        if (!isDoctorClinicalRecords(recordsResponse)) {
          throw new Error('Q-ure returned unexpected clinical record details.')
        }
        if (vitalsResponse !== null && !isDoctorConsultationVitals(vitalsResponse)) {
          throw new Error('Q-ure returned unexpected consultation vitals.')
        }
        if (
          prescriptionResponse !== null &&
          !isDoctorPrescription(prescriptionResponse)
        ) {
          throw new Error('Q-ure returned unexpected prescription details.')
        }

        if (!active) return
        setAppointment(appointmentResponse)
        setConsultationId(consultationResponse)
        setClinicalRecords(recordsResponse)
        setVitals(vitalsResponse)
        setPrescription(prescriptionResponse)
        setNoteDraft(toNoteDraft(recordsResponse.clinicalNote))
        setVitalsDraft(toVitalsDraft(vitalsResponse))
      } catch (error) {
        if (!active) return
        setLoadError(
          error instanceof Error
            ? error.message
            : 'Unable to load this consultation.',
        )
      } finally {
        if (active) setLoading(false)
      }
    }

    void loadConsultation()
    return () => {
      active = false
    }
  }, [appointmentId, authenticatedGet, authenticatedRawGet, session?.role])

  async function saveClinicalNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setActiveAction('clinical-note')
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedPut<unknown>(
        consultationPath(consultationId, 'clinical-note'),
        noteDraft,
      )
      if (!isDoctorClinicalNote(response)) {
        throw new Error('Q-ure returned an unexpected saved clinical note.')
      }
      setClinicalRecords((current) =>
        current
          ? {
              ...current,
              clinicalNote: response,
            }
          : current,
      )
      setNotice('Clinical note saved.')
    } catch (error) {
      setActionError(
        error instanceof Error ? error.message : 'Unable to save the clinical note.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function saveVitals(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setActiveAction('vitals')
    setActionError('')
    setNotice('')
    try {
      const request = {
        systolicBp: optionalNumber(vitalsDraft.systolicBp),
        diastolicBp: optionalNumber(vitalsDraft.diastolicBp),
        heartRate: optionalNumber(vitalsDraft.heartRate),
        temperatureCelsius: optionalNumber(vitalsDraft.temperatureCelsius),
        respiratoryRate: optionalNumber(vitalsDraft.respiratoryRate),
        oxygenSaturation: optionalNumber(vitalsDraft.oxygenSaturation),
        heightCm: optionalNumber(vitalsDraft.heightCm),
        weightKg: optionalNumber(vitalsDraft.weightKg),
      }
      const response = await authenticatedPut<unknown>(
        consultationPath(consultationId, 'vitals'),
        request,
      )
      if (!isDoctorConsultationVitals(response)) {
        throw new Error('Q-ure returned unexpected saved vitals.')
      }
      setVitals(response)
      setVitalsDraft(toVitalsDraft(response))
      setNotice('Vitals saved.')
    } catch (error) {
      setActionError(
        error instanceof Error ? error.message : 'Unable to save consultation vitals.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function addDiagnosis(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setActiveAction('diagnosis')
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedApiPost<unknown>(
        consultationPath(consultationId, 'diagnoses'),
        {
          diagnosisName: diagnosisDraft.diagnosisName,
          diagnosisCode: null,
          codeSystem: null,
          diagnosisType: diagnosisDraft.diagnosisType,
          clinicalNotes: diagnosisDraft.clinicalNotes || null,
        },
      )
      if (!isDoctorDiagnosis(response)) {
        throw new Error('Q-ure returned unexpected diagnosis details.')
      }
      setClinicalRecords((current) =>
        current
          ? { ...current, diagnoses: [...current.diagnoses, response] }
          : current,
      )
      setDiagnosisDraft({
        ...emptyDiagnosis,
        diagnosisType: hasPrimaryDiagnosis ? 'SECONDARY' : 'PRIMARY',
      })
      setNotice('Diagnosis added.')
    } catch (error) {
      setActionError(
        error instanceof Error ? error.message : 'Unable to add this diagnosis.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function createPrescriptionDraft() {
    setActiveAction('prescription-create')
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedApiPost<unknown>(
        consultationPath(consultationId, 'prescription'),
        {},
      )
      if (!isDoctorPrescription(response)) {
        throw new Error('Q-ure returned unexpected prescription details.')
      }
      setPrescription(response)
      setNotice('Prescription draft created.')
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to create a prescription draft.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function addPrescriptionItem(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setActiveAction('prescription-item')
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedApiPost<unknown>(
        consultationPath(consultationId, 'prescription/items'),
        {
          ...itemDraft,
          durationDays: Number(itemDraft.durationDays),
          quantity: Number(itemDraft.quantity),
          instructions: itemDraft.instructions || null,
        },
      )
      if (!isDoctorPrescription(response)) {
        throw new Error('Q-ure returned unexpected prescription details.')
      }
      setPrescription(response)
      setItemDraft({ ...emptyPrescriptionItem })
      setNotice('Medicine added to the prescription.')
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to add this medicine to the prescription.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function removePrescriptionItem(itemId: string) {
    setActiveAction(`remove-${itemId}`)
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedDelete<unknown>(
        `${consultationPath(consultationId, 'prescription/items')}/${encodeURIComponent(itemId)}`,
      )
      if (!isDoctorPrescription(response)) {
        throw new Error('Q-ure returned unexpected prescription details.')
      }
      setPrescription(response)
      setConfirmRemoveItem('')
      setNotice('Medicine removed from the draft prescription.')
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to remove this medicine.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function finalizePrescription() {
    setActiveAction('prescription-finalize')
    setActionError('')
    setNotice('')
    try {
      const response = await authenticatedApiPost<unknown>(
        consultationPath(consultationId, 'prescription/finalize'),
        {},
      )
      if (!isDoctorPrescription(response)) {
        throw new Error('Q-ure returned unexpected finalized prescription details.')
      }
      setPrescription(response)
      setConfirmFinalize(false)
      setNotice('Prescription finalized and locked for editing.')
    } catch (error) {
      setActionError(
        error instanceof Error ? error.message : 'Unable to finalize this prescription.',
      )
    } finally {
      setActiveAction('')
    }
  }

  if (!session || session.role !== 'DOCTOR') return null

  return (
    <main className="doctor-consultation-page">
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
        <Link className="account-signout" to="/doctor/workspace">
          Back to workspace
        </Link>
      </header>

      <div className="doctor-consultation-content">
        <Link className="doctor-consultation-back" to="/doctor/workspace">
          ← Today’s workspace
        </Link>
        {loading ? (
          <p className="doctor-workspace-state" role="status">
            Loading consultation…
          </p>
        ) : loadError ? (
          <section className="doctor-consultation-card">
            <p className="form-notice form-notice--error" role="alert">
              {loadError}
            </p>
          </section>
        ) : appointment ? (
          <>
            <section className="doctor-consultation-heading">
              <div>
                <p className="eyebrow">PATIENT CONSULTATION</p>
                <h1>{appointment.patientName}</h1>
                <p>
                  {formatAppointmentTime(appointment.startAt)}
                  {appointment.patientPhoneNumber
                    ? ` · ${appointment.patientPhoneNumber}`
                    : ''}
                </p>
              </div>
              <span
                className={`appointment-status appointment-status--${appointment.status.toLowerCase()}`}
              >
                {appointment.status === 'IN_PROGRESS'
                  ? 'In progress'
                  : 'Completed'}
              </span>
            </section>

            {readOnly && (
              <p className="doctor-consultation-readonly" role="status">
                This visit is complete. Clinical records are read-only; use the
                approved amendment process for any corrections.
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

            <section className="doctor-consultation-card">
              <div className="doctor-consultation-card-heading">
                <div>
                  <h2>Clinical notes</h2>
                  <p>Document the visit and plan of care.</p>
                </div>
                {clinicalRecords?.clinicalNote && (
                  <span className="doctor-consultation-saved">Saved</span>
                )}
              </div>
              <form className="doctor-clinical-form" onSubmit={saveClinicalNote}>
                <div className="doctor-clinical-grid">
                  {noteFields.map((field) => (
                    <label className="doctor-clinical-field" key={field.key}>
                      <span>{field.label}</span>
                      <textarea
                        rows={field.rows}
                        value={noteDraft[field.key] ?? ''}
                        disabled={readOnly || Boolean(activeAction)}
                        onChange={(event) =>
                          setNoteDraft((current) => ({
                            ...current,
                            [field.key]: event.target.value,
                          }))
                        }
                      />
                    </label>
                  ))}
                </div>
                {!readOnly && (
                  <button
                    className="button"
                    type="submit"
                    disabled={Boolean(activeAction)}
                  >
                    {activeAction === 'clinical-note'
                      ? 'Saving…'
                      : 'Save clinical notes'}
                  </button>
                )}
              </form>
            </section>

            <section className="doctor-consultation-card">
              <div className="doctor-consultation-card-heading">
                <div>
                  <h2>Vitals</h2>
                  <p>Record measurements taken during this consultation.</p>
                </div>
                {vitals && (
                  <span className="doctor-consultation-saved">Recorded</span>
                )}
              </div>
              {readOnly && vitals && (
                <div className="doctor-vitals-summary">
                  <span>
                    Blood pressure:{' '}
                    {vitals.systolicBp ?? '—'}/{vitals.diastolicBp ?? '—'} mmHg
                  </span>
                  <span>{measurement(vitals.heartRate, 'bpm')}</span>
                  <span>{measurement(vitals.temperatureCelsius, '°C')}</span>
                  <span>{measurement(vitals.respiratoryRate, '/min')}</span>
                  <span>{measurement(vitals.oxygenSaturation, '%')}</span>
                  <span>{measurement(vitals.heightCm, 'cm')}</span>
                  <span>{measurement(vitals.weightKg, 'kg')}</span>
                  <span>{measurement(vitals.bmi, 'BMI')}</span>
                </div>
              )}
              {!readOnly && (
                <form className="doctor-clinical-form" onSubmit={saveVitals}>
                  <div className="doctor-clinical-grid doctor-vitals-grid">
                    {vitalFields.map((field) => (
                      <label className="doctor-clinical-field" key={field.key}>
                        <span>{field.label}</span>
                        <input
                          type="number"
                          min={field.min}
                          max={field.max}
                          step={field.step}
                          value={vitalsDraft[field.key]}
                          disabled={Boolean(activeAction)}
                          onChange={(event) =>
                            setVitalsDraft((current) => ({
                              ...current,
                              [field.key]: event.target.value,
                            }))
                          }
                        />
                      </label>
                    ))}
                  </div>
                  <button
                    className="button"
                    type="submit"
                    disabled={Boolean(activeAction)}
                  >
                    {activeAction === 'vitals' ? 'Saving…' : 'Save vitals'}
                  </button>
                </form>
              )}
              {readOnly && !vitals && (
                <p className="doctor-workspace-state">
                  No vitals were recorded for this visit.
                </p>
              )}
            </section>

            <section className="doctor-consultation-card">
              <div className="doctor-consultation-card-heading">
                <div>
                  <h2>Diagnoses</h2>
                  <p>Record the primary and any secondary diagnoses.</p>
                </div>
                <span className="doctor-consultation-saved">
                  {clinicalRecords?.diagnoses.length ?? 0} recorded
                </span>
              </div>
              {clinicalRecords?.diagnoses.length ? (
                <ul className="doctor-diagnosis-list">
                  {clinicalRecords.diagnoses.map((diagnosis) => (
                    <li key={diagnosis.id}>
                      <div>
                        <strong>{diagnosis.diagnosisName}</strong>
                        <span>{formatDiagnosisType(diagnosis)}</span>
                        {diagnosis.clinicalNotes && (
                          <p>{diagnosis.clinicalNotes}</p>
                        )}
                      </div>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="doctor-workspace-state">
                  No diagnoses have been added to this consultation.
                </p>
              )}
              {!readOnly && (
                <form className="doctor-clinical-form" onSubmit={addDiagnosis}>
                  <div className="doctor-clinical-grid doctor-diagnosis-grid">
                    <label className="doctor-clinical-field">
                      <span>Diagnosis name</span>
                      <input
                        required
                        maxLength={255}
                        value={diagnosisDraft.diagnosisName}
                        disabled={Boolean(activeAction)}
                        onChange={(event) =>
                          setDiagnosisDraft((current) => ({
                            ...current,
                            diagnosisName: event.target.value,
                          }))
                        }
                      />
                    </label>
                    <label className="doctor-clinical-field">
                      <span>Type</span>
                      <select
                        value={diagnosisDraft.diagnosisType}
                        disabled={Boolean(activeAction)}
                        onChange={(event) =>
                          setDiagnosisDraft((current) => ({
                            ...current,
                            diagnosisType:
                              event.target.value === 'PRIMARY'
                                ? 'PRIMARY'
                                : 'SECONDARY',
                          }))
                        }
                      >
                        {!hasPrimaryDiagnosis && (
                          <option value="PRIMARY">Primary</option>
                        )}
                        <option value="SECONDARY">Secondary</option>
                      </select>
                    </label>
                    <label className="doctor-clinical-field doctor-clinical-field--wide">
                      <span>Clinical notes (optional)</span>
                      <textarea
                        rows={2}
                        value={diagnosisDraft.clinicalNotes}
                        disabled={Boolean(activeAction)}
                        onChange={(event) =>
                          setDiagnosisDraft((current) => ({
                            ...current,
                            clinicalNotes: event.target.value,
                          }))
                        }
                      />
                    </label>
                  </div>
                  <button
                    className="button"
                    type="submit"
                    disabled={Boolean(activeAction)}
                  >
                    {activeAction === 'diagnosis'
                      ? 'Adding…'
                      : 'Add diagnosis'}
                  </button>
                </form>
              )}
            </section>

            <section className="doctor-consultation-card">
              <div className="doctor-consultation-card-heading">
                <div>
                  <h2>Prescription</h2>
                  <p>Add medicines to a draft, then finalize when ready.</p>
                </div>
                {prescription && (
                  <span
                    className={`appointment-status appointment-status--${prescription.status.toLowerCase()}`}
                  >
                    {prescription.status === 'DRAFT' ? 'Draft' : 'Finalized'}
                  </span>
                )}
              </div>
              {!prescription ? (
                readOnly ? (
                  <p className="doctor-workspace-state">
                    No prescription was created for this visit.
                  </p>
                ) : (
                  <button
                    className="button"
                    type="button"
                    disabled={Boolean(activeAction)}
                    onClick={() => void createPrescriptionDraft()}
                  >
                    {activeAction === 'prescription-create'
                      ? 'Creating…'
                      : 'Create prescription draft'}
                  </button>
                )
              ) : (
                <>
                  {prescription.items.length ? (
                    <ul className="doctor-prescription-list">
                      {prescription.items.map((item) => (
                        <li key={item.id}>
                          <div>
                            <strong>
                              {item.medicineName} · {item.strength}
                            </strong>
                            <span>
                              {item.dosage} · {item.route} · {item.frequency}
                            </span>
                            <span>
                              {item.durationDays} days · quantity {item.quantity}
                            </span>
                            {item.instructions && <p>{item.instructions}</p>}
                          </div>
                          {!readOnly && prescription.status === 'DRAFT' && (
                            confirmRemoveItem === item.id ? (
                              <div className="doctor-prescription-confirm">
                                <span>Remove this medicine?</span>
                                <button
                                  className="button button--outline"
                                  type="button"
                                  onClick={() => setConfirmRemoveItem('')}
                                >
                                  Keep
                                </button>
                                <button
                                  className="button button--danger"
                                  type="button"
                                  disabled={activeAction === `remove-${item.id}`}
                                  onClick={() =>
                                    void removePrescriptionItem(item.id)
                                  }
                                >
                                  {activeAction === `remove-${item.id}`
                                    ? 'Removing…'
                                    : 'Remove'}
                                </button>
                              </div>
                            ) : (
                              <button
                                className="button button--outline"
                                type="button"
                                disabled={Boolean(activeAction)}
                                onClick={() => setConfirmRemoveItem(item.id)}
                              >
                                Remove
                              </button>
                            )
                          )}
                        </li>
                      ))}
                    </ul>
                  ) : (
                    <p className="doctor-workspace-state">
                      This draft does not contain any medicines yet.
                    </p>
                  )}
                  {!readOnly && prescription.status === 'DRAFT' && (
                    <>
                      <form
                        className="doctor-clinical-form"
                        onSubmit={addPrescriptionItem}
                      >
                        <div className="doctor-clinical-grid doctor-prescription-grid">
                          <label className="doctor-clinical-field">
                            <span>Medicine</span>
                            <input
                              required
                              maxLength={255}
                              value={itemDraft.medicineName}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  medicineName: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Strength</span>
                            <input
                              required
                              maxLength={100}
                              value={itemDraft.strength}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  strength: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Dosage</span>
                            <input
                              required
                              maxLength={100}
                              value={itemDraft.dosage}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  dosage: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Route</span>
                            <input
                              required
                              maxLength={50}
                              placeholder="e.g. oral"
                              value={itemDraft.route}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  route: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Frequency</span>
                            <input
                              required
                              maxLength={100}
                              placeholder="e.g. twice daily"
                              value={itemDraft.frequency}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  frequency: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Duration (days)</span>
                            <input
                              required
                              type="number"
                              min={1}
                              max={3650}
                              step={1}
                              value={itemDraft.durationDays}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  durationDays: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field">
                            <span>Quantity</span>
                            <input
                              required
                              type="number"
                              min={1}
                              max={10000}
                              step={1}
                              value={itemDraft.quantity}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  quantity: event.target.value,
                                }))
                              }
                            />
                          </label>
                          <label className="doctor-clinical-field doctor-clinical-field--wide">
                            <span>Instructions (optional)</span>
                            <textarea
                              rows={2}
                              value={itemDraft.instructions}
                              disabled={Boolean(activeAction)}
                              onChange={(event) =>
                                setItemDraft((current) => ({
                                  ...current,
                                  instructions: event.target.value,
                                }))
                              }
                            />
                          </label>
                        </div>
                        <button
                          className="button"
                          type="submit"
                          disabled={Boolean(activeAction)}
                        >
                          {activeAction === 'prescription-item'
                            ? 'Adding…'
                            : 'Add medicine'}
                        </button>
                      </form>

                      {confirmFinalize ? (
                        <div className="doctor-prescription-finalize">
                          <p>
                            Finalizing locks this prescription against further
                            edits. Review the medicines before continuing.
                          </p>
                          <button
                            className="button button--outline"
                            type="button"
                            disabled={Boolean(activeAction)}
                            onClick={() => setConfirmFinalize(false)}
                          >
                            Keep draft
                          </button>
                          <button
                            className="button"
                            type="button"
                            disabled={
                              Boolean(activeAction) ||
                              prescription.items.length === 0
                            }
                            onClick={() => void finalizePrescription()}
                          >
                            {activeAction === 'prescription-finalize'
                              ? 'Finalizing…'
                              : 'Confirm and finalize'}
                          </button>
                        </div>
                      ) : (
                        <button
                          className="button button--outline"
                          type="button"
                          disabled={
                            Boolean(activeAction) ||
                            prescription.items.length === 0
                          }
                          onClick={() => setConfirmFinalize(true)}
                        >
                          Finalize prescription
                        </button>
                      )}
                    </>
                  )}
                  {prescription.status === 'FINALIZED' && (
                    <p className="doctor-consultation-readonly" role="status">
                      Finalized prescriptions cannot be edited.
                    </p>
                  )}
                </>
              )}
            </section>
          </>
        ) : null}
      </div>
    </main>
  )
}
