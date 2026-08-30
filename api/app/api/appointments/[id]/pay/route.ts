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
    if (!row || row.patientId !== user.id) {
      return fail("Appointment not found.", 404);
    }
    if (row.status !== "PENDING") {
      return json(toAppointment(row));
    }
    const [updated] = await db
      .update(appointments)
      .set({ status: "UPCOMING" })
      .where(eq(appointments.id, id))
      .returning();
    return json(toAppointment(updated ?? { ...row, status: "UPCOMING" }));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Payment could not be confirmed.", statusOf(error));
  }
}
