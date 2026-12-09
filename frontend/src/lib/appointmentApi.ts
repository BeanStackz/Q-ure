export type PatientAppointment = {
  id: string
  patientProfileId: string
  doctorProfileId: string
  startAt: string
  endAt: string
  status: string
  consultationFee: number
  reasonForVisit: string | null
  patientNotes: string | null
  createdAt: string
}

export type AppointmentPage = {
  content: PatientAppointment[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type DoctorAvailableSlot = {
  doctorProfileId: string
  date: string
  startAt: string
  endAt: string
  durationMinutes: number
}

export type AppointmentBookingInput = {
  doctorProfileId: string
  startAt: string
  reasonForVisit: string | null
  patientNotes: string | null
}

export type AppointmentCancellationResponse = {
  appointmentId: string
  status: string
  cancellationReason: string | null
  cancelledAt: string
}

export type PatientQueueStatus = {
  appointmentId: string
  queueDate: string
  queueNumber: number
  queueStatus: 'OPEN' | 'CLOSED'
  entryStatus: 'WAITING' | 'IN_CONSULTATION' | 'COMPLETED' | 'SKIPPED' | 'NO_SHOW'
  patientsAhead: number
  currentlyServingQueueNumber: number | null
  estimatedWaitMinutes: number | null
  lastUpdatedAt: string
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

const queueEntryStatuses: readonly string[] = [
  'WAITING',
  'IN_CONSULTATION',
  'COMPLETED',
  'SKIPPED',
  'NO_SHOW',
]

export function isPatientAppointment(
  value: unknown,
): value is PatientAppointment {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.patientProfileId === 'string' &&
    typeof value.doctorProfileId === 'string' &&
    typeof value.startAt === 'string' &&
    typeof value.endAt === 'string' &&
    typeof value.status === 'string' &&
    typeof value.consultationFee === 'number' &&
    (typeof value.reasonForVisit === 'string' ||
      value.reasonForVisit === null) &&
    (typeof value.patientNotes === 'string' || value.patientNotes === null) &&
    typeof value.createdAt === 'string'
  )
}

export function isPatientQueueStatus(
  value: unknown,
): value is PatientQueueStatus {
  return (
    isRecord(value) &&
    typeof value.appointmentId === 'string' &&
    typeof value.queueDate === 'string' &&
    typeof value.queueNumber === 'number' &&
    (value.queueStatus === 'OPEN' || value.queueStatus === 'CLOSED') &&
    typeof value.entryStatus === 'string' &&
    queueEntryStatuses.includes(value.entryStatus) &&
    typeof value.patientsAhead === 'number' &&
    (typeof value.currentlyServingQueueNumber === 'number' ||
      value.currentlyServingQueueNumber === null) &&
    (typeof value.estimatedWaitMinutes === 'number' ||
      value.estimatedWaitMinutes === null) &&
    typeof value.lastUpdatedAt === 'string'
  )
}

export function isAppointmentPage(value: unknown): value is AppointmentPage {
  return (
    isRecord(value) &&
    Array.isArray(value.content) &&
    value.content.every(isPatientAppointment) &&
    typeof value.page === 'number' &&
    typeof value.size === 'number' &&
    typeof value.totalElements === 'number' &&
    typeof value.totalPages === 'number' &&
    typeof value.first === 'boolean' &&
    typeof value.last === 'boolean'
  )
}

export function isAppointmentCancellationResponse(
  value: unknown,
): value is AppointmentCancellationResponse {
  return (
    isRecord(value) &&
    typeof value.appointmentId === 'string' &&
    typeof value.status === 'string' &&
    (typeof value.cancellationReason === 'string' ||
      value.cancellationReason === null) &&
    typeof value.cancelledAt === 'string'
  )
}

export function doctorAvailabilityPath(
  doctorProfileId: string,
  date: string,
): string {
  const params = new URLSearchParams({ date })
  return `/api/v1/doctors/${encodeURIComponent(doctorProfileId)}/availability?${params.toString()}`
}

export function patientQueueStatusPath(appointmentId: string): string {
  return `/api/v1/patients/me/appointments/${encodeURIComponent(appointmentId)}/queue`
}

export function patientQueueEventsPath(appointmentId: string): string {
  return `${patientQueueStatusPath(appointmentId)}/events`
}
