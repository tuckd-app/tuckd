# Tuckd

**Family inventory for clothes and home — add once, find always, everyone in sync.**

Tuckd is an open-source Android app for wardrobe and home inventory management with real-time family synchronization. Built offline-first on Supabase and Jetpack Compose, it lets every family member stay in sync across devices — even without a connection. Available as a free tier with a 7-day Premium reverse trial.

---

## Features

- **Inventory management** — add clothing and home items with up to 3 photos, tags, size, location, and notes
- **Archive & restore** — keep your wardrobe history without clutter
- **Search & filter** — find items instantly by type, size, location, tag, or free text
- **List and grid views** — browse your inventory your way
- **Real-time family sync** — changes appear across all family devices instantly via Supabase Realtime
- **Offline-first** — Room local cache keeps the app fully functional without a connection; syncs on reconnect
- **Family sharing** — invite family members via deep links; manage roles (owner / member)
- **Freemium model** — generous free tier with optional Premium upgrade
- **7-day Premium reverse trial** — new users start with full Premium access, no card required
- **Multilingual** — English, German, Spanish, French, Turkish
- **Material Design 3** — clean, adaptive UI built with Jetpack Compose

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose · Material Design 3 |
| Architecture | MVVM · Repository pattern · Hilt DI |
| Backend | Supabase (PostgreSQL · Auth · Storage · Realtime) |
| Local cache | Room Database (offline-first) |
| Authentication | Google Sign-In via Credential Manager |
| Monetization | Google Play Billing |
| Image loading | Coil |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 (Android 15) |

---

## Getting Started

### Prerequisites

- Android Studio Ladybug (2024.2) or newer
- JDK 17+
- Android SDK (API 24+)
- A [Supabase](https://supabase.com) project
- A Google OAuth Web Client ID (from [Google Cloud Console](https://console.cloud.google.com))

### Setup

1. **Clone the repository**

   ```bash
   git clone https://github.com/tuckd-app/tuckd.git
   cd tuckd
   ```

2. **Set up Supabase**

   Run the SQL migrations in your Supabase project SQL Editor in order — see the [Database](#database) section below.

3. **Configure credentials**

   Copy the credentials template and fill in your values:

   ```bash
   cp local.properties.example local.properties
   ```

   Edit `local.properties`:

   ```properties
   sdk.dir=/path/to/your/Android/sdk
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-anon-key
   GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
   ```

   > `local.properties` is gitignored and never committed.

4. **Build and run**

   Open the project in Android Studio and run on a device or emulator (API 24+).

---

## Database

The `database/` directory contains Supabase PostgreSQL migrations. Apply them in the Supabase SQL Editor in this order:

| File | Description |
|---|---|
| `001_schema.sql` | Tables, indexes, functions, triggers |
| `002_rls_policies.sql` | Row Level Security policies |
| `003_storage_policies.sql` | Storage bucket policies for photos |

Tables: `users`, `wardrobes`, `wardrobe_members`, `clothing_items`, `item_photos`, `invitations`.

---

## Architecture

Tuckd follows **MVVM + Repository** with **Hilt** for dependency injection.

```
UI Layer          →  Composable Screens + ViewModels
Repository Layer  →  Abstracts data sources (Supabase remote + Room local)
Data Layer        →  SupabaseClientProvider (remote), TuckdDatabase (local), Entities, DAOs
DI Layer          →  Hilt modules (DatabaseModule, RepositoryModule)
```

**Offline strategy:** Every write goes to Room first and syncs to Supabase in the background. Supabase Realtime pushes remote changes to the local cache. Conflict resolution uses last-write-wins (LWW) on `updated_at`.

---

## Pricing

| Tier | Price | Limits |
|---|---|---|
| Free | Free | 50 items · 1 wardrobe · 1 photo/item · local only |
| Premium | $2.99/mo or $19.99/yr | Unlimited items · 10 wardrobes · 3 photos/item · family sync |

New users receive a **7-day Premium reverse trial** — full access from day one, no payment required.

---

## Roadmap

| Phase | Focus | Status |
|---|---|---|
| Phase 1 | Supabase migration — auth, offline sync, real-time | 🔄 In progress |
| Phase 2 | Google Play Billing · freemium paywall | ⏳ Upcoming |
| Phase 3 | Legal & compliance — Privacy Policy, Terms of Service | ⏳ Upcoming |
| Phase 4 | Smart Scan (ML Kit) · PostHog analytics | ⏳ Upcoming |
| Phase 5 | Google Play launch | ⏳ Upcoming |

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for build instructions, setup guide, and contribution guidelines.

---

## License

[MIT](LICENSE) — © 2026 tuckd-app

---

*[gettuckd.app](https://gettuckd.app)*
