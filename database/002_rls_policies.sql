-- =====================================================
-- TUCKD ROW LEVEL SECURITY (RLS) POLICIES v1.1
-- Supabase PostgreSQL
--
-- Run AFTER 001_schema.sql
-- =====================================================

-- Enable RLS on all tables
ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.wardrobes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.wardrobe_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clothing_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.item_photos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invitations ENABLE ROW LEVEL SECURITY;

-- =====================================================
-- 1. USERS POLICIES
-- Пользователь видит и редактирует только свой профиль
-- =====================================================

DROP POLICY IF EXISTS "Users can view own profile" ON public.users;
CREATE POLICY "Users can view own profile"
    ON public.users FOR SELECT
    USING ((SELECT auth.uid()) = id);

DROP POLICY IF EXISTS "Users can update own profile" ON public.users;
CREATE POLICY "Users can update own profile"
    ON public.users FOR UPDATE
    USING ((SELECT auth.uid()) = id)
    WITH CHECK ((SELECT auth.uid()) = id);

DROP POLICY IF EXISTS "Users can insert own profile" ON public.users;
CREATE POLICY "Users can insert own profile"
    ON public.users FOR INSERT
    WITH CHECK ((SELECT auth.uid()) = id);

-- =====================================================
-- 2. WARDROBES POLICIES
-- Пользователь видит гардеробы, в которых он член
-- Owner может редактировать/удалять
-- =====================================================

DROP POLICY IF EXISTS "Users can view wardrobes they belong to" ON public.wardrobes;
CREATE POLICY "Users can view wardrobes they belong to"
    ON public.wardrobes FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = id AND wm.user_id = (SELECT auth.uid())
        )
    );

DROP POLICY IF EXISTS "Users can create wardrobes" ON public.wardrobes;
CREATE POLICY "Users can create wardrobes"
    ON public.wardrobes FOR INSERT
    WITH CHECK ((SELECT auth.uid()) = owner_id);

DROP POLICY IF EXISTS "Owners can update their wardrobes" ON public.wardrobes;
CREATE POLICY "Owners can update their wardrobes"
    ON public.wardrobes FOR UPDATE
    USING ((SELECT auth.uid()) = owner_id)
    WITH CHECK ((SELECT auth.uid()) = owner_id);

DROP POLICY IF EXISTS "Owners can delete their wardrobes" ON public.wardrobes;
CREATE POLICY "Owners can delete their wardrobes"
    ON public.wardrobes FOR DELETE
    USING ((SELECT auth.uid()) = owner_id);

-- =====================================================
-- 3. WARDROBE_MEMBERS POLICIES
-- Пользователь видит членов гардеробов, в которых он состоит
-- Owner/Admin может добавлять/удалять членов
-- =====================================================

DROP POLICY IF EXISTS "Users can view members of their wardrobes" ON public.wardrobe_members;
CREATE POLICY "Users can view members of their wardrobes"
    ON public.wardrobe_members FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm2
            WHERE wm2.wardrobe_id = wardrobe_id AND wm2.user_id = (SELECT auth.uid())
        )
    );

DROP POLICY IF EXISTS "Admins can add members" ON public.wardrobe_members;
CREATE POLICY "Admins can add members"
    ON public.wardrobe_members FOR INSERT
    WITH CHECK (
        -- Owner/Admin гардероба может добавлять членов
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id
            AND wm.user_id = (SELECT auth.uid())
            AND wm.role IN ('owner', 'admin')
        )
        -- Или пользователь добавляет себя (через invitation - проверяется в app)
        OR (SELECT auth.uid()) = user_id
    );

DROP POLICY IF EXISTS "Owners and admins can remove members" ON public.wardrobe_members;
CREATE POLICY "Owners and admins can remove members"
    ON public.wardrobe_members FOR DELETE
    USING (
        -- Owner/Admin может удалять
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id
            AND wm.user_id = (SELECT auth.uid())
            AND wm.role IN ('owner', 'admin')
        )
        -- Или пользователь удаляет себя (выход из гардероба)
        OR (SELECT auth.uid()) = user_id
    );

-- =====================================================
-- 4. CLOTHING_ITEMS POLICIES
-- Все члены гардероба могут видеть и редактировать вещи
-- =====================================================

DROP POLICY IF EXISTS "Members can view items in their wardrobes" ON public.clothing_items;
CREATE POLICY "Members can view items in their wardrobes"
    ON public.clothing_items FOR SELECT
    USING (is_wardrobe_member(wardrobe_id, (SELECT auth.uid())));

DROP POLICY IF EXISTS "Members can insert items" ON public.clothing_items;
CREATE POLICY "Members can insert items"
    ON public.clothing_items FOR INSERT
    WITH CHECK (
        is_wardrobe_member(wardrobe_id, (SELECT auth.uid()))
        AND (SELECT auth.uid()) = created_by
    );

DROP POLICY IF EXISTS "Members can update items" ON public.clothing_items;
CREATE POLICY "Members can update items"
    ON public.clothing_items FOR UPDATE
    USING (is_wardrobe_member(wardrobe_id, (SELECT auth.uid())))
    WITH CHECK (is_wardrobe_member(wardrobe_id, (SELECT auth.uid())));

DROP POLICY IF EXISTS "Members can delete items" ON public.clothing_items;
CREATE POLICY "Members can delete items"
    ON public.clothing_items FOR DELETE
    USING (is_wardrobe_member(wardrobe_id, (SELECT auth.uid())));

-- =====================================================
-- 5. ITEM_PHOTOS POLICIES
-- Члены гардероба могут управлять фото своих вещей
-- =====================================================

DROP POLICY IF EXISTS "Members can view photos" ON public.item_photos;
CREATE POLICY "Members can view photos"
    ON public.item_photos FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM public.clothing_items ci
            WHERE ci.id = item_id
            AND is_wardrobe_member(ci.wardrobe_id, (SELECT auth.uid()))
        )
    );

DROP POLICY IF EXISTS "Members can upload photos" ON public.item_photos;
CREATE POLICY "Members can upload photos"
    ON public.item_photos FOR INSERT
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.clothing_items ci
            WHERE ci.id = item_id
            AND is_wardrobe_member(ci.wardrobe_id, (SELECT auth.uid()))
        )
        AND (SELECT auth.uid()) = uploaded_by
    );

DROP POLICY IF EXISTS "Members can delete photos" ON public.item_photos;
CREATE POLICY "Members can delete photos"
    ON public.item_photos FOR DELETE
    USING (
        EXISTS (
            SELECT 1 FROM public.clothing_items ci
            WHERE ci.id = item_id
            AND is_wardrobe_member(ci.wardrobe_id, (SELECT auth.uid()))
        )
    );

-- =====================================================
-- 6. INVITATIONS POLICIES
-- Owner/Admin создаёт приглашения
-- Любой может проверить активный код (для join)
-- =====================================================

DROP POLICY IF EXISTS "Anyone can view active invitations by code" ON public.invitations;
CREATE POLICY "Anyone can view active invitations by code"
    ON public.invitations FOR SELECT
    USING (
        -- Члены гардероба видят все приглашения
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id AND wm.user_id = (SELECT auth.uid())
        )
        -- Или это активное приглашение (для проверки кода при join)
        OR (is_active = TRUE AND expires_at > NOW() AND uses_count < max_uses)
    );

DROP POLICY IF EXISTS "Admins can create invitations" ON public.invitations;
CREATE POLICY "Admins can create invitations"
    ON public.invitations FOR INSERT
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id
            AND wm.user_id = (SELECT auth.uid())
            AND wm.role IN ('owner', 'admin')
        )
        AND (SELECT auth.uid()) = created_by
    );

DROP POLICY IF EXISTS "Admins can update invitations" ON public.invitations;
CREATE POLICY "Admins can update invitations"
    ON public.invitations FOR UPDATE
    USING (
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id
            AND wm.user_id = (SELECT auth.uid())
            AND wm.role IN ('owner', 'admin')
        )
    );

DROP POLICY IF EXISTS "Admins can delete invitations" ON public.invitations;
CREATE POLICY "Admins can delete invitations"
    ON public.invitations FOR DELETE
    USING (
        EXISTS (
            SELECT 1 FROM public.wardrobe_members wm
            WHERE wm.wardrobe_id = wardrobe_id
            AND wm.user_id = (SELECT auth.uid())
            AND wm.role IN ('owner', 'admin')
        )
    );
