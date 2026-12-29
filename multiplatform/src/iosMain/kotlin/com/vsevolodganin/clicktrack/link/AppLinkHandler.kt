package com.vsevolodganin.clicktrack.link

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.export.InAppExportImpl
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.share.SharedFilesImpl
import com.vsevolodganin.clicktrack.utils.decompose.resetTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(MainControllerScope::class)
@Inject
class AppLinkHandler(
    private val appLinks: AppLinks,
    private val navigation: ScreenStackNavigation,
    private val inAppExport: InAppExportImpl,
    private val sharedFiles: SharedFilesImpl,
) {
    suspend fun handleLinks() = appLinks.opened.collect(::handle)

    private fun handle(link: AppLink) {
        when (link) {
            is AppLink.File -> sharedFiles.open(link.url)
            is AppLink.Export -> {
                navigation.resetTo(ScreenConfiguration.PlayClickTrack(link.id))
                when {
                    link.fileName != null -> inAppExport.restore(link.id, link.fileName)
                    link.id !in inAppExport.states.value -> inAppExport.start(link.id)
                }
                inAppExport.openSheet(link.id)
            }
            is AppLink.Playable -> when (val id = link.id) {
                is ClickTrackId.Database -> navigation.resetTo(ScreenConfiguration.PlayClickTrack(id))
                is ClickTrackId.Opened -> navigation.resetTo(ScreenConfiguration.OpenedFile)
                is ClickTrackId.Builtin -> navigation.resetTo(ScreenConfiguration.Metronome)
                TwoLayerPolyrhythmId -> navigation.resetTo(ScreenConfiguration.Polyrhythms)
            }
        }
    }
}
