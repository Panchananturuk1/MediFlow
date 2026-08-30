import { hash } from "bcryptjs";
import { publicUser, signToken } from "@/lib/auth";
import { getDb } from "@/lib/db";
import { fail, json, readBody } from "@/lib/http";
import { healthProfiles, users } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const body = await readBody<{
    firstName?: string;
    lastName?: string;
    email?: string;
    password?: string;
    role?: string;
  }>(request);
  const firstName = body.firstName?.trim() ?? "";
  const lastName = body.lastName?.trim() ?? "";
  const email = body.email?.trim().toLowerCase() ?? "";
  const password = body.password ?? "";
  const role = body.role === "doctor" ? "doctor" : "patient";
  if (!firstName || !lastName) return fail("Please enter your name.");
  if (!email.includes("@")) return fail("Enter a valid email.");
  if (password.length < 8) return fail("Use at least 8 characters for the password.");

  const db = getDb();
  const id = crypto.randomUUID();
  try {
    await db.insert(users).values({
      id,
      email,
      passwordHash: await hash(password, 10),
      firstName,
      lastName,
      role,
    });
    if (role === "patient") {
      await db.insert(healthProfiles).values({ userId: id });
    }
  } catch {
    return fail("An account with this email already exists.", 409);
  }
  const user = publicUser({ id, firstName, lastName, email, role });
  return json({ token: await signToken(user), user }, 201);
}
