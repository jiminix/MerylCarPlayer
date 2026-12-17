package com.nik.roadplayer

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.util.zip.ZipInputStream

// Full restoration is staged while the app runs, then applied in the new process,
// before repositories, the playback service or SharedPreferences are opened.
class MerylAudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MerylRestore.applyPending(this)
    }
}

internal object MerylRestore {
    private val roots = listOf("files", "shared_prefs")
    private const val PENDING = "meryl_restore_pending"
    private const val STAGING = "meryl_restore_staging"
    private const val RESULT = "meryl_restore_result.txt"

    fun lastResult(context: Context): String =
        runCatching { File(context.noBackupFilesDir, RESULT).readText() }.getOrDefault("")

    private fun report(context: Context, message: String) {
        runCatching { File(context.noBackupFilesDir, RESULT).writeText(message) }
    }

    private fun move(source: File, target: File) {
        check(source.exists()) { "Source absente : ${source.name}" }
        check(!target.exists()) { "Destination déjà présente : ${target.name}" }
        target.parentFile?.mkdirs()
        check(source.renameTo(target)) { "Déplacement impossible : ${source.name}" }
    }

    @Synchronized
    fun stage(context: Context, uri: Uri): Int {
        val privateRoot = context.noBackupFilesDir
        val pending = File(privateRoot, PENDING)
        check(!pending.exists()) { "Une restauration est déjà prête. Force l’arrêt puis rouvre l’application." }
        val staging = File(privateRoot, STAGING)
        if (staging.exists()) check(staging.deleteRecursively()) { "Impossible de nettoyer la préparation" }
        check(staging.mkdirs()) { "Impossible de préparer la restauration" }
        val counts = mutableMapOf("files" to 0, "shared_prefs" to 0)
        val seen = hashSetOf<String>()
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val parts = entry.name.replace('\\', '/').trimEnd('/').split('/')
                        if (parts.firstOrNull() in roots) {
                            require(parts.none { it.isBlank() || it == "." || it == ".." }) { "Chemin interdit dans le ZIP" }
                            if (!entry.isDirectory && parts.size > 1) {
                                val rootName = parts.first()
                                val relative = parts.drop(1).joinToString("/")
                                val validPreference = rootName != "shared_prefs" ||
                                    (parts.size == 2 && relative.endsWith(".xml"))
                                if (validPreference && relative != "merylcarplayer_test_crash.txt") {
                                    val target = File(staging, parts.joinToString("/"))
                                    require(target.canonicalPath.startsWith(staging.canonicalPath + File.separator))
                                    require(seen.add(target.canonicalPath)) { "Entrée en double dans le ZIP" }
                                    target.parentFile?.mkdirs()
                                    target.outputStream().use { output -> zip.copyTo(output) }
                                    counts[rootName] = counts.getValue(rootName) + 1
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Archive inaccessible")
            require(counts.values.all { it > 0 }) {
                "Choisis une sauvegarde générale ZIP contenant les dossiers files et shared_prefs, pas un ZIP de projet Studio."
            }
            move(staging, pending)
            val total = counts.values.sum()
            report(context, "$total fichiers prêts à restaurer au prochain démarrage complet.")
            return total
        } catch (e: Exception) {
            staging.deleteRecursively()
            throw e
        }
    }

    // Directory renames take place on the same private filesystem. The old
    // directories are kept in a rollback folder, never silently deleted.
    @Synchronized
    fun applyPending(context: Context) {
        val pending = File(context.noBackupFilesDir, PENDING)
        if (!pending.isDirectory) return
        val previous = File(pending, "previous").apply { mkdirs() }
        val dataRoot = File(context.applicationInfo.dataDir)
        try {
            for (name in roots) {
                val staged = File(pending, name)
                val target = File(dataRoot, name)
                val old = File(previous, name)
                if (old.exists() && !staged.exists() && target.exists()) continue
                check(staged.isDirectory) { "Dossier de sauvegarde absent : $name" }
                if (!old.exists()) {
                    if (!target.exists()) check(target.mkdirs()) { "Dossier inaccessible : $name" }
                    move(target, old)
                }
                check(!target.exists()) { "Restauration interrompue : $name" }
                move(staged, target)
            }
            val archived = File(context.noBackupFilesDir, "meryl_restore_previous_" + System.currentTimeMillis())
            move(pending, archived)
            report(context, "Restauration V1.40 terminée. Les données précédentes de Meryl Car Audio + sont conservées dans une sauvegarde privée.")
        } catch (e: Exception) {
            var rollbackOK = true
            for (name in roots.asReversed()) {
                val old = File(previous, name)
                val staged = File(pending, name)
                val target = File(dataRoot, name)
                if (old.exists()) {
                    try {
                        if (target.exists()) {
                            check(!staged.exists()) { "État de restauration inattendu" }
                            move(target, staged)
                        }
                        move(old, target)
                    } catch (rollback: Exception) {
                        rollbackOK = false
                        Log.e("MerylRestore", "Rollback failed", rollback)
                    }
                }
            }
            if (rollbackOK) {
                runCatching { move(pending, File(context.noBackupFilesDir, "meryl_restore_failed_" + System.currentTimeMillis())) }
                report(context, "Restauration interrompue ; données précédentes conservées : ${e.message}")
            } else {
                report(context, "Restauration interrompue : sauvegarde de sécurité conservée. Ne supprime pas l'application.")
                // Do not open repositories against a partially restored dataset.
                throw IllegalStateException("Restauration incomplète ; redémarrage nécessaire", e)
            }
            Log.e("MerylRestore", "Restore failed", e)
        }
    }
}
