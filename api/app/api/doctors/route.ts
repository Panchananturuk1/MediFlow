import { and, eq, ilike, or } from "drizzle-orm";
import { getDb } from "@/lib/db";
import { fail, json } from "@/lib/http";
import { toDoctor } from "@/lib/mappers";
import { doctors, specializations } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function GET(request: Request) {
  try {
    const url = new URL(request.url);
    const q = url.searchParams.get("q")?.trim() ?? "";
    const specialization = url.searchParams.get("specialization")?.trim() ?? "";
    const onlineOnly = url.searchParams.get("onlineOnly") === "true";

    const db = getDb();
    const filters = [];
    if (q) {
      filters.push(
        or(
          ilike(doctors.firstName, `%${q}%`),
          ilike(doctors.lastName, `%${q}%`),
          ilike(doctors.specialization, `%${q}%`),
        ),
      );
    }
    if (specialization) {
      const [spec] = await db
        .select()
        .from(specializations)
        .where(eq(specializations.slug, specialization))
        .limit(1);
      filters.push(eq(doctors.specialization, spec?.name ?? specialization));
    }
    if (onlineOnly) {
      filters.push(eq(doctors.isOnline, true));
    }

    const rows = await db
      .select()
      .from(doctors)
      .where(filters.length ? and(...filters) : undefined);
    return json(rows.map(toDoctor));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not load doctors.", 500);
  }
}
