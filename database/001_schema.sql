-- =====================================================
-- TUCKD DATABASE SCHEMA v1.0
-- Supabase PostgreSQL
--
-- Run this migration in Supabase SQL Editor
-- =====================================================

-- =====================================================
-- TABLES
-- =====================================================

-- 1. USERS (профили пользователей)
-- Расширение auth.users
CREATE TABLE IF NOT EXISTS public.users (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT,
    display_name TEXT,
    avatar_url TEXT,
    is_premium BOOLEAN DEFAULT FALSE,
    premium_expires_at TIMESTAMPTZ,
    items_count INTEGER DEFAULT 0,  -- для проверки лимита free tier
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. WARDROBES (гардеробы)
CREATE TABLE IF NOT EXISTS public.wardrobes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    description TEXT,
    owner_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    icon TEXT DEFAULT '👔',  -- emoji или icon name
    is_default BOOLEAN DEFAULT FALSE,
    items_count INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. WARDROBE_MEMBERS (участники гардероба)
CREATE TABLE IF NOT EXISTS public.wardrobe_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wardrobe_id UUID NOT NULL REFERENCES public.wardrobes(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'member')),
    joined_at TIMESTAMPTZ DEFAULT NOW(),

    UNIQUE(wardrobe_id, user_id)
);

-- 4. CLOTHING_ITEMS (вещи)
CREATE TABLE IF NOT EXISTS public.clothing_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wardrobe_id UUID NOT NULL REFERENCES public.wardrobes(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES public.users(id),

    -- Core fields (из Majordomo)
    name TEXT NOT NULL,
    item_type TEXT NOT NULL,  -- 'верхняя одежда', 'футболки', etc.
    size TEXT,
    location TEXT,  -- 'шкаф', 'гараж', 'дача'
    tags TEXT[],
    notes TEXT,

    -- Extended fields
    season TEXT,  -- 'зима', 'лето', 'демисезон', 'всесезон'
    color TEXT,
    brand TEXT,

    -- Status
    is_archived BOOLEAN DEFAULT FALSE,
    archived_at TIMESTAMPTZ,

    -- Timestamps (для LWW conflict resolution)
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 5. ITEM_PHOTOS (фотографии вещей)
CREATE TABLE IF NOT EXISTS public.item_photos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES public.clothing_items(id) ON DELETE CASCADE,
    storage_path TEXT NOT NULL,  -- 'wardrobes/{wardrobe_id}/photos/{item_id}_{index}.jpg'
    url TEXT,  -- signed URL (кэшируется)
    position INTEGER NOT NULL DEFAULT 0,  -- 0, 1, 2 (max 3 фото)
    uploaded_by UUID NOT NULL REFERENCES public.users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),

    UNIQUE(item_id, position)
);

-- 6. INVITATIONS (приглашения в гардероб)
CREATE TABLE IF NOT EXISTS public.invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wardrobe_id UUID NOT NULL REFERENCES public.wardrobes(id) ON DELETE CASCADE,
    code TEXT NOT NULL UNIQUE,  -- 8-символьный код для deep link
    created_by UUID NOT NULL REFERENCES public.users(id),
    role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('admin', 'member')),
    expires_at TIMESTAMPTZ NOT NULL,
    max_uses INTEGER DEFAULT 1,
    uses_count INTEGER DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- =====================================================
-- INDEXES
-- =====================================================

CREATE INDEX IF NOT EXISTS idx_wardrobes_owner ON public.wardrobes(owner_id);
CREATE INDEX IF NOT EXISTS idx_wardrobe_members_user ON public.wardrobe_members(user_id);
CREATE INDEX IF NOT EXISTS idx_wardrobe_members_wardrobe ON public.wardrobe_members(wardrobe_id);
CREATE INDEX IF NOT EXISTS idx_clothing_items_wardrobe ON public.clothing_items(wardrobe_id);
CREATE INDEX IF NOT EXISTS idx_clothing_items_archived ON public.clothing_items(wardrobe_id, is_archived);
CREATE INDEX IF NOT EXISTS idx_item_photos_item ON public.item_photos(item_id);
CREATE INDEX IF NOT EXISTS idx_invitations_code ON public.invitations(code) WHERE is_active = TRUE;

-- =====================================================
-- FUNCTIONS
-- =====================================================

-- Auto-update updated_at
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Проверка, является ли пользователь членом гардероба
CREATE OR REPLACE FUNCTION is_wardrobe_member(wardrobe_uuid UUID, user_uuid UUID)
RETURNS BOOLEAN AS $$
BEGIN
    RETURN EXISTS (
        SELECT 1 FROM public.wardrobe_members
        WHERE wardrobe_id = wardrobe_uuid AND user_id = user_uuid
    );
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Генерация кода приглашения (без O, 0, I, 1 для читаемости)
CREATE OR REPLACE FUNCTION generate_invite_code()
RETURNS TEXT AS $$
DECLARE
    chars TEXT := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    code TEXT := '';
    i INTEGER;
BEGIN
    FOR i IN 1..8 LOOP
        code := code || substr(chars, floor(random() * length(chars) + 1)::int, 1);
    END LOOP;
    RETURN code;
END;
$$ LANGUAGE plpgsql;

-- =====================================================
-- TRIGGERS
-- =====================================================

-- Auto-update updated_at triggers
DROP TRIGGER IF EXISTS update_users_updated_at ON public.users;
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON public.users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

DROP TRIGGER IF EXISTS update_wardrobes_updated_at ON public.wardrobes;
CREATE TRIGGER update_wardrobes_updated_at
    BEFORE UPDATE ON public.wardrobes
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

DROP TRIGGER IF EXISTS update_clothing_items_updated_at ON public.clothing_items;
CREATE TRIGGER update_clothing_items_updated_at
    BEFORE UPDATE ON public.clothing_items
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Auto-add owner as wardrobe member
CREATE OR REPLACE FUNCTION add_owner_as_member()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO public.wardrobe_members (wardrobe_id, user_id, role)
    VALUES (NEW.id, NEW.owner_id, 'owner');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS add_wardrobe_owner_member ON public.wardrobes;
CREATE TRIGGER add_wardrobe_owner_member
    AFTER INSERT ON public.wardrobes
    FOR EACH ROW EXECUTE FUNCTION add_owner_as_member();

-- Auto-create user profile after signup
CREATE OR REPLACE FUNCTION handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO public.users (id, email, display_name, avatar_url)
    VALUES (
        NEW.id,
        NEW.email,
        COALESCE(NEW.raw_user_meta_data->>'name', NEW.email),
        NEW.raw_user_meta_data->>'avatar_url'
    );
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION handle_new_user();

-- =====================================================
-- ENABLE REALTIME
-- =====================================================

-- Enable realtime for all tables
ALTER PUBLICATION supabase_realtime ADD TABLE public.users;
ALTER PUBLICATION supabase_realtime ADD TABLE public.wardrobes;
ALTER PUBLICATION supabase_realtime ADD TABLE public.wardrobe_members;
ALTER PUBLICATION supabase_realtime ADD TABLE public.clothing_items;
ALTER PUBLICATION supabase_realtime ADD TABLE public.item_photos;
ALTER PUBLICATION supabase_realtime ADD TABLE public.invitations;
