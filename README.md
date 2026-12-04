# NicPixel

NicPixel is an Android cellular network monitor for inspecting signal quality and radio-reported cell information without mobile data or root access.

## Requirements

- Android 6.0 or later (API 23)
- A device with cellular radio support
- Precise location permission and enabled location services

## Build

Use JDK 17, Gradle 8.13 and Android SDK 36.1. Open the project in Android Studio or run `gradle :app:assembleDebug`.

## Limitations

Android exposes only cells reported by the modem. Neighboring cells may have incomplete identities, and other operators may not be visible. Refresh requests are rate-limited. Signal measurements do not predict throughput by themselves.

## Privacy

Cell measurements are processed locally. The application does not require internet access.
