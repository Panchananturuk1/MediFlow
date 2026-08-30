import { eq } from "drizzle-orm";
import { requireUser, statusOf } from "@/lib/auth";
import { getDb } from "@/lib/db";
import { fail, json, readBody } from "@/lib/http";
import { toProfile } from "@/lib/mappers";
import { healthProfiles } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function GET(request: Request) {
  try {
    const user = await requireUser(request);
    const [row] = await getDb()
      .select()
      .from(healthProfiles)
      .where(eq(healthProfiles.userId, user.id))
      .limit(1);
    return json(toProfile(row));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not load profile.", statusOf(error, 401));
  }
}

export async function PUT(request: Request) {
  try {
    const user = await requireUser(request);
    const body = await readBody<{ bloodGroup?: string; allergies?: string; city?: string }>(request);
    const values = {
      userId: user.id,
      bloodGroup: body.bloodGroup?.trim() ?? "",
      allergies: body.allergies?.trim() ?? "",
      city: body.city?.trim() ?? "",
    };
    await getDb()
      .insert(healthProfiles)
      .values(values)
      .onConflictDoUpdate({
        target: healthProfiles.userId,
        set: {
          bloodGroup: values.bloodGroup,
          allergies: values.allergies,
          city: values.city,
        },
      });
    return json(toProfile(values));
  } catch (error) {
    return fail(error instanceof Error ? error.message : "Could not save profile.", statusOf(error));
  }
}
