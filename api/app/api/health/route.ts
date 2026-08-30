import { getDb } from "@/lib/db";
import { doctors } from "@/lib/schema";
import { fail, json } from "@/lib/http";
import { count } from "drizzle-orm";

export const dynamic = "force-dynamic";

export async function GET() {
  try {
    const db = getDb();
    const [row] = await db.select({ doctors: count() }).from(doctors);
    return json({ ok: true, service: "mediflow-api", doctors: row?.doctors ?? 0 });
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Database unavailable.", 503);
  }
}
