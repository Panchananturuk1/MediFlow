# MediFlow

Native Android healthcare app plus a Vercel API backed by Neon Postgres.

The Android app (Kotlin, Jetpack Compose) is the patient/doctor client. The `api/` folder is a Next.js App Router service that Vercel hosts. There is no consumer website.

## Android

Open this folder in Android Studio as a Gradle project, then run the `app` configuration (min SDK 26).

```bash
.\gradlew.bat :app:installDebug
```

The app talks to `https://medi-flow-beta.vercel.app`.

## API

```bash
cd api
npm install
# copy .env.example to .env.local and fill DATABASE_URL + JWT_SECRET
npm run db:push
npm run db:seed
npm run dev
```

Vercel must build from the `api` directory (Project Settings → Root Directory = `api`). Add `JWT_SECRET` there; Neon already injects `DATABASE_URL`.

## Demo accounts

Password: `DemoPass@123`

- Patient: `priya.desai@mediflow.dev`
- Doctor: `ananya.sharma@mediflow.dev`

## Stack

Android: AGP 8.7.3, Kotlin 2.0.21, Gradle 8.12, Compose BOM 2024.12.01, Navigation Compose, Retrofit, Coil.

API: Next.js, Drizzle ORM, Neon Postgres, JWT sessions.

## What is not built yet

Live video (Daily/Agora), prescriptions, pharmacy, lab reports, and an admin console.
