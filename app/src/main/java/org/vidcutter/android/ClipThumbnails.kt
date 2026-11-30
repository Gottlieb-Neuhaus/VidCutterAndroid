package org.vidcutter.android

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Bounded, per-source cache. Decode only requested frames, off the UI thread. */
internal class ClipThumbnails(context: Context, private val source: Uri) {
    private val appContext = context.applicationContext
    private val lock = Mutex()
    private val cache = LruCache<Long, Bitmap>(64)

    suspend fun frame(clip: Clip): Bitmap? = withContext(Dispatchers.IO) {
        val timeUs = (clip.startMs + clip.durationMs / 2) * 1000
        lock.withLock {
            cache.get(timeUs)?.let { return@withLock it }
            val bitmap = try {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, source)
                    if (Build.VERSION.SDK_INT >= 27) {
                        retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST, 160, 120)
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)?.let {
                            val scale = minOf(160f / it.width, 120f / it.height, 1f)
                            val resized = Bitmap.createScaledBitmap(it, (it.width * scale).toInt().coerceAtLeast(1),
                                (it.height * scale).toInt().coerceAtLeast(1), true)
                            if (resized !== it) it.recycle()
                            resized
                        }
                    }
                } finally {
                    retriever.release()
                }
            } catch (_: Exception) {
                null
            }
            bitmap?.also { cache.put(timeUs, it) }
        }
    }
}
