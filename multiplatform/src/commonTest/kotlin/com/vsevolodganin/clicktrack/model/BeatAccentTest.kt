package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals

class BeatAccentTest {

    @Test
    fun `given each accent when advancing then accents cycle from strong to weak to muted`() {
        val accents = BeatAccent.entries

        val next = accents.map { it.next() }

        assertEquals(listOf(BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.STRONG), next)
    }

    @Test
    fun `given fewer accents than beats when fitting then missing beats get defaults`() {
        val accents = listOf(BeatAccent.MUTED)

        val fitted = accents.fittedTo(3)

        assertEquals(listOf(BeatAccent.MUTED, BeatAccent.WEAK, BeatAccent.WEAK), fitted)
    }

    @Test
    fun `given no accents when fitting then first beat is strong`() {
        val accents = emptyList<BeatAccent>()

        val fitted = accents.fittedTo(2)

        assertEquals(listOf(BeatAccent.STRONG, BeatAccent.WEAK), fitted)
    }

    @Test
    fun `given more accents than beats when fitting then extra accents are dropped`() {
        val accents = listOf(BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.STRONG)

        val fitted = accents.fittedTo(2)

        assertEquals(listOf(BeatAccent.WEAK, BeatAccent.MUTED), fitted)
    }
}
