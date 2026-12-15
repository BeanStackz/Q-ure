export type DoctorDirectoryEntry = {
  id: string
  displayName: string
  specialization: string
  qualifications: string
  experienceYears: number | null
  bio: string | null
  department: string | null
  consultationFee: number
  clinicAddress: string | null
}

export type DoctorDirectoryPage = {
  doctors: DoctorDirectoryEntry[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type DoctorSearchFilters = {
  search: string
  specialization: string
  department: string
}

export function buildDoctorDirectoryPath(
  filters: DoctorSearchFilters,
  page: number,
): string {
  const params = new URLSearchParams({ page: String(page), size: '9' })
  if (filters.search.trim()) params.set('search', filters.search.trim())
  if (filters.specialization.trim()) {
    params.set('specialization', filters.specialization.trim())
  }
  if (filters.department.trim()) {
    params.set('department', filters.department.trim())
  }
  return `/api/v1/doctors?${params.toString()}`
}

export type DoctorProfile = {
  id: string
  userId: string
  displayName: string
  specialization: string
  qualifications: string | null
  experienceYears: number | null
  bio: string | null
  department: string | null
  consultationFee: number
  clinicAddress: string | null
  profileStatus: 'PENDING' | 'APPROVED' | 'REJECTED'
  createdAt: string
  updatedAt: string
}

export type DoctorAppointment = {
  id: string
  patientProfileId: string
  patientName: string
  patientPhoneNumber: string | null
  startAt: string
  endAt: string
  status:
    | 'SCHEDULED'
    | 'CHECKED_IN'
    | 'IN_PROGRESS'
    | 'COMPLETED'
    | 'CANCELLED'
    | 'NO_SHOW'
  consultationFee: number
  reasonForVisit: string | null
  patientNotes: string | null
  cancellationReason: string | null
  cancelledAt: string | null
  createdAt: string
  updatedAt: string
}

export type DoctorDailyAppointments = {
  date: string
  totalAppointments: number
  scheduledAppointments: number
  checkedInAppointments: number
  inProgressAppointments: number
  completedAppointments: number
  cancelledAppointments: number
  noShowAppointments: number
  appointments: DoctorAppointment[]
}

export type DoctorQueueEntry = {
  id: string
  appointmentId: string
  queueNumber: number
  status: 'WAITING' | 'IN_CONSULTATION' | 'COMPLETED' | 'SKIPPED' | 'NO_SHOW'
  patientName: string
  patientPhoneNumber: string | null
  appointmentStartAt: string
  appointmentEndAt: string
  reasonForVisit: string | null
  checkedInAt: string | null
  calledAt: string | null
  completedAt: string | null
}

export type DoctorQueueStatistics = {
  totalPatients: number
  waiting: number
  inConsultation: number
  completed: number
  skipped: number
  noShow: number
}

export type DoctorDailyQueue = {
  queueId: string
  doctorProfileId: string
  queueDate: string
  status: 'OPEN' | 'CLOSED'
  lastQueueNumber: number
  statistics: DoctorQueueStatistics
  entries: DoctorQueueEntry[]
}

export type DoctorScheduleBreak = {
  id: string
  startTime: string
  endTime: string
}

export type DoctorWeeklyScheduleInput = {
  dayOfWeek: string
  startTime: string
  endTime: string
  slotDurationMinutes: number
  bufferMinutes: number
  breaks: Array<Pick<DoctorScheduleBreak, 'startTime' | 'endTime'>>
}

export type DoctorWeeklySchedule = DoctorWeeklyScheduleInput & {
  id: string
  active: boolean
  breaks: DoctorScheduleBreak[]
  createdAt: string
  updatedAt: string
}

export type DoctorClinicalNote = {
  id: string
  consultationId: string
  chiefComplaint: string | null
  historyOfPresentIllness: string | null
  examinationNotes: string | null
  assessment: string | null
  treatmentPlan: string | null
  followUpInstructions: string | null
  createdByUserId: string
  createdAt: string
  updatedAt: string
}

export type DoctorDiagnosis = {
  id: string
  consultationId: string
  diagnosisName: string
  diagnosisCode: string | null
  codeSystem: string | null
  diagnosisType: 'PRIMARY' | 'SECONDARY'
  clinicalNotes: string | null
  createdByUserId: string
  createdAt: string
}

export type DoctorClinicalRecords = {
  consultationId: string
  clinicalNote: DoctorClinicalNote | null
  diagnoses: DoctorDiagnosis[]
}

export type DoctorConsultationVitals = {
  id: string
  consultationId: string
  recordedByUserId: string
  systolicBp: number | null
  diastolicBp: number | null
  heartRate: number | null
  temperatureCelsius: number | null
  respiratoryRate: number | null
  oxygenSaturation: number | null
  heightCm: number | null
  weightKg: number | null
  bmi: number | null
  recordedAt: string
  createdAt: string
  updatedAt: string
}

export type DoctorPrescriptionItem = {
  id: string
  prescriptionId: string
  medicineName: string
  strength: string
  dosage: string
  route: string
  frequency: string
  durationDays: number
  quantity: number
  instructions: string | null
  createdAt: string
  updatedAt: string
}

export type DoctorPrescription = {
  id: string
  consultationId: string
  prescribedByUserId: string
  status: 'DRAFT' | 'FINALIZED'
  createdAt: string
  updatedAt: string
  finalizedAt: string | null
  items: DoctorPrescriptionItem[]
}

export type DoctorAiSummaryContent = {
  chiefComplaintSummary: string
  clinicalHistorySummary: string
  examinationFindingsSummary: string
  documentedDiagnoses: string[]
  vitalsSummary: string
  treatmentPlanSummary: string
  prescriptionSummary: string
  followUpInstructionsSummary: string
  missingInformation: string[]
  uncertainties: string[]
}

export type DoctorAiSummarySource = {
  consultationId: string
  sourceFingerprint: string
  capturedAt: string
}

export type DoctorAiSummaryGeneration = {
  generationId: string
  summaryType: 'CONSULTATION' | 'PATIENT_HISTORY'
  consultationId: string | null
  generationStatus: 'PENDING' | 'GENERATING' | 'GENERATED' | 'FAILED'
  reviewStatus: 'PENDING' | 'APPROVED' | 'REJECTED' | null
  summaryContent: DoctorAiSummaryContent | null
  errorCode: string | null
  modelName: string
  promptVersion: string
  createdAt: string
  completedAt: string | null
  sources: DoctorAiSummarySource[]
  freshnessStatus: 'CURRENT' | 'STALE' | 'UNKNOWN' | 'NOT_APPLICABLE'
  freshnessCheckedAt: string | null
}

const appointmentStatuses: readonly string[] = [
  'SCHEDULED',
  'CHECKED_IN',
  'IN_PROGRESS',
  'COMPLETED',
  'CANCELLED',
  'NO_SHOW',
]
const queueEntryStatuses: readonly string[] = [
  'WAITING',
  'IN_CONSULTATION',
  'COMPLETED',
  'SKIPPED',
  'NO_SHOW',
]

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isOptionalString(value: unknown): value is string | null {
  return typeof value === 'string' || value === null
}

export function isDoctorAppointment(
  value: unknown,
): value is DoctorAppointment {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.patientProfileId === 'string' &&
    typeof value.patientName === 'string' &&
    isOptionalString(value.patientPhoneNumber) &&
    typeof value.startAt === 'string' &&
    typeof value.endAt === 'string' &&
    typeof value.status === 'string' &&
    appointmentStatuses.includes(value.status) &&
    typeof value.consultationFee === 'number' &&
    isOptionalString(value.reasonForVisit) &&
    isOptionalString(value.patientNotes) &&
    isOptionalString(value.cancellationReason) &&
    isOptionalString(value.cancelledAt) &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

function isDoctorQueueEntry(value: unknown): value is DoctorQueueEntry {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.appointmentId === 'string' &&
    typeof value.queueNumber === 'number' &&
    typeof value.status === 'string' &&
    queueEntryStatuses.includes(value.status) &&
    typeof value.patientName === 'string' &&
    isOptionalString(value.patientPhoneNumber) &&
    typeof value.appointmentStartAt === 'string' &&
    typeof value.appointmentEndAt === 'string' &&
    isOptionalString(value.reasonForVisit) &&
    isOptionalString(value.checkedInAt) &&
    isOptionalString(value.calledAt) &&
    isOptionalString(value.completedAt)
  )
}

function isDoctorQueueStatistics(
  value: unknown,
): value is DoctorQueueStatistics {
  return (
    isRecord(value) &&
    typeof value.totalPatients === 'number' &&
    typeof value.waiting === 'number' &&
    typeof value.inConsultation === 'number' &&
    typeof value.completed === 'number' &&
    typeof value.skipped === 'number' &&
    typeof value.noShow === 'number'
  )
}

export function isDoctorProfile(value: unknown): value is DoctorProfile {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.userId === 'string' &&
    typeof value.displayName === 'string' &&
    typeof value.specialization === 'string' &&
    isOptionalString(value.qualifications) &&
    (typeof value.experienceYears === 'number' ||
      value.experienceYears === null) &&
    isOptionalString(value.bio) &&
    isOptionalString(value.department) &&
    typeof value.consultationFee === 'number' &&
    isOptionalString(value.clinicAddress) &&
    (value.profileStatus === 'PENDING' ||
      value.profileStatus === 'APPROVED' ||
      value.profileStatus === 'REJECTED') &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

export function isDoctorDailyAppointments(
  value: unknown,
): value is DoctorDailyAppointments {
  return (
    isRecord(value) &&
    typeof value.date === 'string' &&
    typeof value.totalAppointments === 'number' &&
    typeof value.scheduledAppointments === 'number' &&
    typeof value.checkedInAppointments === 'number' &&
    typeof value.inProgressAppointments === 'number' &&
    typeof value.completedAppointments === 'number' &&
    typeof value.cancelledAppointments === 'number' &&
    typeof value.noShowAppointments === 'number' &&
    Array.isArray(value.appointments) &&
    value.appointments.every(isDoctorAppointment)
  )
}

export function isDoctorDailyQueue(value: unknown): value is DoctorDailyQueue {
  return (
    isRecord(value) &&
    typeof value.queueId === 'string' &&
    typeof value.doctorProfileId === 'string' &&
    typeof value.queueDate === 'string' &&
    (value.status === 'OPEN' || value.status === 'CLOSED') &&
    typeof value.lastQueueNumber === 'number' &&
    isDoctorQueueStatistics(value.statistics) &&
    Array.isArray(value.entries) &&
    value.entries.every(isDoctorQueueEntry)
  )
}

function isDoctorScheduleBreak(value: unknown): value is DoctorScheduleBreak {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.startTime === 'string' &&
    typeof value.endTime === 'string'
  )
}

export function isDoctorWeeklySchedule(
  value: unknown,
): value is DoctorWeeklySchedule {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.dayOfWeek === 'string' &&
    typeof value.startTime === 'string' &&
    typeof value.endTime === 'string' &&
    typeof value.slotDurationMinutes === 'number' &&
    typeof value.bufferMinutes === 'number' &&
    typeof value.active === 'boolean' &&
    Array.isArray(value.breaks) &&
    value.breaks.every(isDoctorScheduleBreak) &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

export function isDoctorWeeklyScheduleList(
  value: unknown,
): value is DoctorWeeklySchedule[] {
  return Array.isArray(value) && value.every(isDoctorWeeklySchedule)
}

function isNullableNumber(value: unknown): value is number | null {
  return value === null || typeof value === 'number'
}

export function isDoctorClinicalNote(
  value: unknown,
): value is DoctorClinicalNote {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.consultationId === 'string' &&
    isOptionalString(value.chiefComplaint) &&
    isOptionalString(value.historyOfPresentIllness) &&
    isOptionalString(value.examinationNotes) &&
    isOptionalString(value.assessment) &&
    isOptionalString(value.treatmentPlan) &&
    isOptionalString(value.followUpInstructions) &&
    typeof value.createdByUserId === 'string' &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

export function isDoctorDiagnosis(
  value: unknown,
): value is DoctorDiagnosis {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.consultationId === 'string' &&
    typeof value.diagnosisName === 'string' &&
    isOptionalString(value.diagnosisCode) &&
    isOptionalString(value.codeSystem) &&
    (value.diagnosisType === 'PRIMARY' ||
      value.diagnosisType === 'SECONDARY') &&
    isOptionalString(value.clinicalNotes) &&
    typeof value.createdByUserId === 'string' &&
    typeof value.createdAt === 'string'
  )
}

export function isDoctorClinicalRecords(
  value: unknown,
): value is DoctorClinicalRecords {
  return (
    isRecord(value) &&
    typeof value.consultationId === 'string' &&
    (value.clinicalNote === null || isDoctorClinicalNote(value.clinicalNote)) &&
    Array.isArray(value.diagnoses) &&
    value.diagnoses.every(isDoctorDiagnosis)
  )
}

export function isDoctorConsultationVitals(
  value: unknown,
): value is DoctorConsultationVitals {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.consultationId === 'string' &&
    typeof value.recordedByUserId === 'string' &&
    isNullableNumber(value.systolicBp) &&
    isNullableNumber(value.diastolicBp) &&
    isNullableNumber(value.heartRate) &&
    isNullableNumber(value.temperatureCelsius) &&
    isNullableNumber(value.respiratoryRate) &&
    isNullableNumber(value.oxygenSaturation) &&
    isNullableNumber(value.heightCm) &&
    isNullableNumber(value.weightKg) &&
    isNullableNumber(value.bmi) &&
    typeof value.recordedAt === 'string' &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

function isDoctorPrescriptionItem(
  value: unknown,
): value is DoctorPrescriptionItem {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.prescriptionId === 'string' &&
    typeof value.medicineName === 'string' &&
    typeof value.strength === 'string' &&
    typeof value.dosage === 'string' &&
    typeof value.route === 'string' &&
    typeof value.frequency === 'string' &&
    typeof value.durationDays === 'number' &&
    typeof value.quantity === 'number' &&
    isOptionalString(value.instructions) &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string'
  )
}

export function isDoctorPrescription(
  value: unknown,
): value is DoctorPrescription {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.consultationId === 'string' &&
    typeof value.prescribedByUserId === 'string' &&
    (value.status === 'DRAFT' || value.status === 'FINALIZED') &&
    typeof value.createdAt === 'string' &&
    typeof value.updatedAt === 'string' &&
    isOptionalString(value.finalizedAt) &&
    Array.isArray(value.items) &&
    value.items.every(isDoctorPrescriptionItem)
  )
}

function isStringArray(value: unknown): value is string[] {
  return Array.isArray(value) && value.every((item) => typeof item === 'string')
}

function isDoctorAiSummaryContent(
  value: unknown,
): value is DoctorAiSummaryContent {
  return (
    isRecord(value) &&
    typeof value.chiefComplaintSummary === 'string' &&
    typeof value.clinicalHistorySummary === 'string' &&
    typeof value.examinationFindingsSummary === 'string' &&
    isStringArray(value.documentedDiagnoses) &&
    typeof value.vitalsSummary === 'string' &&
    typeof value.treatmentPlanSummary === 'string' &&
    typeof value.prescriptionSummary === 'string' &&
    typeof value.followUpInstructionsSummary === 'string' &&
    isStringArray(value.missingInformation) &&
    isStringArray(value.uncertainties)
  )
}

function isDoctorAiSummarySource(value: unknown): value is DoctorAiSummarySource {
  return (
    isRecord(value) &&
    typeof value.consultationId === 'string' &&
    typeof value.sourceFingerprint === 'string' &&
    typeof value.capturedAt === 'string'
  )
}

export function isDoctorAiSummaryGeneration(
  value: unknown,
): value is DoctorAiSummaryGeneration {
  if (!isRecord(value)) return false

  const generationStatus =
    value.generationStatus === 'PENDING' ||
    value.generationStatus === 'GENERATING' ||
    value.generationStatus === 'GENERATED' ||
    value.generationStatus === 'FAILED'
  const reviewStatus =
    value.reviewStatus === null ||
    value.reviewStatus === 'PENDING' ||
    value.reviewStatus === 'APPROVED' ||
    value.reviewStatus === 'REJECTED'
  const summaryContentValid =
    value.generationStatus === 'GENERATED'
      ? isDoctorAiSummaryContent(value.summaryContent)
      : value.summaryContent === null

  return (
    typeof value.generationId === 'string' &&
    (value.summaryType === 'CONSULTATION' ||
      value.summaryType === 'PATIENT_HISTORY') &&
    isOptionalString(value.consultationId) &&
    generationStatus &&
    reviewStatus &&
    summaryContentValid &&
    isOptionalString(value.errorCode) &&
    typeof value.modelName === 'string' &&
    typeof value.promptVersion === 'string' &&
    typeof value.createdAt === 'string' &&
    isOptionalString(value.completedAt) &&
    Array.isArray(value.sources) &&
    value.sources.every(isDoctorAiSummarySource) &&
    (value.freshnessStatus === 'CURRENT' ||
      value.freshnessStatus === 'STALE' ||
      value.freshnessStatus === 'UNKNOWN' ||
      value.freshnessStatus === 'NOT_APPLICABLE') &&
    isOptionalString(value.freshnessCheckedAt)
  )
}

export function doctorConsultationAiSummaryPath(
  consultationId: string,
): string {
  return `/api/v1/doctors/me/consultations/${encodeURIComponent(consultationId)}/ai-summary`
}

export function doctorAiSummaryReviewPath(generationId: string): string {
  return `/api/v1/doctors/me/consultations/ai-summaries/${encodeURIComponent(generationId)}/review`
}

export function doctorAppointmentActionPath(
  appointmentId: string,
  action: 'check-in' | 'start' | 'complete' | 'no-show',
): string {
  return `/api/v1/doctors/me/appointments/${encodeURIComponent(appointmentId)}/${action}`
}

export function doctorAppointmentConsultationPath(
  appointmentId: string,
): string {
  return `/api/v1/doctors/me/appointments/${encodeURIComponent(appointmentId)}/consultation`
}

export function doctorQueueEntrySkipPath(entryId: string): string {
  return `/api/v1/doctors/me/queue/entries/${encodeURIComponent(entryId)}/skip`
}
