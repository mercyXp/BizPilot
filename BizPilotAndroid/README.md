# BizPilot Android (Offline-First)

Offline-first Android companion for [BizPilot](https://github.com/mercyXp/BizPilot).

Built with:
- **Kotlin + Jetpack Compose**
- **Supabase** (Auth + Postgres)
- **Room** (local offline database)
- **Hilt** (dependency injection)
- **WorkManager** (background sync)
- Google Sign-In support (when online)

## Features (Current)

- Email + Password authentication via Supabase
- Google Sign-In ready (needs Google Cloud setup)
- Offline product catalogue
- Offline stock movements & balances
- Offline sales recording
- Automatic sync when back online (foundation in place)

## Setup

### 1. Supabase

1. Create a project at [supabase.com](https://supabase.com)
2. Run the SQL schema I provided earlier in the SQL Editor
3. Enable **Email** and **Google** providers under Authentication → Providers
4. Copy your **Project URL** and **anon/public key**

### 2. Local configuration

Create `local.properties` in the project root (or edit the existing one):

```properties
sdk.dir=/path/to/Android/sdk
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

### 3. Open in Android Studio

1. Open Android Studio → Open the `BizPilotAndroid` folder
2. Let Gradle sync
3. Run on an emulator or device (API 26+)

## Project Structure

```
app/src/main/java/com/bizpilot/android/
├── data/
│   ├── local/          # Room entities, DAOs, Database
│   ├── remote/         # Supabase client
│   ├── repository/     # (to be expanded)
│   └── sync/           # Offline → online sync workers
├── di/                 # Hilt modules
├── domain/             # Domain models (future)
├── ui/
│   ├── auth/           # Login / Sign up
│   ├── home/           # Dashboard
│   ├── inventory/      # Products & stock
│   ├── sales/          # Sales records
│   └── theme/
└── util/
```

## Offline Strategy

1. All writes go to **Room** first (instant UI feedback)
2. Rows are marked `isSynced = false`
3. A sync worker pushes pending changes to Supabase when network is available
4. Stock movements are append-only for audit safety

## Next Steps You Can Take

- Implement full stock adjustment screen
- Complete Google Sign-In with Credential Manager
- Add organization selection / multi-tenancy UI
- Build the sync worker that pushes `isSynced = false` records
- Add barcode scanning
- Pull latest data from Supabase on login / pull-to-refresh

## License

Same as the main BizPilot repository.
