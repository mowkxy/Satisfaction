package com.example.satisfaction.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ImportSummary(
    val imported: Int,
    val skippedDuplicates: Int
)

private data class FileSignature(
    val fileNameLower: String,
    val sizeBytes: Long
)

class VaultRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val PREFS_NAME = "satisfaction_vault_prefs"
        private const val KEY_FAVORITES = "favorites_ids"
        private const val KEY_VIRTUAL_FOLDERS = "virtual_folders_json"
        private const val KEY_HUD_CONFIG = "shorts_hud_config_json"
        private const val KEY_LINKED_URI = "linked_tree_uri"
        private const val KEY_PRIVACY_SHIELD = "privacy_shield_enabled"
        private const val KEY_AUTO_ADVANCE = "auto_advance_enabled"
        private const val KEY_GRID_COLUMNS = "grid_columns"

        private val VIDEO_EXTENSIONS = setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic")
    }

    fun getVaultDir(): File {
        val dir = context.getExternalFilesDir("vault") ?: File(context.filesDir, "vault")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        ensureNoMediaShield(dir)
        return dir
    }

    private fun ensureNoMediaShield(dir: File): Boolean {
        return try {
            val noMedia = File(dir, ".nomedia")
            if (!noMedia.exists()) {
                noMedia.createNewFile()
            }
            noMedia.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun loadFavorites(): Set<String> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptySet()
        return try {
            json.decodeFromString<Set<String>>(raw)
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun saveFavorites(favorites: Set<String>) {
        prefs.edit().putString(KEY_FAVORITES, json.encodeToString(favorites)).apply()
    }

    fun loadVirtualFolders(): List<VirtualFolder> {
        val raw = prefs.getString(KEY_VIRTUAL_FOLDERS, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<VirtualFolder>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveVirtualFolders(folders: List<VirtualFolder>) {
        prefs.edit().putString(KEY_VIRTUAL_FOLDERS, json.encodeToString(folders)).apply()
    }

    fun loadShortsHudConfig(): ShortsHudConfig {
        val raw = prefs.getString(KEY_HUD_CONFIG, null) ?: return ShortsHudConfig()
        return try {
            json.decodeFromString<ShortsHudConfig>(raw)
        } catch (_: Exception) {
            ShortsHudConfig()
        }
    }

    fun saveShortsHudConfig(config: ShortsHudConfig) {
        prefs.edit().putString(KEY_HUD_CONFIG, json.encodeToString(config)).apply()
    }

    fun getLinkedTreeUri(): Uri? {
        val raw = prefs.getString(KEY_LINKED_URI, null) ?: return null
        return Uri.parse(raw)
    }

    fun saveLinkedTreeUri(uri: Uri?) {
        prefs.edit().putString(KEY_LINKED_URI, uri?.toString()).apply()
    }

    fun isPrivacyShieldEnabled(): Boolean = prefs.getBoolean(KEY_PRIVACY_SHIELD, true)

    fun setPrivacyShieldEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_SHIELD, enabled).apply()
    }

    fun isAutoAdvanceEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_ADVANCE, false)

    fun setAutoAdvanceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ADVANCE, enabled).apply()
    }

    fun getGridColumns(): Int = prefs.getInt(KEY_GRID_COLUMNS, 2).coerceIn(2, 3)

    fun setGridColumns(columns: Int) {
        prefs.edit().putInt(KEY_GRID_COLUMNS, columns.coerceIn(2, 3)).apply()
    }

    suspend fun scanAllMedia(): Pair<List<MediaItem>, VaultStats> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        val seenIds = mutableSetOf<String>()

        val vaultDir = getVaultDir()
        val hasNoMedia = File(vaultDir, ".nomedia").exists()
        scanDirectoryRecursive(vaultDir, vaultDir, items, seenIds)

        var linkedFolderName: String? = null
        val linkedUri = getLinkedTreeUri()
        if (linkedUri != null) {
            try {
                val rootDoc = DocumentFile.fromTreeUri(context, linkedUri)
                if (rootDoc != null && rootDoc.exists() && rootDoc.isDirectory) {
                    linkedFolderName = rootDoc.name ?: "Carpeta vinculada"
                    scanDocumentTreeRecursive(rootDoc, "Externa", items, seenIds)
                }
            } catch (_: Exception) {
                // Keep going with internal vault
            }
        }

        val videoCount = items.count { it.type == MediaType.VIDEO }
        val imageCount = items.count { it.type == MediaType.IMAGE }
        val totalBytes = items.sumOf { it.sizeBytes }

        val stats = VaultStats(
            totalCount = items.size,
            videoCount = videoCount,
            imageCount = imageCount,
            totalSizeBytes = totalBytes,
            vaultPath = vaultDir.absolutePath,
            linkedFolderName = linkedFolderName,
            hasNoMediaShield = hasNoMedia
        )

        items to stats
    }

    private fun buildExistingFileIndex(vaultDir: File): MutableSet<FileSignature> {
        val signatures = mutableSetOf<FileSignature>()
        vaultDir.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") }
            .forEach { file ->
                signatures.add(FileSignature(file.name.lowercase(), file.length()))
            }
        return signatures
    }

    private fun resolveUniqueTargetFile(vaultDir: File, relativePath: String): File {
        val initial = File(vaultDir, relativePath)
        if (!initial.exists()) return initial
        val parent = initial.parentFile ?: vaultDir
        val base = initial.nameWithoutExtension
        val ext = initial.extension
        var counter = 1
        while (true) {
            val candidateName = if (ext.isNotEmpty()) "${base}_$counter.$ext" else "${base}_$counter"
            val candidate = File(parent, candidateName)
            if (!candidate.exists()) return candidate
            counter++
        }
    }

    suspend fun importZipPackage(
        zipUri: Uri,
        onProgress: (ImportProgress) -> Unit
    ): Result<ImportSummary> = withContext(Dispatchers.IO) {
        try {
            val vaultDir = getVaultDir()
            val vaultCanonical = vaultDir.canonicalPath
            val existingSignatures = buildExistingFileIndex(vaultDir)
            val totalZipBytes = queryFileSize(zipUri)
            var filesImported = 0
            var filesSkipped = 0
            var bytesProcessed = 0L
            var lastEmitTime = 0L

            onProgress(
                ImportProgress(
                    sourceLabel = "paquete ZIP",
                    totalBytes = totalZipBytes
                )
            )

            val rawStream = context.contentResolver.openInputStream(zipUri)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo abrir el archivo ZIP."))

            rawStream.use { input ->
                ZipInputStream(BufferedInputStream(input, 256 * 1024)).use { zis ->
                    val buffer = ByteArray(128 * 1024)
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val entryName = entry.name.replace('\\', '/').trimStart('/')
                        if (entryName.isNotEmpty() && !entryName.startsWith("__MACOSX") && !entryName.split('/').any { it.startsWith(".") }) {
                            val probeFile = File(vaultDir, entryName)
                            val probeCanonical = probeFile.canonicalPath
                            if (probeCanonical.startsWith(vaultCanonical) && !entry.isDirectory) {
                                val ext = probeFile.extension.lowercase()
                                if (classifyExtension(ext) != null) {
                                    val fileNameLower = probeFile.name.lowercase()
                                    val knownSize = entry.size
                                    if (knownSize >= 0L && FileSignature(fileNameLower, knownSize) in existingSignatures) {
                                        filesSkipped++
                                        bytesProcessed += knownSize
                                        onProgress(
                                            ImportProgress(
                                                sourceLabel = "paquete ZIP",
                                                filesImported = filesImported,
                                                filesSkipped = filesSkipped,
                                                bytesProcessed = bytesProcessed,
                                                totalBytes = totalZipBytes
                                            )
                                        )
                                    } else {
                                        val tempFile = File(vaultDir, ".import_tmp_${System.nanoTime()}")
                                        var writtenBytes = 0L
                                        FileOutputStream(tempFile).use { fos ->
                                            while (true) {
                                                val read = zis.read(buffer)
                                                if (read <= 0) break
                                                fos.write(buffer, 0, read)
                                                writtenBytes += read
                                                bytesProcessed += read
                                                val now = System.currentTimeMillis()
                                                if (now - lastEmitTime >= 150L) {
                                                    lastEmitTime = now
                                                    onProgress(
                                                        ImportProgress(
                                                            sourceLabel = "paquete ZIP",
                                                            filesImported = filesImported,
                                                            filesSkipped = filesSkipped,
                                                            bytesProcessed = bytesProcessed,
                                                            totalBytes = totalZipBytes
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        val sig = FileSignature(fileNameLower, writtenBytes)
                                        if (sig in existingSignatures) {
                                            tempFile.delete()
                                            filesSkipped++
                                        } else {
                                            val destFile = resolveUniqueTargetFile(vaultDir, entryName)
                                            destFile.parentFile?.mkdirs()
                                            if (!tempFile.renameTo(destFile)) {
                                                tempFile.copyTo(destFile, overwrite = true)
                                                tempFile.delete()
                                            }
                                            existingSignatures.add(sig)
                                            filesImported++
                                        }
                                        onProgress(
                                            ImportProgress(
                                                sourceLabel = "paquete ZIP",
                                                filesImported = filesImported,
                                                filesSkipped = filesSkipped,
                                                bytesProcessed = bytesProcessed,
                                                totalBytes = totalZipBytes
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            ensureNoMediaShield(vaultDir)
            onProgress(
                ImportProgress(
                    sourceLabel = "paquete ZIP",
                    filesImported = filesImported,
                    filesSkipped = filesSkipped,
                    bytesProcessed = totalZipBytes.coerceAtLeast(bytesProcessed),
                    totalBytes = totalZipBytes.coerceAtLeast(bytesProcessed),
                    isCompleted = true
                )
            )
            Result.success(ImportSummary(filesImported, filesSkipped))
        } catch (e: Exception) {
            onProgress(
                ImportProgress(
                    sourceLabel = "paquete ZIP",
                    errorMessage = e.localizedMessage ?: "Error al importar el paquete ZIP."
                )
            )
            Result.failure(e)
        }
    }

    suspend fun importFolderToVault(
        treeUri: Uri,
        onProgress: (ImportProgress) -> Unit
    ): Result<ImportSummary> = withContext(Dispatchers.IO) {
        try {
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo abrir la carpeta seleccionada."))

            val vaultDir = getVaultDir()
            val existingSignatures = buildExistingFileIndex(vaultDir)

            val pendingDocs = mutableListOf<Pair<DocumentFile, String>>()
            collectDocumentFiles(rootDoc, "", pendingDocs)

            val totalBytes = pendingDocs.sumOf { it.first.length().coerceAtLeast(0L) }
            var filesImported = 0
            var filesSkipped = 0
            var bytesProcessed = 0L
            var lastEmitTime = 0L

            onProgress(
                ImportProgress(
                    sourceLabel = "carpeta",
                    totalBytes = totalBytes
                )
            )

            val buffer = ByteArray(128 * 1024)
            for ((doc, relPath) in pendingDocs) {
                val docName = doc.name ?: continue
                val docSize = doc.length()
                val fileNameLower = docName.lowercase()

                if (docSize >= 0L && FileSignature(fileNameLower, docSize) in existingSignatures) {
                    filesSkipped++
                    bytesProcessed += docSize
                    onProgress(
                        ImportProgress(
                            sourceLabel = "carpeta",
                            filesImported = filesImported,
                            filesSkipped = filesSkipped,
                            bytesProcessed = bytesProcessed,
                            totalBytes = totalBytes
                        )
                    )
                    continue
                }

                val stream = context.contentResolver.openInputStream(doc.uri) ?: continue
                val tempFile = File(vaultDir, ".import_tmp_${System.nanoTime()}")
                var writtenBytes = 0L
                stream.use { input ->
                    FileOutputStream(tempFile).use { fos ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            fos.write(buffer, 0, read)
                            writtenBytes += read
                            bytesProcessed += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 150L) {
                                lastEmitTime = now
                                onProgress(
                                    ImportProgress(
                                        sourceLabel = "carpeta",
                                        filesImported = filesImported,
                                        filesSkipped = filesSkipped,
                                        bytesProcessed = bytesProcessed,
                                        totalBytes = totalBytes
                                    )
                                )
                            }
                        }
                    }
                }

                val sig = FileSignature(fileNameLower, writtenBytes)
                if (sig in existingSignatures) {
                    tempFile.delete()
                    filesSkipped++
                } else {
                    val destFile = resolveUniqueTargetFile(vaultDir, relPath)
                    destFile.parentFile?.mkdirs()
                    if (!tempFile.renameTo(destFile)) {
                        tempFile.copyTo(destFile, overwrite = true)
                        tempFile.delete()
                    }
                    existingSignatures.add(sig)
                    filesImported++
                }

                onProgress(
                    ImportProgress(
                        sourceLabel = "carpeta",
                        filesImported = filesImported,
                        filesSkipped = filesSkipped,
                        bytesProcessed = bytesProcessed,
                        totalBytes = totalBytes
                    )
                )
            }

            ensureNoMediaShield(vaultDir)
            onProgress(
                ImportProgress(
                    sourceLabel = "carpeta",
                    filesImported = filesImported,
                    filesSkipped = filesSkipped,
                    bytesProcessed = totalBytes.coerceAtLeast(bytesProcessed),
                    totalBytes = totalBytes.coerceAtLeast(bytesProcessed),
                    isCompleted = true
                )
            )
            Result.success(ImportSummary(filesImported, filesSkipped))
        } catch (e: Exception) {
            onProgress(
                ImportProgress(
                    sourceLabel = "carpeta",
                    errorMessage = e.localizedMessage ?: "Error al importar la carpeta."
                )
            )
            Result.failure(e)
        }
    }

    private fun collectDocumentFiles(
        dir: DocumentFile,
        prefix: String,
        out: MutableList<Pair<DocumentFile, String>>
    ) {
        for (doc in dir.listFiles()) {
            val name = doc.name ?: continue
            if (name.startsWith(".")) continue
            val rel = if (prefix.isEmpty()) name else "$prefix/$name"
            if (doc.isDirectory) {
                collectDocumentFiles(doc, rel, out)
            } else if (doc.isFile) {
                val ext = name.substringAfterLast('.', "").lowercase()
                if (classifyExtension(ext) != null) {
                    out.add(doc to rel)
                }
            }
        }
    }

    private fun queryFileSize(uri: Uri): Long {
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length.takeIf { it > 0L } ?: 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun scanDirectoryRecursive(
        rootDir: File,
        currentDir: File,
        outItems: MutableList<MediaItem>,
        seenIds: MutableSet<String>
    ) {
        val children = currentDir.listFiles() ?: return
        for (file in children) {
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) {
                scanDirectoryRecursive(rootDir, file, outItems, seenIds)
            } else if (file.isFile) {
                val ext = file.extension.lowercase()
                val type = classifyExtension(ext) ?: continue
                val relativePath = file.relativeTo(rootDir).path.replace('\\', '/')
                val id = "vault:$relativePath"
                if (!seenIds.add(id)) continue

                val collection = if (currentDir == rootDir) {
                    "Bóveda"
                } else {
                    currentDir.name
                }

                outItems.add(
                    MediaItem(
                        id = id,
                        title = cleanDisplayTitle(file.nameWithoutExtension),
                        fileName = file.name,
                        uri = Uri.fromFile(file),
                        collection = collection,
                        type = type,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified(),
                        extension = ext.uppercase()
                    )
                )
            }
        }
    }

    private fun scanDocumentTreeRecursive(
        dir: DocumentFile,
        collectionName: String,
        outItems: MutableList<MediaItem>,
        seenIds: MutableSet<String>
    ) {
        val children = dir.listFiles()
        for (doc in children) {
            val name = doc.name ?: continue
            if (name.startsWith(".")) continue
            if (doc.isDirectory) {
                scanDocumentTreeRecursive(doc, name, outItems, seenIds)
            } else if (doc.isFile) {
                val ext = name.substringAfterLast('.', "").lowercase()
                val type = classifyExtension(ext) ?: continue
                val id = "saf:${doc.uri}"
                if (!seenIds.add(id)) continue

                outItems.add(
                    MediaItem(
                        id = id,
                        title = cleanDisplayTitle(name.substringBeforeLast('.')),
                        fileName = name,
                        uri = doc.uri,
                        collection = collectionName,
                        type = type,
                        sizeBytes = doc.length(),
                        lastModified = doc.lastModified(),
                        extension = ext.uppercase()
                    )
                )
            }
        }
    }

    private fun classifyExtension(ext: String): MediaType? = when (ext) {
        in VIDEO_EXTENSIONS -> MediaType.VIDEO
        in IMAGE_EXTENSIONS -> MediaType.IMAGE
        else -> null
    }

    private fun cleanDisplayTitle(raw: String): String {
        return raw
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { "Elemento" }
    }
}
