package org.vidcutter.android

import org.junit.Assert.*
import org.junit.Test

class ClipEditsTest {
    @Test fun selectionsHaveNoFiveClipLimit() {
        for (count in listOf(5, 6, 10, 25, 50, 100, 250)) {
            var clips = emptyList<Clip>()
            repeat(count) { i -> clips = ClipEdits.append(clips, i * 1000L, i * 1000L + 500, 300000) }
            assertEquals(count, clips.size)
            assertEquals(count * 500L, clips.sumOf { it.durationMs })
            assertEquals(clips, ClipEdits.unpack(ClipEdits.pack(clips)))
        }
    }
    @Test fun reorderingPreservesRanges() {
        val clips = listOf(Clip(0, 100), Clip(200, 300), Clip(400, 500))
        assertEquals(listOf(clips[1], clips[2], clips[0]), ClipEdits.move(clips, 0, 2))
        assertEquals(clips, ClipEdits.move(ClipEdits.move(clips, 0, 2), 2, 0))
    }
    @Test fun invalidSelectionsRejected() {
        for ((start, end) in listOf(-1L to 20L, 30L to 20L, 20L to 20L, 0L to 101L)) {
            assertThrows(IllegalArgumentException::class.java) { ClipEdits.append(emptyList(), start, end, 100) }
        }
    }
}
