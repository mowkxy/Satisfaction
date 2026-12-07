package com.example.satisfaction.data

import android.net.Uri
import kotlinx.serialization.Serializable

enum class MediaType {
    VIDEO,
    IMAGE
}

enum class MediaFilter(val label: String) {
    ALL("Todo"),
    VIDEOS("Videos"),
    IMAGES("Fotos"),
    FAVORITES("Favoritos")
}

enum class SortOrder(val label: String) {
    SHUFFLE("Aleatorio"),
    DATE_DESC("Recientes"),
    NAME_ASC("A–Z"),
    SIZE_DESC("Mayor peso")
}

enum class AppTab(val label: String) {
    SHORTS("Shorts"),
    LIBRARY("Biblioteca"),
    VAULT("Bóveda")
}

@Serializable
enum class ShortsControlAction(val label: String) {
    FAVORITE("Me gusta"),
    FOLDER("Carpetas"),
    MUTE("Audio"),
    SPEED("Velocidad"),
    AUTO_ADVANCE("Bucle / Auto"),
    ASPECT_RATIO("Ajustar / Llenar"),
    SHUFFLE("Mezclar")
}

@Serializable
enum class RailSide(val label: String) {
    RIGHT("Derecha"),
    LEFT("Izquierda")
}

@Serializable
data class ShortsHudConfig(
    val enabledActions: List<ShortsControlAction> = ShortsControlAction.entries.toList(),
    val railSide: RailSide = RailSide.RIGHT,
    val showTopFilters: Boolean = true,
    val showMetadata: Boolean = true,
    val showScrubber: Boolean = true
)

@Serializable
data class VirtualFolder(
    val id: String,
    val name: String,
    val coverMediaId: String? = null,
    val itemIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class ImportProgress(
    val sourceLabel: String = "paquete",
    val filesImported: Int = 0,
    val filesSkipped: Int = 0,
    val bytesProcessed: Long = 0L,
    val totalBytes: Long = 0L,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (bytesProcessed.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class MediaItem(
    val id: String,
    val title: String,
    val fileName: String,
    val uri: Uri,
    val collection: String,
    val type: MediaType,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
) {
    val formattedSize: String
        get() = formatBytes(sizeBytes)
}

data class VaultStats(
    val totalCount: Int = 0,
    val videoCount: Int = 0,
    val imageCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val vaultPath: String = "",
    val linkedFolderName: String? = null,
    val hasNoMediaShield: Boolean = true
) {
    val formattedTotalSize: String
        get() = formatBytes(totalSizeBytes)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
