package rocks.ndot.widgets.instruments.folio.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.graphics.BitmapFactory
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import rocks.ndot.widgets.BuildConfig
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.BookStore
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DriveSyncCoordinator {
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val PREFS = "pagetrace_drive_sync"
    private const val WORK_NAME = "folio_google_drive_periodic_sync"
    private const val FOLDER_NAME = "PageTrace_Mezura_Sync"



    fun lastSyncMillis(context: Context) = prefs(context).getLong("last_sync", 0L)
    fun lastStatus(context: Context) = prefs(context).getString("last_status", null)
    fun periodicEnabled(context: Context) = prefs(context).getBoolean("periodic_enabled", false)
    fun connected(context: Context) = prefs(context).getString("document_uri", null) != null
    fun setConnected(context: Context) { prefs(context).edit().putBoolean("connected", true).apply() }

    fun setPeriodicEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("periodic_enabled", enabled).apply()
        if (enabled) schedulePeriodic(context) else WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun disconnect(context: Context) {
        prefs(context).edit().remove("last_status").remove("document_uri").putBoolean("connected", false).putBoolean("periodic_enabled", false).apply()
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME + "_changes")
    }

    fun requestSync(context: Context) {
        if (!connected(context) || !periodicEnabled(context)) return
        runCatching {
            val request = androidx.work.OneTimeWorkRequestBuilder<DriveSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME + "_changes", androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }

    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<DriveSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }


    private val documentMutex = Mutex()

    fun connectDocument(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        prefs(context).edit().putString("document_uri", uri.toString()).apply()
    }

    suspend fun syncDocument(context: Context): String = withContext(Dispatchers.IO) {
        documentMutex.withLock {
            val uri = Uri.parse(prefs(context).getString("document_uri", null) ?: error("Select a shared sync file first."))
            val resolver = context.contentResolver
            val initial = resolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(32768)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= 96 * 1024 * 1024) { "Sync file is too large." }
                    output.write(buffer, 0, count)
                }
                output.toString("UTF-8")
            } ?: error("Cannot read shared document.")
            val local = localPayload(context)
            val root = if (initial.isBlank()) JSONObject() else JSONObject(initial)
            require(initial.isBlank() || (root.has("books") && root.has("sessions") && root.optInt("schemaVersion") == 1)) { "This is not a PageTrace sync file." }
            val remote = if (initial.isBlank()) local.copy(books = emptyList(), sessions = emptyList(), tombstones = emptyList(), coverHashes = emptyMap()) else SyncLibraryPayload.fromJson(initial)
            val merged = LibraryMergeEngine.merge(local, remote)
            val images = root.optJSONObject("coverData") ?: JSONObject()
            local.books.forEach { book ->
                val cover = book.resolveCoverFile(context) ?: return@forEach
                if (cover.length() in 1L..(2L * 1024 * 1024)) images.put(sha256(cover), Base64.encodeToString(cover.readBytes(), Base64.NO_WRAP))
            }
            val directory = File(context.filesDir, "folio_covers").apply { mkdirs() }
            val books = merged.books.map { book ->
                val localBook = local.books.find { it.id == book.id }
                val remoteBook = remote.books.find { it.id == book.id }
                val hash = if (remoteBook != null && (localBook == null || remoteBook.updatedAtEpochMillis > localBook.updatedAtEpochMillis))
                    remote.coverHashes[book.id] ?: local.coverHashes[book.id]
                else local.coverHashes[book.id] ?: remote.coverHashes[book.id]
                if (hash == null || !hash.matches(Regex("[a-fA-F0-9]{64}"))) return@map book
                val data = images.optString(hash)
                if (data.isBlank()) return@map book
                val bytes = Base64.decode(data, Base64.DEFAULT)
                require(bytes.size <= 2 * 1024 * 1024) { "Cover is too large." }
                val actual = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
                require(actual.equals(hash, true)) { "Cover checksum mismatch." }
                val file = File(directory, "sync_$hash.jpg")
                if (!file.exists()) file.writeBytes(bytes)
                book.copy(customCoverPath = file.name, coverLocalPath = null)
            }
            val payload = merged.copy(books = books, coverHashes = books.mapNotNull { b -> b.resolveCoverFile(context)?.let { b.id to sha256(it) } }.toMap())
            val keptImages = JSONObject()
            payload.coverHashes.values.toSet().forEach { hash -> if (images.has(hash)) keptImages.put(hash, images.getString(hash)) }
            val output = payload.toJson().put("coverData", keptImages).toString().toByteArray(Charsets.UTF_8)
            require(output.size <= 96 * 1024 * 1024) { "Sync file is too large." }
            resolver.openOutputStream(uri, "wt")?.use { it.write(output) } ?: error("Cannot write shared document.")
            val verified = resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot verify shared document.")
            check(verified.contentEquals(output)) { "The shared file changed during sync. Retry." }
            BookStore.saveDeletedSessions(context, merged.deletedSessions)
            BookStore.mergeRemoteSnapshot(context, books, merged.sessions, merged.tombstones)
            val summary = "Synced ${books.size} books and ${merged.sessions.size} reading sessions."
            prefs(context).edit().putString("last_status", summary).putLong("last_sync", System.currentTimeMillis()).apply()
            summary
        }
    }

    internal suspend fun runPeriodic(context: Context): String = if (periodicEnabled(context) && connected(context)) syncDocument(context) else "Automatic sync paused"

    private fun localPayload(context: Context): SyncLibraryPayload {
        val books = BookStore.loadAll(context)
        val hashes = books.mapNotNull { book -> book.resolveCoverFile(context)?.takeIf(File::exists)?.let { book.id to sha256(it) } }.toMap()
        return SyncLibraryPayload(
            sourceAppId = BuildConfig.APPLICATION_ID,
            books = books,
            sessions = BookStore.loadSessions(context),
            tombstones = BookStore.loadTombstones(context),
            deletedSessions = BookStore.loadDeletedSessions(context),
            coverHashes = hashes
        )
    }

    private fun sha256(file: File): String = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
