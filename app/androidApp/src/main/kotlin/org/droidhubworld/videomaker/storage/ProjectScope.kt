package org.droidhubworld.videomaker.storage

import java.io.File

/**
 * Har project ka apna folder (`projects/<id>/`): uski inputs, kaam ki temp files aur output sab usi ke andar,
 * taaki dusre project ka data mix na ho aur project hatane par sab ek saath hat jaye.
 */
object ProjectScope {
    /** Args me jo path kisi project ke folder ke andar hai, us project ka folder. Na ho to null. */
    fun projectOf(paths: AppPaths, args: List<String>): File? {
        val root = paths.projects.canonicalFile
        for (a in args) {
            val f = runCatching { File(a).canonicalFile }.getOrNull() ?: continue
            if (!f.path.startsWith(root.path + File.separator)) continue
            val id = f.path.removePrefix(root.path + File.separator).substringBefore(File.separator)
            if (id.isNotEmpty()) return File(root, id)
        }
        return null
    }

    /** Chuni/paste ki hui file jo abhi common `inputs/` me hai, use is project ke `inputs/` me le jao (rename: copy nahi); naye args lautao. */
    fun adopt(paths: AppPaths, project: File, args: List<String>): List<String> {
        val common = paths.inputs.canonicalFile
        val mine = File(project, "inputs")
        return args.map { a ->
            val f = runCatching { File(a).canonicalFile }.getOrNull()
            if (f != null && f.isFile && f.parentFile == common) {
                mine.mkdirs()
                val dest = File(mine, f.name)
                if (f.renameTo(dest)) dest.path else f.copyTo(dest, overwrite = true).also { f.delete() }.path
            } else a
        }
    }

    /** Is project ki kaam ki temp jagah. */
    fun workDir(project: File, jobId: String) = File(project, "work/$jobId")

    /** Common `inputs/` me jo kisi project me nahi gayi (chuni par kaam shuru nahi hua), purani ho to hata do. */
    fun pruneStaleInputs(paths: AppPaths, olderThanMs: Long = 2 * 24 * 3600_000L, now: Long = System.currentTimeMillis()) {
        paths.inputs.listFiles().orEmpty().filter { it.isFile && now - it.lastModified() > olderThanMs }.forEach { it.delete() }
    }
}
