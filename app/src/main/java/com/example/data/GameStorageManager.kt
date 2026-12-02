package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

enum class StorageMode(val label: String) {
    APP_DATA("Android/data (Interno de la app)"),
    ROOT_SAF("Carpeta en raíz (SAF persistente)"),
    PER_FOLDER("Mapeo carpeta por carpeta")
}

enum class GameAssetSlot(
    val key: String,
    val title: String,
    val expectedHint: String
) {
    MODELS("models", "Carpeta models/", "Debe contener gta3.img, player.img"),
    AUDIO("audio", "Carpeta audio/", "Debe contener SFX/, streams/, CONFIG/"),
    DATA("data", "Carpeta data/", "Debe contener main.scm, gta.dat, handling.cfg"),
    TEXT("text", "Carpeta text/", "Debe contener american.gxt / spanish.gxt"),
    MODS("Mods", "Carpeta Mods/ (.zip)", "Coloca mods .zip aquí; la app los instala solos"),
    CLEO("cleo", "Carpeta cleo/ (Scripts)", "Scripts .cs y archivos .fxt"),
    SAVES("saves", "Carpeta saves/ (Partidas)", "Partidas GTASAsf1.b - GTASAsf8.b")
}

data class SlotStatus(
    val slot: GameAssetSlot,
    val mappedDisplay: String,
    val isMapped: Boolean,
    val detectedFilesCount: Int,
    val hasKeyFiles: Boolean
)

data class ProcessedZipMod(
    val title: String,
    val category: String,
    val description: String,
    val extractedFilesCount: Int
)

data class StorageState(
    val mode: StorageMode = StorageMode.APP_DATA,
    val appDataRootPath: String = "",
    val modsDirPath: String = "",
    val safRootUri: String? = null,
    val safRootDisplay: String = "Sin carpeta seleccionada",
    val slotMappings: List<SlotStatus> = emptyList(),
    val isReadyToLaunch: Boolean = false,
    val verifiedSummary: String = "Sin archivos verificados",
    val isSyncing: Boolean = false,
    val syncProgressMessage: String = "",
    val installedZipModsCount: Int = 0
)

class GameStorageManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("gt_sa_storage_prefs", Context.MODE_PRIVATE)

    fun getAppDataRootDir(): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "gt_sa").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getModsDir(): File {
        return File(getAppDataRootDir(), GameAssetSlot.MODS.key).apply {
            if (!exists()) mkdirs()
        }
    }

    fun initializeAppDataStructure(): File {
        val root = getAppDataRootDir()
        GameAssetSlot.entries.forEach { slot ->
            File(root, slot.key).mkdirs()
        }
        File(root, "movies").mkdirs()
        File(root, "shaders").mkdirs()
        File(root, "saves_backups").mkdirs()

        // Create marker files so the directory tree materializes visibly over USB/MTP and file managers
        val readme = File(root, "LEEME_ARCHIVOS_PC.txt")
        if (!readme.exists()) {
            readme.writeText(
                "Coloca aquí las carpetas originales de GTA San Andreas de PC:\n" +
                    "- models/ (gta3.img, player.img)\n" +
                    "- audio/ (SFX, streams, CONFIG)\n" +
                    "- data/ (gta.dat, main.scm, handling.cfg)\n" +
                    "- text/ (american.gxt, spanish.gxt)\n" +
                    "- Mods/ (pon aquí tus mods en formato .zip para auto-instalarlos)\n"
            )
        }
        val modsDir = getModsDir()
        val modsReadme = File(modsDir, "PON_TUS_MODS_ZIP_AQUI.txt")
        if (!modsReadme.exists()) {
            modsReadme.writeText(
                "Coloca archivos .zip de mods (CLEO, texturas, skins, shaders) en esta carpeta Mods/.\n" +
                    "Al abrir o re-escanear GT SA, la app los descomprime e instala automáticamente.\n"
            )
        }

        setStorageMode(StorageMode.APP_DATA)
        return root
    }

    fun getStorageMode(): StorageMode {
        val saved = prefs.getString("storage_mode", StorageMode.APP_DATA.name)
        return runCatching { StorageMode.valueOf(saved ?: StorageMode.APP_DATA.name) }
            .getOrDefault(StorageMode.APP_DATA)
    }

    fun setStorageMode(mode: StorageMode) {
        prefs.edit().putString("storage_mode", mode.name).apply()
    }

    fun persistSafRootUri(uri: Uri) {
        takePersistablePermission(uri)
        prefs.edit()
            .putString("saf_root_uri", uri.toString())
            .putString("storage_mode", StorageMode.ROOT_SAF.name)
            .apply()
    }

    fun persistSlotUri(slot: GameAssetSlot, uri: Uri) {
        takePersistablePermission(uri)
        prefs.edit()
            .putString("slot_uri_${slot.key}", uri.toString())
            .putString("storage_mode", StorageMode.PER_FOLDER.name)
            .apply()
    }

    fun clearSlotUri(slot: GameAssetSlot) {
        prefs.edit().remove("slot_uri_${slot.key}").apply()
    }

    private fun takePersistablePermission(uri: Uri) {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(uri, rwFlags)
        } catch (_: SecurityException) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
        }
    }

    suspend fun scanStorageState(): StorageState = withContext(Dispatchers.IO) {
        val mode = getStorageMode()
        val appDataDir = getAppDataRootDir()
        val modsDir = getModsDir()
        val safRootStr = prefs.getString("saf_root_uri", null)
        val safRootUri = safRootStr?.let { runCatching { Uri.parse(it) }.getOrNull() }

        val slots = when (mode) {
            StorageMode.APP_DATA -> {
                GameAssetSlot.entries.map { slot ->
                    val dir = File(appDataDir, slot.key)
                    val files = if (dir.exists() && dir.isDirectory) {
                        dir.listFiles()
                            ?.filter { !it.name.endsWith(".txt", ignoreCase = true) }
                            .orEmpty()
                    } else {
                        emptyList()
                    }
                    val namesLower = files.map { it.name.lowercase() }
                    val hasKey = checkKeyFilesForSlot(slot, namesLower)
                    SlotStatus(
                        slot = slot,
                        mappedDisplay = dir.absolutePath,
                        isMapped = dir.exists(),
                        detectedFilesCount = files.size,
                        hasKeyFiles = hasKey
                    )
                }
            }

            StorageMode.ROOT_SAF -> {
                val rootChildren = if (safRootUri != null) listChildNames(safRootUri) else emptyMap()
                GameAssetSlot.entries.map { slot ->
                    val matchedDocId = rootChildren.entries.firstOrNull {
                        it.value.equals(slot.key, ignoreCase = true)
                    }?.key
                    if (matchedDocId != null && safRootUri != null) {
                        val subNames = listChildNamesFromDoc(safRootUri, matchedDocId).values.map { it.lowercase() }
                        SlotStatus(
                            slot = slot,
                            mappedDisplay = "${formatUriDisplay(safRootUri)}/${slot.key}",
                            isMapped = true,
                            detectedFilesCount = subNames.size,
                            hasKeyFiles = checkKeyFilesForSlot(slot, subNames)
                        )
                    } else {
                        SlotStatus(
                            slot = slot,
                            mappedDisplay = if (safRootUri != null) "Falta subcarpeta /${slot.key}" else "Sin asignar",
                            isMapped = false,
                            detectedFilesCount = 0,
                            hasKeyFiles = false
                        )
                    }
                }
            }

            StorageMode.PER_FOLDER -> {
                GameAssetSlot.entries.map { slot ->
                    val uriStr = prefs.getString("slot_uri_${slot.key}", null)
                    val uri = uriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    if (uri != null) {
                        val children = listChildNames(uri).values.map { it.lowercase() }
                        SlotStatus(
                            slot = slot,
                            mappedDisplay = formatUriDisplay(uri),
                            isMapped = true,
                            detectedFilesCount = children.size,
                            hasKeyFiles = checkKeyFilesForSlot(slot, children)
                        )
                    } else {
                        SlotStatus(
                            slot = slot,
                            mappedDisplay = "Toca para asignar carpeta ${slot.key}/",
                            isMapped = false,
                            detectedFilesCount = 0,
                            hasKeyFiles = false
                        )
                    }
                }
            }
        }

        val coreSlots = listOf(
            GameAssetSlot.MODELS,
            GameAssetSlot.AUDIO,
            GameAssetSlot.DATA,
            GameAssetSlot.TEXT
        )
        val readyCoreCount = slots.count { it.slot in coreSlots && (it.hasKeyFiles || it.detectedFilesCount > 0) }
        val installedDir = File(modsDir, "_installed")
        val installedModsCount = installedDir.listFiles()?.count { it.isDirectory } ?: 0

        val isReady = when (mode) {
            StorageMode.APP_DATA -> readyCoreCount >= 1 || slots.any { it.detectedFilesCount > 0 }
            StorageMode.ROOT_SAF -> safRootUri != null
            StorageMode.PER_FOLDER -> slots.count { it.isMapped } >= 1
        }

        val summary = buildString {
            append("Modo: ${mode.label} • ")
            append("$readyCoreCount/4 carpetas base")
            if (installedModsCount > 0) {
                append(" • $installedModsCount mod(s) instalados")
            }
        }

        StorageState(
            mode = mode,
            appDataRootPath = appDataDir.absolutePath,
            modsDirPath = modsDir.absolutePath,
            safRootUri = safRootStr,
            safRootDisplay = safRootUri?.let { formatUriDisplay(it) } ?: "Sin carpeta seleccionada",
            slotMappings = slots,
            isReadyToLaunch = isReady,
            verifiedSummary = summary,
            installedZipModsCount = installedModsCount
        )
    }

    /**
     * Automatically detects `.zip` files in `gt_sa/Mods/` (and `<SAF_ROOT>/Mods/` or the assigned
     * `MODS` slot), unpacks them securely, routes files into `cleo/`, `models/`, `data/`, `shaders/`,
     * and returns metadata for automatic registration in the Mod Hub.
     */
    suspend fun processPendingZipMods(): List<ProcessedZipMod> = withContext(Dispatchers.IO) {
        val processedMods = mutableListOf<ProcessedZipMod>()
        val modsDir = getModsDir()
        val processedDir = File(modsDir, "_processed").apply { mkdirs() }

        // 1. Scan local Android/data/.../files/gt_sa/Mods/*.zip
        val localZips = modsDir.listFiles { file ->
            file.isFile && file.name.endsWith(".zip", ignoreCase = true)
        }?.toList().orEmpty()

        for (zipFile in localZips) {
            runCatching {
                val modName = zipFile.nameWithoutExtension
                val extracted = zipFile.inputStream().use { input ->
                    extractAndRouteModZip(modName, input)
                }
                if (extracted != null) {
                    processedMods.add(extracted)
                    val archivedFile = File(processedDir, zipFile.name)
                    if (archivedFile.exists()) archivedFile.delete()
                    zipFile.renameTo(archivedFile)
                }
            }
        }

        // 2. Also scan SAF Mods/ folder if configured in ROOT_SAF or PER_FOLDER
        val safModsUri = resolveSafModsFolderUri()
        if (safModsUri != null) {
            val alreadyProcessedSaf = prefs.getStringSet("processed_saf_zips", emptySet())?.toMutableSet()
                ?: mutableSetOf()
            val children = listChildNames(safModsUri)
            for ((docId, name) in children) {
                if (name.endsWith(".zip", ignoreCase = true) && !alreadyProcessedSaf.contains(name)) {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(safModsUri, docId)
                    runCatching {
                        val modName = name.substringBeforeLast('.')
                        val extracted = context.contentResolver.openInputStream(docUri)?.use { input ->
                            extractAndRouteModZip(modName, input)
                        }
                        if (extracted != null) {
                            processedMods.add(extracted)
                            alreadyProcessedSaf.add(name)
                        }
                    }
                }
            }
            prefs.edit().putStringSet("processed_saf_zips", alreadyProcessedSaf).apply()
        }

        processedMods
    }

    suspend fun importZipModFromUri(uri: Uri): Result<ProcessedZipMod> = withContext(Dispatchers.IO) {
        runCatching {
            initializeAppDataStructure()
            val displayName = resolveDocumentName(uri) ?: "CustomMod_${System.currentTimeMillis()}.zip"
            val safeZipName = if (displayName.endsWith(".zip", ignoreCase = true)) {
                displayName
            } else {
                "$displayName.zip"
            }
            val modsDir = getModsDir()
            val targetZip = File(modsDir, safeZipName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                targetZip.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: error("No se pudo abrir el archivo .zip seleccionado.")

            val modName = targetZip.nameWithoutExtension
            val processed = targetZip.inputStream().use { input ->
                extractAndRouteModZip(modName, input)
            } ?: error("El archivo .zip no contiene archivos de mod válidos.")

            val processedDir = File(modsDir, "_processed").apply { mkdirs() }
            val archived = File(processedDir, targetZip.name)
            if (archived.exists()) archived.delete()
            targetZip.renameTo(archived)

            processed
        }
    }

    private fun extractAndRouteModZip(
        modTitle: String,
        inputStream: InputStream
    ): ProcessedZipMod? {
        val rootDir = getAppDataRootDir()
        val modsDir = getModsDir()
        val cleanFolderName = modTitle.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val installDir = File(File(modsDir, "_installed").apply { mkdirs() }, cleanFolderName).apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        val cleoDir = File(rootDir, GameAssetSlot.CLEO.key).apply { mkdirs() }
        val modelsDir = File(rootDir, GameAssetSlot.MODELS.key).apply { mkdirs() }
        val dataDir = File(rootDir, GameAssetSlot.DATA.key).apply { mkdirs() }
        val shadersDir = File(rootDir, "shaders").apply { mkdirs() }

        val canonicalBase = installDir.canonicalPath
        val extractedNames = mutableListOf<String>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val outFile = File(installDir, entry.name)
                    // Zip-Slip path traversal protection
                    if (!outFile.canonicalPath.startsWith(canonicalBase + File.separator)) {
                        throw SecurityException("Entrada ZIP inválida detectada: ${entry.name}")
                    }
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { out ->
                        zis.copyTo(out, bufferSize = 32 * 1024)
                    }

                    val fileNameOnly = outFile.name
                    val lower = fileNameOnly.lowercase()
                    extractedNames.add(lower)

                    // Auto-route known mod file types into active game asset directories
                    when {
                        lower.endsWith(".cs") || lower.endsWith(".cleo") || lower.endsWith(".fxt") -> {
                            outFile.copyTo(File(cleoDir, fileNameOnly), overwrite = true)
                        }
                        lower.endsWith(".txd") || lower.endsWith(".dff") || lower.endsWith(".img") -> {
                            outFile.copyTo(File(modelsDir, fileNameOnly), overwrite = true)
                        }
                        lower.endsWith(".cfg") || lower.endsWith(".dat") || lower.endsWith(".ipl") || lower.endsWith(".ide") -> {
                            outFile.copyTo(File(dataDir, fileNameOnly), overwrite = true)
                        }
                        lower.endsWith(".fx") || lower.endsWith(".ini") -> {
                            outFile.copyTo(File(shadersDir, fileNameOnly), overwrite = true)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (extractedNames.isEmpty()) return null

        val category = when {
            extractedNames.any { it.endsWith(".cs") || it.endsWith(".cleo") || it.endsWith(".fxt") } -> "CLEO Script"
            extractedNames.any { it.endsWith(".fx") || "enb" in modTitle.lowercase() } -> "ENB Shader"
            "skin" in modTitle.lowercase() || "ped" in modTitle.lowercase() -> "Skin"
            extractedNames.any { it.endsWith(".txd") || it.endsWith(".dff") || it.endsWith(".img") } -> "Texture Pack"
            else -> "CLEO Script"
        }

        return ProcessedZipMod(
            title = modTitle,
            category = category,
            description = "Auto-instalado desde Mods/$modTitle.zip (${extractedNames.size} archivos en Android/data).",
            extractedFilesCount = extractedNames.size
        )
    }

    private fun resolveSafModsFolderUri(): Uri? {
        return when (getStorageMode()) {
            StorageMode.PER_FOLDER -> {
                prefs.getString("slot_uri_${GameAssetSlot.MODS.key}", null)
                    ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            }
            StorageMode.ROOT_SAF -> {
                val rootStr = prefs.getString("saf_root_uri", null) ?: return null
                val rootUri = runCatching { Uri.parse(rootStr) }.getOrNull() ?: return null
                val children = listChildNames(rootUri)
                val modsDocId = children.entries.firstOrNull {
                    it.value.equals(GameAssetSlot.MODS.key, ignoreCase = true)
                }?.key ?: return null
                DocumentsContract.buildTreeDocumentUri(rootUri.authority, modsDocId)
            }
            StorageMode.APP_DATA -> null
        }
    }

    private fun resolveDocumentName(uri: Uri): String? {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    /**
     * Copies files from the selected SAF root folder or per-folder URIs into
     * app-private external storage (`Android/data/<pkg>/files/gt_sa`) so native code
     * can read them directly via standard POSIX paths on Android 12-17+.
     */
    suspend fun syncMappedFoldersToAppData(
        onProgress: (String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val destRoot = initializeAppDataStructure()
            val mode = getStorageMode()
            var copiedCount = 0

            if (mode == StorageMode.ROOT_SAF) {
                val rootStr = prefs.getString("saf_root_uri", null)
                    ?: error("Selecciona primero la carpeta raíz con los archivos del juego.")
                val rootUri = Uri.parse(rootStr)
                val rootDocId = DocumentsContract.getTreeDocumentId(rootUri)
                copiedCount += copyTreeRecursive(rootUri, rootDocId, destRoot, onProgress)
            } else if (mode == StorageMode.PER_FOLDER) {
                GameAssetSlot.entries.forEach { slot ->
                    val slotStr = prefs.getString("slot_uri_${slot.key}", null)
                    if (slotStr != null) {
                        val slotUri = Uri.parse(slotStr)
                        val docId = DocumentsContract.getTreeDocumentId(slotUri)
                        val targetSubDir = File(destRoot, slot.key).apply { mkdirs() }
                        onProgress("Importando ${slot.key}/...")
                        copiedCount += copyTreeRecursive(slotUri, docId, targetSubDir, onProgress)
                    }
                }
            }

            setStorageMode(StorageMode.APP_DATA)
            copiedCount
        }
    }

    private fun copyTreeRecursive(
        treeUri: Uri,
        parentDocId: String,
        destDir: File,
        onProgress: (String) -> Unit
    ): Int {
        var count = 0
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    val subDir = File(destDir, name).apply { mkdirs() }
                    count += copyTreeRecursive(treeUri, docId, subDir, onProgress)
                } else {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val outFile = File(destDir, name)
                    onProgress("Copiando $name...")
                    context.contentResolver.openInputStream(docUri)?.use { input ->
                        outFile.outputStream().use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                    count++
                }
            }
        }
        return count
    }

    private fun listChildNames(treeUri: Uri): Map<String, String> {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            listChildNamesFromDoc(treeUri, docId)
        }.getOrDefault(emptyMap())
    }

    private fun listChildNamesFromDoc(treeUri: Uri, docId: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    if (id != null && name != null) {
                        result[id] = name
                    }
                }
            }
        }
        return result
    }

    private fun checkKeyFilesForSlot(slot: GameAssetSlot, fileNamesLower: List<String>): Boolean {
        return when (slot) {
            GameAssetSlot.MODELS -> fileNamesLower.any { it == "gta3.img" || it == "player.img" || it == "gta_int.img" }
            GameAssetSlot.AUDIO -> fileNamesLower.any { it == "sfx" || it == "streams" || it == "config" }
            GameAssetSlot.DATA -> fileNamesLower.any { it == "gta.dat" || it == "handling.cfg" || it == "script" }
            GameAssetSlot.TEXT -> fileNamesLower.any { it.endsWith(".gxt") }
            GameAssetSlot.MODS -> fileNamesLower.any { it.endsWith(".zip") || it == "_installed" || it == "_processed" }
            GameAssetSlot.CLEO -> fileNamesLower.any { it.endsWith(".cs") || it.endsWith(".cleo") }
            GameAssetSlot.SAVES -> fileNamesLower.any { it.startsWith("gtasasf") && it.endsWith(".b") }
        }
    }

    private fun formatUriDisplay(uri: Uri): String {
        val lastSeg = uri.lastPathSegment ?: return uri.toString()
        return lastSeg.replace("primary:", "/storage/emulated/0/")
    }

    fun saveTouchHudPrefs(
        opacity: Float,
        scale: Float,
        haptic: Boolean,
        showDPadCross: Boolean,
        isGameHubLayout: Boolean,
        themeName: String
    ) {
        prefs.edit()
            .putFloat("hud_opacity", opacity)
            .putFloat("hud_scale", scale)
            .putBoolean("hud_haptic", haptic)
            .putBoolean("hud_show_dpad", showDPadCross)
            .putBoolean("hud_gamehub_layout", isGameHubLayout)
            .putString("hud_theme", themeName)
            .apply()
    }

    fun loadTouchHudPrefs(): TouchHudPrefsData {
        return TouchHudPrefsData(
            opacity = prefs.getFloat("hud_opacity", 0.85f),
            scale = prefs.getFloat("hud_scale", 1.0f),
            hapticFeedback = prefs.getBoolean("hud_haptic", true),
            showDPadCross = prefs.getBoolean("hud_show_dpad", true),
            isGameHubLayout = prefs.getBoolean("hud_gamehub_layout", true),
            themeName = prefs.getString("hud_theme", "GAMEHUB_DARK") ?: "GAMEHUB_DARK"
        )
    }
}

data class TouchHudPrefsData(
    val opacity: Float,
    val scale: Float,
    val hapticFeedback: Boolean,
    val showDPadCross: Boolean,
    val isGameHubLayout: Boolean,
    val themeName: String
)

