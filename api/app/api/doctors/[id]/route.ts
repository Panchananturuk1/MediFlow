import { eq } from "drizzle-orm";
import { getDb } from "@/lib/db";
import { fail, json } from "@/lib/http";
import { toDoctor } from "@/lib/mappers";
import { doctors } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function GET(_request: Request, context: { params: Promise<{ id: string }> }) {
  const { id } = await context.params;
  const [row] = await getDb().select().from(doctors).where(eq(doctors.id, id)).limit(1);
  if (!row) return fail("Doctor not found.", 404);
  return json(toDoctor(row));
}
