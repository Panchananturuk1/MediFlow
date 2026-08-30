import { getDb } from "@/lib/db";
import { fail, json } from "@/lib/http";
import { toSpecialization } from "@/lib/mappers";
import { specializations } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function GET() {
  try {
    const rows = await getDb().select().from(specializations);
    return json(rows.map(toSpecialization));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not load specializations.", 500);
  }
}
