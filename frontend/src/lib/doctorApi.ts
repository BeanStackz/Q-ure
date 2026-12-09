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

function isDoctorAppointment(value: unknown): value is DoctorAppointment {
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

export function doctorAppointmentActionPath(
  appointmentId: string,
  action: 'check-in' | 'start' | 'complete' | 'no-show',
): string {
  return `/api/v1/doctors/me/appointments/${encodeURIComponent(appointmentId)}/${action}`
}

export function doctorQueueEntrySkipPath(entryId: string): string {
  return `/api/v1/doctors/me/queue/entries/${encodeURIComponent(entryId)}/skip`
}
