# NicPixel

An Android cellular network monitor built with Java and Material Components. Inspect radio-reported cells and signal measurements without root or mobile data.

## Features

- Registered and neighboring cell information for GSM, WCDMA, LTE and NR, with limited CDMA and TD-SCDMA support.
- Live signal chart and manual refresh.
- Optional local measurement history.
- Light and dark themes.

## Build

Install JDK 17, Gradle 8.13 and Android SDK 36. Run:

```sh
gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Android 6.0 (API 23) or newer is required. GitHub Actions produces a debug APK.

## Permissions and limitations

Precise location permission and enabled location services are required by Android to access cell information. No internet permission is declared. Measurements depend on the modem and may be cached or incomplete. This is not an unrestricted operator scanner. Signal strength alone does not determine throughput.

History is opt-in, stored locally, and limited to 5,000 registered-cell samples. The live chart follows the first registered cell reported by the modem; it is not a per-SIM comparison.

See [architecture](docs/architecture.md) for implementation details.
