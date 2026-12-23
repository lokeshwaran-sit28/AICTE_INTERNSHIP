# Smart Waste Management — Android App

An Android application (Java) for monitoring smart waste bins in real time, tracking fill levels, viewing bin locations on a map, managing overflow alerts, and analyzing historical waste trends.

## Features

- **Dashboard**: Overview of live smart bin metrics and fill-level status.
- **Bins**: List view of connected bins with live fill level, distance, and status updates.
- **Map**: Interactive OpenStreetMap view (via `osmdroid`, no API key required) showing bin locations and route visualization.
- **Alerts**: Active and resolved overflow alerts (fill ≥ 80%) with local push notification support on Android 13+ and escalation/resolution events via Socket.IO.
- **Analytics**: Fill-level history charts powered by `MPAndroidChart`.
- **Settings & Offline Mode**: Configurable API Base URL, push alert toggle, and an **Offline Mock Mode** (`MockApiService`) for running and demoing the app without a backend server.
- **Real-time Updates**: REST integration via Retrofit + Gson and live event updates via Socket.IO (`bin-update`, `alert`, `alert-history`, `alert-escalated`, `alert-resolved`).

## Tech Stack

- **Language**: Java (compile/target compatibility: Java 8)
- **Android SDK**: `minSdk 24`, `compileSdk 34`, `targetSdk 34`
- **Architecture**: Repository + ViewModel/LiveData (`data/model`, `data/remote`, `data/repository`, `ui/*`, `utils`)
- **UI**: Material Components 3, ConstraintLayout, Navigation Component, SwipeRefreshLayout
- **Networking**: Retrofit 2.9.0, Gson converter, Socket.IO Client 2.1.0
- **Maps & Charts**: osmdroid 6.1.18, MPAndroidChart v3.1.0

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/smartwaste/
│   ├── data/
│   │   ├── model/         # Bin, Alert, BinHistory, DashboardStats, User, WeeklyWasteData
│   │   ├── remote/        # ApiClient, ApiService, MockApiService, MockCall, SocketIOManager
│   │   └── repository/    # WasteRepository
│   ├── ui/
│   │   ├── splash/        # SplashActivity
│   │   ├── login/         # LoginActivity
│   │   ├── main/          # MainActivity (bottom nav host)
│   │   ├── dashboard/     # DashboardFragment & ViewModel
│   │   ├── bin/           # BinFragment, BinAdapter & ViewModel
│   │   ├── map/           # MapFragment (OpenStreetMap)
│   │   ├── alert/         # AlertFragment, AlertAdapter & ViewModel
│   │   ├── analytics/     # AnalyticsFragment
│   │   ├── settings/      # SettingsFragment
│   │   └── profile/       # ProfileFragment
│   └── utils/             # NetworkErrorHandler, NotificationHelper
└── res/                   # Layouts, drawables, menus, navigation graph, values, xml
```

## Getting Started

1. Open this folder in **Android Studio**.
2. Wait for Gradle sync to finish (requires Android SDK 34).
3. Run the app on an emulator or physical Android device (API 24+).

### Demo Credentials (Prototype Login Bypass)

For prototype testing and offline demos, `LoginActivity` includes fallback demo credentials:

| Role | Email | Password |
|---|---|---|
| Supervisor | `admin@smartwaste.com` | `admin123` |
| Collector | `collector@smartwaste.com` | `collector123` |

### Configuring the Backend URL

1. Open **Settings** inside the app.
2. Update **API Base URL** to your running backend server URL (for example, `http://10.0.2.2:5000` on an Android emulator), or enable **Simulation / Offline Mock Mode** to use built-in sample data.
3. Tap **Save** to reconnect Retrofit and Socket.IO.

> **Note:** The default URL hardcoded in the prototype points to a temporary Cloudflare Tunnel and may be inactive. Change it in Settings or enable Offline Mock Mode before testing. `android:usesCleartextTraffic="true"` is enabled for local HTTP development.

## Expected Backend Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/login` | User login (falls back to local demo bypass if unavailable) |
| `GET` | `/api/bins` | Fetch current bin states |
| `GET` | `/api/alerts` | Fetch active/resolved alerts |
| `GET` | `/api/history/:binId?limit=100` | Fetch historical readings for a bin |
| `GET` | `/stats/:binId?hours=24` | Fetch bin fill-rate statistics |
| `POST` | `/update` | Submit sensor telemetry update |
