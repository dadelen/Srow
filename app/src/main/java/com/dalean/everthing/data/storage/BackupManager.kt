package com.dalean.everthing.data.storage

import android.content.Context
import android.net.Uri
import com.dalean.everthing.data.db.EverthingDao
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.preferences.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupSettings(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val appSkin: String? = null,
    val defaultCooldownDays: Int = 7,
    val remindersEnabled: Boolean = true,
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val categories: List<CategoryEntity> = emptyList(),
    val items: List<ItemEntity> = emptyList(),
    val maintenanceRecords: List<MaintenanceRecordEntity> = emptyList(),
    val usageLogs: List<UsageLogEntity> = emptyList(),
    val wishlistItems: List<WishlistItemEntity> = emptyList(),
    val settings: BackupSettings? = null,
)

enum class BackupImportMode {
    MERGE,
    OVERWRITE,
}

data class BackupImportSummary(
    val mode: BackupImportMode,
    val importedItems: Int,
    val importedWishlist: Int,
    val skippedDuplicates: Int = 0,
) {
    val totalImported: Int get() = importedItems + importedWishlist
}

class BackupManager(
    private val context: Context,
    private val dao: EverthingDao,
    private val imageStorage: ImageStorage,
    private val settingsStore: SettingsStore,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToZip(destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val curSettings = settingsStore.settingsFlow.first()
            val payload = BackupPayload(
                categories = dao.getAllCategories(),
                items = dao.getAllItems(),
                maintenanceRecords = dao.getAllMaintenanceRecords(),
                usageLogs = dao.getAllUsageLogs(),
                wishlistItems = dao.getAllWishlistItems(),
                settings = BackupSettings(
                    themeMode = curSettings.themeMode.name,
                    appSkin = curSettings.appSkin.name,
                    defaultCooldownDays = curSettings.defaultCooldownDays,
                    remindersEnabled = curSettings.remindersEnabled,
                ),
            )
            val jsonBytes = json.encodeToString(BackupPayload.serializer(), payload).toByteArray(Charsets.UTF_8)

            val outputStream = context.contentResolver.openOutputStream(destinationUri)
                ?: error("无法写入目标文件")

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->
                zipOut.putNextEntry(ZipEntry("backup.json"))
                zipOut.write(jsonBytes)
                zipOut.closeEntry()

                val referencedImages = (payload.items.mapNotNull { it.imagePath } +
                    payload.wishlistItems.mapNotNull { it.imagePath }).toSet()

                for (imageName in referencedImages) {
                    val file = imageStorage.resolveImageFile(imageName) ?: continue
                    zipOut.putNextEntry(ZipEntry("images/$imageName"))
                    FileInputStream(file).use { input ->
                        input.copyTo(zipOut)
                    }
                    zipOut.closeEntry()
                }
            }
        }
    }

    suspend fun inspectZip(sourceUri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("无法读取备份文件")
            var payloadJson: String? = null
            ZipInputStream(BufferedInputStream(inputStream)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == "backup.json") {
                        payloadJson = zipIn.readBytes().toString(Charsets.UTF_8)
                        break
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
            val rawJson = payloadJson ?: error("备份包内未找到 backup.json")
            json.decodeFromString(BackupPayload.serializer(), rawJson)
        }
    }

    suspend fun importFromZip(
        sourceUri: Uri,
        mode: BackupImportMode = BackupImportMode.MERGE,
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("无法读取备份文件")

            val stagingDir = File(context.filesDir, "images_restore_staging_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            var payloadJson: String? = null

            try {
                ZipInputStream(BufferedInputStream(inputStream)).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory) {
                            when {
                                name == "backup.json" -> {
                                    payloadJson = zipIn.readBytes().toString(Charsets.UTF_8)
                                }
                                name.startsWith("images/") -> {
                                    val safeName = File(name).name
                                    if (safeName.isNotBlank()) {
                                        val outFile = File(stagingDir, safeName)
                                        FileOutputStream(outFile).use { out -> zipIn.copyTo(out) }
                                    }
                                }
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }

                val rawJson = payloadJson ?: error("备份包内未找到 backup.json")
                val payload = json.decodeFromString(BackupPayload.serializer(), rawJson)
                val imagesDir = imageStorage.imagesDir
                imagesDir.mkdirs()

                if (mode == BackupImportMode.MERGE) {
                    val imageNameMap = mutableMapOf<String, String>()
                    val nowStamp = System.currentTimeMillis()
                    stagingDir.listFiles()?.forEachIndexed { idx, stagedFile ->
                        if (!stagedFile.isFile) return@forEachIndexed
                        val originalName = stagedFile.name
                        val target = File(imagesDir, originalName)
                        if (!target.exists()) {
                            stagedFile.copyTo(target, overwrite = false)
                            imageNameMap[originalName] = originalName
                        } else if (target.length() == stagedFile.length()) {
                            // Likely identical image file already present; reuse without duplicating
                            imageNameMap[originalName] = originalName
                        } else {
                            val uniqueName = "merge_${nowStamp}_${idx}_$originalName"
                            stagedFile.copyTo(File(imagesDir, uniqueName), overwrite = true)
                            imageNameMap[originalName] = uniqueName
                        }
                    }

                    val counts = dao.mergeBackupData(
                        categories = payload.categories,
                        items = payload.items,
                        maintenanceRecords = payload.maintenanceRecords,
                        usageLogs = payload.usageLogs,
                        wishlistItems = payload.wishlistItems,
                        imageNameMap = imageNameMap,
                    )
                    imageStorage.invalidateCache()
                    BackupImportSummary(
                        mode = BackupImportMode.MERGE,
                        importedItems = counts.importedItems,
                        importedWishlist = counts.importedWishlist,
                        skippedDuplicates = counts.skippedDuplicates,
                    )
                } else {
                    dao.replaceAllData(
                        categories = payload.categories,
                        items = payload.items,
                        maintenanceRecords = payload.maintenanceRecords,
                        usageLogs = payload.usageLogs,
                        wishlistItems = payload.wishlistItems,
                    )

                    payload.settings?.let { s ->
                        val themeMode = runCatching { ThemeMode.valueOf(s.themeMode) }
                            .getOrDefault(ThemeMode.SYSTEM)
                        val appSkin = s.appSkin?.let { runCatching { AppSkin.valueOf(it) }.getOrNull() }
                        settingsStore.restoreSettings(
                            themeMode = themeMode,
                            defaultCooldownDays = s.defaultCooldownDays,
                            remindersEnabled = s.remindersEnabled,
                            appSkin = appSkin,
                        )
                    }

                    val backupOldDir = File(context.filesDir, "images_old_${System.currentTimeMillis()}")
                    val hadOldDir = imagesDir.exists() && imagesDir.renameTo(backupOldDir)
                    val swapped = stagingDir.renameTo(imagesDir)
                    if (!swapped) {
                        try {
                            imagesDir.mkdirs()
                            stagingDir.listFiles()?.forEach { restored ->
                                restored.copyTo(File(imagesDir, restored.name), overwrite = true)
                            }
                        } catch (copyError: Throwable) {
                            imagesDir.deleteRecursively()
                            if (hadOldDir) {
                                backupOldDir.renameTo(imagesDir)
                            }
                            throw copyError
                        }
                    }
                    if (hadOldDir) {
                        backupOldDir.deleteRecursively()
                    }
                    imageStorage.invalidateCache()

                    BackupImportSummary(
                        mode = BackupImportMode.OVERWRITE,
                        importedItems = payload.items.size,
                        importedWishlist = payload.wishlistItems.size,
                        skippedDuplicates = 0,
                    )
                }
            } finally {
                if (stagingDir.exists()) {
                    stagingDir.deleteRecursively()
                }
            }
        }
    }
}
