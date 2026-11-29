package org.vidcutter.android

/** Ordered, non-destructive selections in source time, with millisecond precision. */
data class Clip(val startMs: Long, val endMs: Long) {
    init { require(startMs >= 0 && endMs > startMs) }
    val durationMs: Long get() = endMs - startMs
}

object ClipEdits {
    fun append(clips: List<Clip>, startMs: Long, endMs: Long, durationMs: Long): List<Clip> {
        require(durationMs > 0 && startMs >= 0 && endMs > startMs && endMs <= durationMs)
        return clips + Clip(startMs, endMs)
    }
    fun move(clips: List<Clip>, from: Int, to: Int): List<Clip> {
        require(from in clips.indices && to in clips.indices)
        return clips.toMutableList().apply { add(to, removeAt(from)) }
    }
    fun pack(clips: List<Clip>): LongArray =
        clips.flatMap { listOf(it.startMs, it.endMs) }.toLongArray()
    fun unpack(bounds: LongArray): List<Clip> {
        require(bounds.size % 2 == 0)
        return bounds.toList().chunked(2).map { Clip(it[0], it[1]) }
    }
}
