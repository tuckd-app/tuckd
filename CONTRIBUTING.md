# Contributing to Tuckd

## Project Status

Tuckd is currently in active development (Phase 1: Supabase migration). The codebase in `main` is v2.0 built on Supabase.

## Building the Project

**Requirements:**
- Android Studio Ladybug (2024.2) or newer
- JDK 17+
- Android SDK (min API 24)

**Setup:**
1. Clone the repository
2. Copy `local.properties.example` to `local.properties` and fill in your credentials:
   - `SUPABASE_URL` — your Supabase project URL
   - `SUPABASE_ANON_KEY` — your Supabase anon key
   - `GOOGLE_WEB_CLIENT_ID` — Google OAuth Web Client ID
3. Open the project in Android Studio
4. Build and run on a device or emulator (API 24+)

## Database

The `database/` directory contains Supabase PostgreSQL migrations. Run them in the Supabase SQL Editor in order:
1. `001_schema.sql`
2. `002_rls_policies.sql`
3. `003_storage_policies.sql`

## Contributing

- **Bug reports:** Open a GitHub Issue with steps to reproduce
- **Feature requests:** Open a GitHub Issue with `[Feature]` prefix
- **Pull requests:** Please open an issue first to discuss the change

## Code Style

Kotlin official style guide. Format with `ktfmt` before submitting PRs.
