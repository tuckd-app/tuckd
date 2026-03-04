package app.tuckd.data.model

data class SyncDiagnostics(
    val lastSyncAt: String?,
    val pendingChanges: Int,
    val lastError: String?,
    val isOffline: Boolean
)
