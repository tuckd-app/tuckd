-- =====================================================
-- TUCKD FREE-TIER LIMIT TRIGGERS v1.0
-- Supabase PostgreSQL
--
-- Run AFTER 004_rpcs.sql
--
-- Enforces Free vs Premium limits server-side so that
-- a modified open-source APK cannot bypass client-side
-- guards. Reads users.is_premium set by the Android
-- app after a successful Google Play purchase.
-- =====================================================

-- =====================================================
-- 1. check_item_limit
--
-- Blocks INSERT of a new clothing item when a Free-tier
-- user already has 50 active items in the wardrobe.
-- Premium users have no server-enforced item cap
-- (client enforces Int.MAX_VALUE = effectively unlimited).
-- =====================================================

CREATE OR REPLACE FUNCTION public.check_item_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user_id    UUID    := auth.uid();
    v_premium    BOOLEAN;
    v_item_count INTEGER;
BEGIN
    SELECT is_premium INTO v_premium
    FROM users
    WHERE id = v_user_id;

    -- Only enforce for Free-tier users
    IF NOT COALESCE(v_premium, FALSE) THEN
        SELECT COUNT(*) INTO v_item_count
        FROM clothing_items
        WHERE wardrobe_id = NEW.wardrobe_id
          AND is_archived  = FALSE;

        IF v_item_count >= 50 THEN
            RAISE EXCEPTION 'free_tier_item_limit'
                USING DETAIL = 'Free tier is limited to 50 active items per wardrobe. Upgrade to Premium for unlimited items.';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS enforce_item_limit ON public.clothing_items;
CREATE TRIGGER enforce_item_limit
    BEFORE INSERT ON public.clothing_items
    FOR EACH ROW EXECUTE FUNCTION public.check_item_limit();

-- =====================================================
-- 2. check_wardrobe_limit
--
-- Blocks creation of a second wardrobe for Free-tier
-- users (limit = 1 owned wardrobe).
-- Premium users can own up to 10 (enforced client-side
-- via UsageLimits.PREMIUM.maxWardrobes = 10).
-- =====================================================

CREATE OR REPLACE FUNCTION public.check_wardrobe_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user_id       UUID    := auth.uid();
    v_premium       BOOLEAN;
    v_wardrobe_count INTEGER;
BEGIN
    SELECT is_premium INTO v_premium
    FROM users
    WHERE id = v_user_id;

    IF NOT COALESCE(v_premium, FALSE) THEN
        SELECT COUNT(*) INTO v_wardrobe_count
        FROM wardrobes
        WHERE owner_id = v_user_id;

        IF v_wardrobe_count >= 1 THEN
            RAISE EXCEPTION 'free_tier_wardrobe_limit'
                USING DETAIL = 'Free tier is limited to 1 wardrobe. Upgrade to Premium for up to 10 wardrobes.';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS enforce_wardrobe_limit ON public.wardrobes;
CREATE TRIGGER enforce_wardrobe_limit
    BEFORE INSERT ON public.wardrobes
    FOR EACH ROW EXECUTE FUNCTION public.check_wardrobe_limit();

-- =====================================================
-- 3. check_photo_limit
--
-- Free tier: 1 photo per item.
-- Premium:   3 photos per item.
-- Position column (0-based) is UNIQUE per item, so a
-- duplicate position is already blocked by the schema
-- constraint; this trigger enforces the count cap.
-- =====================================================

CREATE OR REPLACE FUNCTION public.check_photo_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user_id    UUID    := auth.uid();
    v_premium    BOOLEAN;
    v_max_photos INTEGER;
    v_photo_count INTEGER;
BEGIN
    SELECT is_premium INTO v_premium
    FROM users
    WHERE id = v_user_id;

    v_max_photos := CASE WHEN COALESCE(v_premium, FALSE) THEN 3 ELSE 1 END;

    SELECT COUNT(*) INTO v_photo_count
    FROM item_photos
    WHERE item_id = NEW.item_id;

    IF v_photo_count >= v_max_photos THEN
        RAISE EXCEPTION 'photo_limit_exceeded'
            USING DETAIL = format(
                'Plan allows %s photo(s) per item. Upgrade to Premium for up to 3 photos.',
                v_max_photos
            );
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS enforce_photo_limit ON public.item_photos;
CREATE TRIGGER enforce_photo_limit
    BEFORE INSERT ON public.item_photos
    FOR EACH ROW EXECUTE FUNCTION public.check_photo_limit();
