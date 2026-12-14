package com.iraqipersian.translator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationOutputPolicyTest {
    @Test
    fun detectsAnExactEcho() {
        assertTrue(TranslationOutputPolicy.isUnchanged("سلام", "سلام"))
    }

    @Test
    fun detectsEchoDespiteUnicodeAndWhitespaceDifferences() {
        assertTrue(TranslationOutputPolicy.isUnchanged("  می‌روم  ", "می‌روم"))
    }

    @Test
    fun acceptsAChangedTranslation() {
        assertFalse(TranslationOutputPolicy.isUnchanged("شلونك؟", "حالت چطوره؟"))
    }

    @Test
    fun doesNotTreatBlankOutputAsAnEcho() {
        assertFalse(TranslationOutputPolicy.isUnchanged("سلام", ""))
    }
}
