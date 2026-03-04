-- =====================================================
-- TUCKD SERVER-SIDE FUNCTIONS (RPCs) v1.0
-- Supabase PostgreSQL
--
-- Run AFTER 002_rls_policies.sql
--
-- These functions use SECURITY DEFINER so they execute
-- with elevated privileges while being callable by
-- authenticated users via postgrest.rpc().
-- =====================================================

-- =====================================================
-- 1. accept_invite
--
-- Atomically accepts a family wardrobe invitation.
-- Called by InviteRepositoryImpl.acceptInvitation().
--
-- Parameters:
--   invite_code TEXT  — 8-char invite code from deep link
--
-- Returns:
--   UUID  — the wardrobe_id the user just joined
--
-- Raises EXCEPTION on:
--   - Not authenticated
--   - Invitation not found
--   - Invitation inactive, expired, or exhausted
-- =====================================================

CREATE OR REPLACE FUNCTION public.accept_invite(invite_code TEXT)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_invite      invitations%ROWTYPE;
    v_user_id     UUID := auth.uid();
    v_wardrobe_id UUID;
BEGIN
    -- Auth check
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Not authenticated';
    END IF;

    -- Fetch + lock the invitation row to prevent race conditions
    SELECT * INTO v_invite
    FROM invitations
    WHERE code = invite_code
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Invitation not found';
    END IF;

    -- Validate state
    IF NOT v_invite.is_active THEN
        RAISE EXCEPTION 'Invitation is no longer active';
    END IF;

    IF v_invite.expires_at IS NOT NULL AND v_invite.expires_at < NOW() THEN
        RAISE EXCEPTION 'Invitation has expired';
    END IF;

    IF v_invite.uses_count >= v_invite.max_uses THEN
        RAISE EXCEPTION 'Invitation has reached maximum uses';
    END IF;

    v_wardrobe_id := v_invite.wardrobe_id;

    -- Add user as wardrobe member; idempotent — silently ignore if already a member
    INSERT INTO wardrobe_members (wardrobe_id, user_id, role)
    VALUES (v_wardrobe_id, v_user_id, v_invite.role)
    ON CONFLICT (wardrobe_id, user_id) DO NOTHING;

    -- Increment uses_count; deactivate invitation if max_uses reached
    UPDATE invitations
    SET
        uses_count = uses_count + 1,
        is_active  = CASE
                         WHEN uses_count + 1 >= max_uses THEN FALSE
                         ELSE is_active
                     END
    WHERE id = v_invite.id;

    RETURN v_wardrobe_id;
END;
$$;

-- Grant execute to authenticated users
GRANT EXECUTE ON FUNCTION public.accept_invite(TEXT) TO authenticated;


-- =====================================================
-- 2. delete_user_account
--
-- Permanently deletes the calling user's account and
-- all associated data.
-- Called by SessionRepositoryImpl.deleteAccount().
--
-- Deletion order avoids FK constraint violations:
--   1. item_photos (uploaded_by FK)
--   2. clothing_items (created_by FK, shared wardrobes)
--   3. auth.users (cascades → public.users → wardrobes
--      → wardrobe_members → remaining clothing_items)
-- =====================================================

CREATE OR REPLACE FUNCTION public.delete_user_account()
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth
AS $$
DECLARE
    v_user_id UUID := auth.uid();
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Not authenticated';
    END IF;

    -- Remove photos uploaded by this user (FK constraint — no CASCADE on uploaded_by)
    DELETE FROM item_photos WHERE uploaded_by = v_user_id;

    -- Remove items created by this user in any wardrobe
    -- (items in owned wardrobes will also cascade when the wardrobe is deleted below)
    DELETE FROM clothing_items WHERE created_by = v_user_id;

    -- Delete auth user — cascades through:
    --   auth.users → public.users → wardrobes (owner_id CASCADE)
    --             → wardrobe_members (user_id CASCADE)
    --             → clothing_items remaining in owned wardrobes (wardrobe_id CASCADE)
    DELETE FROM auth.users WHERE id = v_user_id;
END;
$$;

-- Grant execute to authenticated users
GRANT EXECUTE ON FUNCTION public.delete_user_account() TO authenticated;
