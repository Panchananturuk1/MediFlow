import { and, eq, or } from "drizzle-orm";
import { requireUser, statusOf } from "@/lib/auth";
import { getDb } from "@/lib/db";
import { fail, json, readBody } from "@/lib/http";
import { toAppointment } from "@/lib/mappers";
import { appointments, doctors } from "@/lib/schema";
import { isActiveStatus } from "@/lib/slots";

export const dynamic = "force-dynamic";

export async function GET(request: Request) {
  try {
    const user = await requireUser(request);
    const db = getDb();
    const rows =
      user.role === "doctor"
        ? await db
            .select()
            .from(appointments)
            .where(
              or(
                eq(appointments.doctorId, user.id),
                eq(appointments.patientId, user.id),
              ),
            )
        : await db.select().from(appointments).where(eq(appointments.patientId, user.id));
    return json(rows.map(toAppointment));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not load appointments.", statusOf(error, 401));
  }
}

export async function POST(request: Request) {
  try {
    const user = await requireUser(request);
    if (user.role !== "patient") {
      return fail("Only patients can book appointments.", 403);
    }
    const body = await readBody<{
      doctorId?: string;
      type?: string;
      startMillis?: number;
      patientName?: string;
    }>(request);
    const doctorId = body.doctorId ?? "";
    const startMillis = Number(body.startMillis);
    const type = body.type === "clinic" ? "clinic" : "video";
    if (!doctorId || !Number.isFinite(startMillis)) {
      return fail("Choose a doctor and a time slot.");
    }
    if (startMillis <= Date.now()) {
      return fail("That slot has already passed.");
    }

    const db = getDb();
    const [doctor] = await db.select().from(doctors).where(eq(doctors.id, doctorId)).limit(1);
    if (!doctor) return fail("Doctor not found.", 404);

    const clash = await db
      .select({ id: appointments.id, status: appointments.status })
      .from(appointments)
      .where(and(eq(appointments.doctorId, doctorId), eq(appointments.startMillis, startMillis)));
    if (clash.some((row) => isActiveStatus(row.status))) {
      return fail("This appointment slot is no longer available.", 409);
    }

    const year = new Date().getFullYear() % 100;
    const code = `MF${year}${Math.floor(100000 + Math.random() * 900000)}`;
    try {
      const [row] = await db
        .insert(appointments)
        .values({
          id: crypto.randomUUID(),
          code,
          doctorId,
          patientId: user.id,
          patientName: body.patientName?.trim() || user.name,
          type,
          status: "PENDING",
          startMillis,
          endMillis: startMillis + 15 * 60_000,
          feeInr: doctor.feeInr,
        })
        .returning();
      if (!row) return fail("Could not book appointment.", 500);
      return json(toAppointment(row), 201);
    } catch {
      return fail("This appointment slot is no longer available.", 409);
    }
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not book appointment.", statusOf(error));
  }
}
