import { and, eq } from "drizzle-orm";
import { getDb } from "@/lib/db";
import { fail, json } from "@/lib/http";
import { appointments, doctors } from "@/lib/schema";
import { dateFromMillis, isActiveStatus, slotsForDay } from "@/lib/slots";

export const dynamic = "force-dynamic";

export async function GET(request: Request, context: { params: Promise<{ id: string }> }) {
  const { id } = await context.params;
  const url = new URL(request.url);
  const date =
    url.searchParams.get("date") ??
    (url.searchParams.get("day")
      ? dateFromMillis(Number(url.searchParams.get("day")))
      : dateFromMillis(Date.now()));
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
    return fail("Use date=YYYY-MM-DD.");
  }

  const db = getDb();
  const [doctor] = await db.select().from(doctors).where(eq(doctors.id, id)).limit(1);
  if (!doctor) return fail("Doctor not found.", 404);

  const booked = await db
    .select({ startMillis: appointments.startMillis, status: appointments.status })
    .from(appointments)
    .where(and(eq(appointments.doctorId, id)));

  return json(
    slotsForDay(
      doctor.workDays,
      date,
      booked.filter((row) => isActiveStatus(row.status)).map((row) => row.startMillis),
    ),
  );
}
