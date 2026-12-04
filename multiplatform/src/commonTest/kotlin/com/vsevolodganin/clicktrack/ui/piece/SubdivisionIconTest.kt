package com.vsevolodganin.clicktrack.ui.piece

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.displaced_quarter
import clicktrack.multiplatform.generated.resources.eighth
import clicktrack.multiplatform.generated.resources.half_triplet
import clicktrack.multiplatform.generated.resources.quarter_quintuplet
import clicktrack.multiplatform.generated.resources.thirty_second
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SubdivisionIconTest {

    @Test
    fun `given quarter note beat when straight eighths are chosen then eighth icon is shown`() {
        val timeSignature = TimeSignature(4, 4)

        val icon = subdivisionIcon(NotePattern.STRAIGHT_X2, timeSignature)

        assertEquals(Res.drawable.eighth, icon)
    }

    @Test
    fun `given eighth note beat when four straight notes per beat are chosen then thirty second icon is shown`() {
        val timeSignature = TimeSignature(6, 8)

        val icon = subdivisionIcon(NotePattern.STRAIGHT_X4, timeSignature)

        assertEquals(Res.drawable.thirty_second, icon)
    }

    @Test
    fun `given whole note beat when single triplet is chosen then half triplet icon is shown`() {
        val timeSignature = TimeSignature(2, 1)

        val icon = subdivisionIcon(NotePattern.TRIPLET_X1, timeSignature)

        assertEquals(Res.drawable.half_triplet, icon)
    }

    @Test
    fun `given half note beat when single quintuplet is chosen then quarter quintuplet icon is shown`() {
        val timeSignature = TimeSignature(2, 2)

        val icon = subdivisionIcon(NotePattern.QUINTUPLET_X1, timeSignature)

        assertEquals(Res.drawable.quarter_quintuplet, icon)
    }

    @Test
    fun `given quarter note beat when single displaced note is chosen then displaced quarter icon is shown`() {
        val timeSignature = TimeSignature(3, 4)

        val icon = subdivisionIcon(NotePattern.DISPLACED_X1, timeSignature)

        assertEquals(Res.drawable.displaced_quarter, icon)
    }

    @Test
    fun `given sixteenth note beat when subdivision finer than thirty second is chosen then no icon is shown`() {
        val timeSignature = TimeSignature(4, 16)

        val icon = subdivisionIcon(NotePattern.STRAIGHT_X8, timeSignature)

        assertNull(icon)
    }
}
