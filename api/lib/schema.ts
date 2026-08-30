import { sql } from "drizzle-orm";
import {
  bigint,
  boolean,
  integer,
  jsonb,
  numeric,
  pgTable,
  text,
  timestamp,
  uniqueIndex,
} from "drizzle-orm/pg-core";

export const users = pgTable("users", {
  id: text("id").primaryKey(),
  email: text("email").notNull().unique(),
  passwordHash: text("password_hash").notNull(),
  firstName: text("first_name").notNull(),
  lastName: text("last_name").notNull(),
  role: text("role").notNull(),
  createdAt: timestamp("created_at", { withTimezone: true }).defaultNow().notNull(),
});

export const specializations = pgTable("specializations", {
  slug: text("slug").primaryKey(),
  name: text("name").notNull(),
});

export const doctors = pgTable("doctors", {
  id: text("id").primaryKey(),
  userId: text("user_id").references(() => users.id),
  firstName: text("first_name").notNull(),
  lastName: text("last_name").notNull(),
  specialization: text("specialization").notNull(),
  qualifications: text("qualifications").notNull(),
  hospital: text("hospital").notNull(),
  about: text("about").notNull(),
  experienceYears: integer("experience_years").notNull(),
  feeInr: integer("fee_inr").notNull(),
  rating: numeric("rating", { precision: 3, scale: 2 }).notNull(),
  reviewCount: integer("review_count").notNull(),
  languages: jsonb("languages").$type<string[]>().notNull(),
  isOnline: boolean("is_online").notNull(),
  isVerified: boolean("is_verified").notNull().default(true),
  expertise: jsonb("expertise").$type<string[]>().notNull(),
  workDays: jsonb("work_days").$type<string[]>().notNull(),
});

export const appointments = pgTable(
  "appointments",
  {
    id: text("id").primaryKey(),
    code: text("code").notNull().unique(),
    doctorId: text("doctor_id")
      .notNull()
      .references(() => doctors.id),
    patientId: text("patient_id")
      .notNull()
      .references(() => users.id),
    patientName: text("patient_name").notNull(),
    type: text("type").notNull(),
    status: text("status").notNull(),
    startMillis: bigint("start_millis", { mode: "number" }).notNull(),
    endMillis: bigint("end_millis", { mode: "number" }).notNull(),
    feeInr: integer("fee_inr").notNull(),
    createdAt: timestamp("created_at", { withTimezone: true }).defaultNow().notNull(),
  },
  (table) => [
    uniqueIndex("appointments_doctor_slot_active")
      .on(table.doctorId, table.startMillis)
      .where(sql`${table.status} not in ('CANCELLED', 'REFUNDED', 'NO_SHOW')`),
  ],
);

export const healthProfiles = pgTable("health_profiles", {
  userId: text("user_id")
    .primaryKey()
    .references(() => users.id),
  bloodGroup: text("blood_group").notNull().default(""),
  allergies: text("allergies").notNull().default(""),
  city: text("city").notNull().default(""),
});
