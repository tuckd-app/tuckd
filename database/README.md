# Tuckd Database Migrations

Миграции для Supabase PostgreSQL.

## Порядок выполнения

Выполните SQL файлы в Supabase SQL Editor в следующем порядке:

1. **001_schema.sql** — Создание таблиц, индексов, функций, триггеров
2. **002_rls_policies.sql** — Row Level Security политики
3. **003_storage_policies.sql** — Storage bucket политики (ПОСЛЕ создания bucket)

## Предварительные шаги

### 1. Создать Supabase проект
- Зайти на [supabase.com](https://supabase.com)
- Создать новый проект
- Записать: URL, anon key, service role key

### 2. Настроить Google OAuth
В Supabase Dashboard:
1. Authentication → Providers → Google
2. Включить Google provider
3. Настроить OAuth credentials из Google Cloud Console:
   - Client ID
   - Client Secret
   - Authorized redirect URI: `https://<project>.supabase.co/auth/v1/callback`

### 3. Создать Storage bucket
В Supabase Dashboard:
1. Storage → New bucket
2. Name: `wardrobes`
3. Public: `false`
4. Затем применить `003_storage_policies.sql`

## Структура таблиц

```
users              — профили пользователей (extends auth.users)
wardrobes          — гардеробы (1 free, до 10 premium)
wardrobe_members   — участники гардероба (owner, admin, member)
clothing_items     — вещи (привязаны к гардеробу)
item_photos        — фотографии вещей (max 3 на вещь)
invitations        — коды приглашений (deep links)
```

## RLS Summary

| Таблица | SELECT | INSERT | UPDATE | DELETE |
|---------|--------|--------|--------|--------|
| users | свой профиль | свой профиль | свой профиль | — |
| wardrobes | член | owner | owner | owner |
| wardrobe_members | член | admin/owner | — | admin/owner |
| clothing_items | член | член | член | член |
| item_photos | член | член | — | член |
| invitations | член или активный код | admin/owner | admin/owner | admin/owner |

## Realtime

Все таблицы добавлены в `supabase_realtime` publication для real-time подписок.

## Тестирование RLS

После применения миграций, протестируйте RLS:

```sql
-- Тест от имени пользователя (в SQL Editor с RLS)
-- Должен вернуть только гардеробы текущего пользователя
SELECT * FROM wardrobes;

-- Тест функции проверки членства
SELECT is_wardrobe_member('wardrobe-uuid-here', auth.uid());
```

## Версии

- **v1.0** (2026-02-23) — Initial schema for Tuckd MVP
