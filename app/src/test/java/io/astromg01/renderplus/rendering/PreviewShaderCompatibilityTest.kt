package io.astromg01.renderplus.rendering

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewShaderCompatibilityTest {
    @Test
    fun minimumGles2FragmentBudgetUsesCompatibilityLighting() {
        assertEquals(listOf(0), previewShaderLightCandidates(16))
        assertEquals(listOf(0), previewShaderLightCandidates(23))
    }

    @Test
    fun mediumFragmentBudgetTriesTwoLightsThenCompatibility() {
        assertEquals(listOf(2, 0), previewShaderLightCandidates(24))
        assertEquals(listOf(2, 0), previewShaderLightCandidates(31))
    }

    @Test
    fun higherFragmentBudgetTriesFourThenTwoThenCompatibility() {
        assertEquals(listOf(4, 2, 0), previewShaderLightCandidates(32))
        assertEquals(listOf(4, 2, 0), previewShaderLightCandidates(64))
    }
}
