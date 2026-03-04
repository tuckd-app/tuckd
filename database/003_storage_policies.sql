-- =====================================================
-- TUCKD STORAGE POLICIES v1.0
-- Supabase Storage
--
-- ВАЖНО: Сначала создайте bucket 'wardrobes' в Supabase Dashboard:
-- Storage -> New bucket -> Name: "wardrobes" -> Public: false
-- =====================================================

-- =====================================================
-- STORAGE BUCKET: wardrobes
-- Path structure: {wardrobe_id}/photos/{item_id}_{index}.jpg
-- =====================================================

-- SELECT: члены гардероба могут скачивать фото
DROP POLICY IF EXISTS "Members can download photos" ON storage.objects;
CREATE POLICY "Members can download photos"
    ON storage.objects FOR SELECT
    USING (
        bucket_id = 'wardrobes'
        AND is_wardrobe_member(
            (string_to_array(name, '/'))[1]::uuid,  -- wardrobe_id из пути
            auth.uid()
        )
    );

-- INSERT: члены гардероба могут загружать фото
DROP POLICY IF EXISTS "Members can upload photos" ON storage.objects;
CREATE POLICY "Members can upload photos"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id = 'wardrobes'
        AND is_wardrobe_member(
            (string_to_array(name, '/'))[1]::uuid,
            auth.uid()
        )
    );

-- UPDATE: члены гардероба могут обновлять фото
DROP POLICY IF EXISTS "Members can update photos" ON storage.objects;
CREATE POLICY "Members can update photos"
    ON storage.objects FOR UPDATE
    USING (
        bucket_id = 'wardrobes'
        AND is_wardrobe_member(
            (string_to_array(name, '/'))[1]::uuid,
            auth.uid()
        )
    );

-- DELETE: члены гардероба могут удалять фото
DROP POLICY IF EXISTS "Members can delete photos" ON storage.objects;
CREATE POLICY "Members can delete photos"
    ON storage.objects FOR DELETE
    USING (
        bucket_id = 'wardrobes'
        AND is_wardrobe_member(
            (string_to_array(name, '/'))[1]::uuid,
            auth.uid()
        )
    );

-- =====================================================
-- NOTES
-- =====================================================
--
-- Пример пути файла:
--   wardrobes/550e8400-e29b-41d4-a716-446655440000/photos/item123_0.jpg
--   │         │                                    │      │       │
--   │         │                                    │      │       └─ position (0,1,2)
--   │         │                                    │      └─ item_id
--   │         │                                    └─ папка photos
--   │         └─ wardrobe_id (UUID)
--   └─ bucket name
--
-- Для загрузки с Android используйте:
--   val path = "${wardrobeId}/photos/${itemId}_${position}.jpg"
--   supabase.storage.from("wardrobes").upload(path, bytes)
--
-- Для получения signed URL:
--   supabase.storage.from("wardrobes").createSignedUrl(path, 3600)
--
