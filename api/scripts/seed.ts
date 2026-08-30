import { config } from "dotenv";
import { hash } from "bcryptjs";
import { neon } from "@neondatabase/serverless";
import { drizzle } from "drizzle-orm/neon-http";
import { doctorSeed, specializationSeed } from "../lib/seed-data";
import { doctors, healthProfiles, specializations, users } from "../lib/schema";

config({ path: ".env.local" });

const url = process.env.DATABASE_URL;
if (!url) {
  throw new Error("DATABASE_URL is not set.");
}

const db = drizzle(neon(url));

async function main() {
  const passwordHash = await hash("DemoPass@123", 10);

  await db
    .insert(users)
    .values([
      {
        id: "pat-priya",
        email: "priya.desai@mediflow.dev",
        passwordHash,
        firstName: "Priya",
        lastName: "Desai",
        role: "patient",
      },
      {
        id: "doc-ananya",
        email: "ananya.sharma@mediflow.dev",
        passwordHash,
        firstName: "Ananya",
        lastName: "Sharma",
        role: "doctor",
      },
    ])
    .onConflictDoNothing();

  await db.insert(healthProfiles).values({ userId: "pat-priya", city: "Pune", bloodGroup: "B+" }).onConflictDoNothing();
  await db.insert(specializations).values(specializationSeed).onConflictDoNothing();
  await db.insert(doctors).values(doctorSeed).onConflictDoNothing();

  console.log("Seeded specializations, doctors, and demo accounts.");
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
