package com.atlas.fusion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCatalogTest {
    @Test
    fun catalogContainsThreeTextTiersAndVisionPair() {
        val models = ModelCatalog.builtIn
        assertEquals(4, models.size)
        assertEquals(listOf("LOW", "MEDIUM · RECOMMENDED", "HIGH · HEAVY", "VISION"), models.map { it.tier })
        assertEquals(3, models.count { it.kind == ModelKind.TEXT })
        val vision = models.first { it.kind == ModelKind.VISION }
        assertNotNull(vision.mmprojFile)
        assertNotNull(vision.mmprojUrl)
        assertTrue(vision.totalBytes > vision.modelBytes)
    }

    @Test
    fun heavyModelUsesShortContextAndDisplaysWarning() {
        val heavy = ModelCatalog.builtIn.first { it.id == "qwen3-8b-q4" }
        assertTrue(heavy.contextSize <= 2048)
        assertNotNull(heavy.memoryWarning)
    }
}
