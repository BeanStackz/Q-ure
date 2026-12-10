export type PatientProfile = {
  id: string
  userId: string
  firstName: string
  lastName: string
  dateOfBirth: string | null
  gender: string | null
  phoneNumber: string | null
  addressLine: string | null
  city: string | null
  state: string | null
  postalCode: string | null
  createdAt: string
  updatedAt: string
}

export type PatientProfileInput = {
  firstName: string
  lastName: string
  dateOfBirth: string | null
  gender: string | null
  phoneNumber: string | null
  addressLine: string | null
  city: string | null
  state: string | null
  postalCode: string | null
}

export type PatientConsultationSummary = {
  consultationId: string
  appointmentId: string
  doctorName: string
  doctorSpecialization: string
  status: 'COMPLETED'
  startedAt: string
  completedAt: string | null
}

export type PatientConsultationHistoryPage = {
  content: PatientConsultationSummary[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type PatientPrescriptionItem = {
  id: string
  medicineName: string
  strength: string
  dosage: string
  route: string
  frequency: string
  durationDays: number
  quantity: number
  instructions: string | null
}

export type PatientPrescription = {
  status: 'FINALIZED'
  finalizedAt: string
  items: PatientPrescriptionItem[]
}

export type PatientConsultationDetail = PatientConsultationSummary & {
  prescription: PatientPrescription | null
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isNullableString(value: unknown): value is string | null {
  return typeof value === 'string' || value === null
}

function isPatientConsultationSummary(
  value: unknown,
): value is PatientConsultationSummary {
  return (
    isRecord(value) &&
    typeof value.consultationId === 'string' &&
    typeof value.appointmentId === 'string' &&
    typeof value.doctorName === 'string' &&
    typeof value.doctorSpecialization === 'string' &&
    value.status === 'COMPLETED' &&
    typeof value.startedAt === 'string' &&
    isNullableString(value.completedAt)
  )
}

export function isPatientConsultationHistoryPage(
  value: unknown,
): value is PatientConsultationHistoryPage {
  return (
    isRecord(value) &&
    Array.isArray(value.content) &&
    value.content.every(isPatientConsultationSummary) &&
    typeof value.page === 'number' &&
    typeof value.size === 'number' &&
    typeof value.totalElements === 'number' &&
    typeof value.totalPages === 'number' &&
    typeof value.first === 'boolean' &&
    typeof value.last === 'boolean'
  )
}

function isPatientPrescriptionItem(
  value: unknown,
): value is PatientPrescriptionItem {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.medicineName === 'string' &&
    typeof value.strength === 'string' &&
    typeof value.dosage === 'string' &&
    typeof value.route === 'string' &&
    typeof value.frequency === 'string' &&
    typeof value.durationDays === 'number' &&
    typeof value.quantity === 'number' &&
    isNullableString(value.instructions)
  )
}

function isPatientPrescription(value: unknown): value is PatientPrescription {
  return (
    isRecord(value) &&
    value.status === 'FINALIZED' &&
    typeof value.finalizedAt === 'string' &&
    Array.isArray(value.items) &&
    value.items.every(isPatientPrescriptionItem)
  )
}

export function isPatientConsultationDetail(
  value: unknown,
): value is PatientConsultationDetail {
  return (
    isRecord(value) &&
    isPatientConsultationSummary(value) &&
    'prescription' in value &&
    (value.prescription === null || isPatientPrescription(value.prescription))
  )
}
