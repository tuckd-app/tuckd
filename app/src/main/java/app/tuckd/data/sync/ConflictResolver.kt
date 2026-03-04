package app.tuckd.data.sync

import app.tuckd.data.local.entities.ClothingItemEntity

/**
 * Last-Write-Wins (LWW) conflict resolver based on [ClothingItemEntity.updatedAt] (DEC-007).
 *
 * ISO-8601 timestamps compare lexicographically, so simple string comparison is correct.
 */
object ConflictResolver {

    /** Returns the entity with the newer [ClothingItemEntity.updatedAt]. */
    fun resolveItem(local: ClothingItemEntity, remote: ClothingItemEntity): ClothingItemEntity =
        if (local.updatedAt >= remote.updatedAt) local else remote

    /**
     * Merges local and remote item lists using LWW per item.
     *
     * - Items only in local (created offline) → kept
     * - Items only in remote → kept
     * - Items in both → winner by [resolveItem]
     */
    fun mergeItems(
        local: List<ClothingItemEntity>,
        remote: List<ClothingItemEntity>
    ): List<ClothingItemEntity> {
        val localMap = local.associateBy { it.id }
        val remoteMap = remote.associateBy { it.id }
        val allIds = localMap.keys union remoteMap.keys
        return allIds.map { id ->
            val l = localMap[id]
            val r = remoteMap[id]
            when {
                l != null && r != null -> resolveItem(l, r)
                l != null -> l
                else -> r!!
            }
        }
    }
}
