package com.vsevolodganin.clicktrack.link

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import kotlin.test.Test
import kotlin.test.assertEquals

class AppLinksTest {
    @Test
    fun `given every kind of link when converting to url and back then the link is the same`() {
        val links = listOf(
            AppLink.Export(ClickTrackId.Database(3)),
            AppLink.Export(ClickTrackId.Database(4), fileName = "Песня 100% 2.m4a"),
            AppLink.File("file:///private/var/Song.clicktrack.json"),
            AppLink.Playable(ClickTrackId.Database(7)),
            AppLink.Playable(ClickTrackId.Opened(2)),
            AppLink.Playable(ClickTrackId.Builtin.Metronome),
            AppLink.Playable(TwoLayerPolyrhythmId),
        )

        val parsed = links.map { parseAppLink(it.toUrl()) }

        assertEquals<List<AppLink?>>(links, parsed)
    }

    @Test
    fun `given foreign or malformed urls when parsing then there is no link`() {
        val urls = listOf("https://example.com/export/1", "clicktrack://export", "clicktrack://export/abc", "clicktrack://unknown/1")

        val parsed = urls.mapNotNull(::parseAppLink)

        assertEquals(emptyList(), parsed)
    }
}
