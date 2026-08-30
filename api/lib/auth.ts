import { eq } from "drizzle-orm";
import { jwtVerify, SignJWT } from "jose";
import { getDb } from "./db";
import { users } from "./schema";

export type AuthUser = {
  id: string;
  name: string;
  email: string;
  role: string;
};

function secret() {
  const value = process.env.JWT_SECRET;
  if (!value) {
    throw new Error("JWT_SECRET is not set.");
  }
  return new TextEncoder().encode(value);
}

export function publicUser(row: {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: string;
}): AuthUser {
  const name =
    row.role === "doctor"
      ? `Dr. ${row.firstName} ${row.lastName}`
      : `${row.firstName} ${row.lastName}`;
  return { id: row.id, name, email: row.email, role: row.role };
}

export async function signToken(user: AuthUser) {
  return new SignJWT({ email: user.email, role: user.role })
    .setProtectedHeader({ alg: "HS256" })
    .setSubject(user.id)
    .setIssuedAt()
    .setExpirationTime("30d")
    .sign(secret());
}

export async function requireUser(request: Request): Promise<AuthUser> {
  const header = request.headers.get("authorization") ?? "";
  const token = header.startsWith("Bearer ") ? header.slice(7).trim() : "";
  if (!token) {
    throw Object.assign(new Error("Sign in required."), { status: 401 });
  }
  try {
    const { payload } = await jwtVerify(token, secret());
    const id = String(payload.sub ?? "");
    if (!id) {
      throw new Error("invalid");
    }
    const db = getDb();
    const [row] = await db.select().from(users).where(eq(users.id, id)).limit(1);
    if (!row) {
      throw new Error("invalid");
    }
    return publicUser(row);
  } catch (error) {
    if (error && typeof error === "object" && "status" in error) {
      throw error;
    }
    throw Object.assign(new Error("Session expired. Sign in again."), { status: 401 });
  }
}

export function statusOf(error: unknown, fallback = 400) {
  if (error && typeof error === "object" && "status" in error) {
    const status = Number((error as { status?: number }).status);
    if (Number.isFinite(status)) return status;
  }
  return fallback;
}
