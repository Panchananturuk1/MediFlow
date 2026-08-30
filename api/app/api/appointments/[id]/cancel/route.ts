import { eq } from "drizzle-orm";
import { requireUser, statusOf } from "@/lib/auth";
import { getDb } from "@/lib/db";
import { fail, json } from "@/lib/http";
import { toAppointment } from "@/lib/mappers";
import { appointments } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function POST(request: Request, context: { params: Promise<{ id: string }> }) {
  try {
    const user = await requireUser(request);
    const { id } = await context.params;
    const db = getDb();
    const [row] = await db.select().from(appointments).where(eq(appointments.id, id)).limit(1);
    if (!row || (row.patientId !== user.id && row.doctorId !== user.id)) {
      return fail("Appointment not found.", 404);
    }
    const [updated] = await db
      .update(appointments)
      .set({ status: "CANCELLED" })
      .where(eq(appointments.id, id))
      .returning();
    return json(toAppointment(updated ?? { ...row, status: "CANCELLED" }));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not cancel appointment.", statusOf(error));
  }
}
