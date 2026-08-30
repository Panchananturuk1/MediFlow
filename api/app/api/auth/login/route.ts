import { compare } from "bcryptjs";
import { eq } from "drizzle-orm";
import { publicUser, signToken } from "@/lib/auth";
import { getDb } from "@/lib/db";
import { fail, json, readBody } from "@/lib/http";
import { users } from "@/lib/schema";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const body = await readBody<{ email?: string; password?: string }>(request);
  const email = body.email?.trim().toLowerCase() ?? "";
  const password = body.password ?? "";
  if (!email.includes("@") || password.length < 6) {
    return fail("Check your email and password.");
  }
  const db = getDb();
  const [row] = await db.select().from(users).where(eq(users.email, email)).limit(1);
  if (!row || !(await compare(password, row.passwordHash))) {
    return fail("Email or password is incorrect.", 401);
  }
  const user = publicUser(row);
  return json({ token: await signToken(user), user });
}
