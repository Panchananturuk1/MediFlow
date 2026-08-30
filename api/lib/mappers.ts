import type { appointments, doctors, healthProfiles, specializations } from "./schema";

type DoctorRow = typeof doctors.$inferSelect;
type AppointmentRow = typeof appointments.$inferSelect;
type ProfileRow = typeof healthProfiles.$inferSelect;
type SpecRow = typeof specializations.$inferSelect;

export function toDoctor(row: DoctorRow) {
  return {
    id: row.id,
    firstName: row.firstName,
    lastName: row.lastName,
    specialization: row.specialization,
    qualifications: row.qualifications,
    hospital: row.hospital,
    about: row.about,
    experienceYears: row.experienceYears,
    feeInr: row.feeInr,
    rating: Number(row.rating),
    reviewCount: row.reviewCount,
    languages: row.languages,
    isOnline: row.isOnline,
    isVerified: row.isVerified,
    expertise: row.expertise,
    workDays: row.workDays,
  };
}

export function toAppointment(row: AppointmentRow) {
  return {
    id: row.id,
    code: row.code,
    doctorId: row.doctorId,
    patientName: row.patientName,
    type: row.type,
    status: row.status,
    startMillis: row.startMillis,
    endMillis: row.endMillis,
    feeInr: row.feeInr,
  };
}

export function toProfile(row: ProfileRow | undefined) {
  return {
    bloodGroup: row?.bloodGroup ?? "",
    allergies: row?.allergies ?? "",
    city: row?.city ?? "",
  };
}

export function toSpecialization(row: SpecRow) {
  return { slug: row.slug, name: row.name };
}
