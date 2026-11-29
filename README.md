# zrok for Android

An Android client for [zrok](https://github.com/openziti/zrok): share local
services, files and tunnels from your phone over the
[OpenZiti](https://openziti.io) zero-trust overlay. Built as a clean-room
Kotlin implementation on top of
[zrok-kotlin-sdk](https://github.com/aldan9610/zrok-kotlin-sdk).

**Download the latest APK from [Releases](https://github.com/aldan9610/zrok-android/releases/latest).**

**Download the latest APK from [Releases](https://github.com/aldan9610/zrok-android/releases/latest).**

## Features

- **Environment management** - enable and disable this device as a zrok
  environment (`zrok enable` / `zrok disable`), with the OpenZiti identity
  kept in encrypted storage by the SDK.
- **Shares** - create public and private shares with all six zrok backend
  modes (`zrok share`): `proxy`, `web`, `tcpTunnel`, `udpTunnel`, `socks`
  and `drive`.
- **Access** - connect to other users' private shares (`zrok access
  private`) from your device.
- **Background tunnels** - the SDK's foreground service (started through
  `TunnelController`) keeps the active data-plane tunnel alive while you
  use other apps, with automatic reconnection on network changes.
- **Jetpack Compose UI** - Material 3, dark theme, single-activity
  navigation.

## Architecture (clean room, mirrors the zrok CLI)

| zrok (Go)                | This app                                  |
| ------------------------ | ----------------------------------------- |
| `cmd/zrok` (CLI)         | Compose UI screens + ViewModels           |
| `sdk/golang` (env, share)| `data/ZrokRepository` + `data/SdkBridge`  |
| agent (background)       | `service/TunnelController` -> SDK service |
| environment metadata     | `data/ShareRegistry` (SharedPreferences)  |
| API client (REST)        | zrok-kotlin-sdk `zrok-api` (JitPack)      |

The zrok project is Apache-2.0 licensed software by NetFoundry; this app is
an independent implementation that talks to the same zrok controller API.
No code was copied - see [NOTICE](NOTICE.md).

## Getting started

1. Open the project in **Android Studio** (Koala or newer, JDK 17).
2. Let Gradle sync - the SDK is pulled from JitPack automatically.
3. Run the `app` configuration on a device or emulator (minSdk 26).
4. In the app: **Environment** tab -> paste your account token from the
   zrok dashboard -> *Enable environment*.
5. **Shares** tab -> *New share* -> pick a mode and target.
6. Tunnels keep running thanks to the foreground service; use the
   notification's *Stop all* action to tear everything down.

To build from the command line:

```bash
./gradlew assembleDebug
```

## Backend modes

| Mode        | Target example           | Notes                                   |
| ----------- | ------------------------ | --------------------------------------- |
| `proxy`     | `https://example.com`    | Public URL that proxies the target      |
| `web`       | local directory          | Serves files over HTTP                  |
| `tcpTunnel` | `127.0.0.1:8080`         | Raw TCP forwarding (public or private)  |
| `udpTunnel` | `127.0.0.1:5353`         | UDP forwarding with length-prefix frame |
| `socks`     | -                        | SOCKS5 proxy endpoint                   |
| `drive`     | local directory          | WebDAV file share                       |

## Project layout

```
app/src/main/java/io/zrok/android/
├── ZrokApp.kt                 # Application: repository bootstrap
├── MainActivity.kt            # Single activity, Compose host
├── data/
│   ├── model/                 # ShareMode, BackendMode, records
│   ├── ShareRegistry.kt       # Local persistence of env + shares
│   ├── SdkBridge.kt           # Single funnel for all SDK calls (generated)
│   ├── SdkShapes.kt           # Tolerant reflective model readers
│   └── ZrokRepository.kt      # enable / share / access operations
├── service/
│   └── TunnelController.kt    # Drives the SDK foreground tunnel service
├── ui/
│   ├── theme/                 # Material 3 dark/light theme
│   ├── components/            # Shared composables
│   └── screens/               # Environment, Shares, Create, Access, Settings
└── util/                      # ServiceLocator, host:port helpers
```

## Status

v0.1.0 - the core workflows (enable, share, access, background hosting) are
implemented. The SDK foreground service hosts one active tunnel at a time;
starting a new share or access replaces the running one. Custom API
endpoints beyond the public zrok.io service depend on what the SDK
exposes; the Settings tab stores the value for the enabled environment.

## Acknowledgements

- [zrok](https://github.com/openziti/zrok) and
  [OpenZiti](https://github.com/openziti) - NetFoundry, Apache-2.0.
- [zrok-kotlin-sdk](https://github.com/aldan9610/zrok-kotlin-sdk) -
  aldan9610, Apache-2.0.

## License

Apache License 2.0 - see [LICENSE](LICENSE).
