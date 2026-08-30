import { count } from "drizzle-orm";
import { getDb } from "@/lib/db";
import { doctors } from "@/lib/schema";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  let doctorCount = 0;
  let database = "offline";
  try {
    const [row] = await getDb().select({ value: count() }).from(doctors);
    doctorCount = row?.value ?? 0;
    database = "connected";
  } catch {
    database = "offline";
  }

  return (
    <main>
      <p className="eyebrow">MEDIFLOW API</p>
      <h1>Doctor booking backend</h1>
      <p>
        This Vercel service is the API for the Android app. It is not a patient website.
      </p>
      <ul>
        <li>Database: {database}</li>
        <li>Doctors: {doctorCount}</li>
        <li>Health: /api/health</li>
      </ul>
    </main>
  );
}
