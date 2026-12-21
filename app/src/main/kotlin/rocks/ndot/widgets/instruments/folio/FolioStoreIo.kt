package rocks.ndot.widgets.instruments.folio

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File

internal object FolioStoreIo {
    private fun file(context: Context) = AtomicFile(File(context.filesDir, "folio_store.json"))
    fun read(context: Context): JSONObject {
        val base = File(context.filesDir, "folio_store.json")
        if (!base.exists() && !File(base.path + ".bak").exists()) return JSONObject()
        return file(context).openRead().bufferedReader().use { JSONObject(it.readText()) }
    }
    fun write(context: Context, root: JSONObject) {
        val atomic = file(context)
        val stream = atomic.startWrite()
        try {
            stream.write(root.toString().toByteArray(Charsets.UTF_8))
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }
}
