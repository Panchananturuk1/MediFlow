# MediFlow

Native Android healthcare app. Kotlin, Gradle, Jetpack Compose, Material 3, Navigation Compose, Retrofit/OkHttp — the same stack as `freshcart-app/android`.

There is no web app in this repo. Phase 1 is doctor discovery, booking, and a local appointment store.

## Open in Android Studio

1. Open this folder (`MediFlow`) as a Gradle project.
2. Wait for the Gradle sync.
3. Run the `app` configuration on an emulator or device (min SDK 26).

Or from a terminal:

```bash
.\gradlew.bat :app:installDebug
```

## Demo accounts

Password: `DemoPass@123`

- Patient: `priya.desai@mediflow.dev`
- Doctor: `ananya.sharma@mediflow.dev`

## Stack

- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Gradle 8.12
- Compose BOM 2024.12.01
- Navigation Compose
- Retrofit + OkHttp + kotlinx.serialization
- Coil
- AndroidX SplashScreen

`Network.kt` already defines the API client for a future backend. Until that exists, `MediFlowRepository` serves local seed doctors and persists appointments on the device.

## What is not built yet

Live video (Daily/Agora), prescriptions, pharmacy, lab reports, and an admin console. Those stay out of the way of the consultation booking flow.
