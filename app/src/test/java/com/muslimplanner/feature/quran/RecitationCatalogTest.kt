package com.muslimplanner.feature.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecitationCatalogTest {
    @Test
    fun `contains exactly 30 short surahs and all surahs are within 20 minutes`() {
        assertEquals(30, RecitationCatalog.shortSurahs.size)
        assertTrue(RecitationCatalog.extendedUnderTwentyMin.isNotEmpty())
        assertEquals(
            RecitationCatalog.all.size,
            RecitationCatalog.all.map(Recitation::surahNumber).distinct().size,
        )
        assertTrue(RecitationCatalog.all.all { it.durationSeconds in 1..RecitationCatalog.MAX_DURATION_SECONDS })
        assertTrue(RecitationCatalog.all.all { it.audioUrl.startsWith("https://") && it.audioUrl.endsWith(".mp3") })
    }
}
