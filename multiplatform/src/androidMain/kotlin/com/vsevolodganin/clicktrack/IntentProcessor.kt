package com.vsevolodganin.clicktrack

import android.app.Application
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.share.SharedFilesImpl
import com.vsevolodganin.clicktrack.utils.decompose.resetTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(MainControllerScope::class)
@Inject
class IntentProcessor(
    private val navigation: ScreenStackNavigation,
    @Suppress("Unused") // FIXME: Workaround for shortcuts navigation bug.
    // By requesting stack state, we force it to subscribe to navigation
    private val stackState: ScreenStackState,
    private val inAppExport: InAppExport,
    private val sharedFiles: SharedFilesImpl,
) {
    fun process(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_CREATE_DOCUMENT -> intent.file()?.let(sharedFiles::save)
            Intent.ACTION_SEND -> openFile(intent)
            Intent.ACTION_VIEW -> {
                when (intent.getStringExtra(Extras.DESTINATION)) {
                    null -> openFile(intent)
                    Extras.DESTINATION_OPENED_FILE -> navigate(ScreenConfiguration.OpenedFile)
                    Extras.DESTINATION_CLICK_TRACK -> navigate(ScreenConfiguration.PlayClickTrack(intent.clickTrackId()))
                    Extras.DESTINATION_EXPORT -> {
                        val clickTrackId = intent.clickTrackId()
                        navigate(ScreenConfiguration.PlayClickTrack(clickTrackId))
                        if (clickTrackId in inAppExport.states.value) inAppExport.openSheet(clickTrackId)
                    }
                    Extras.DESTINATION_POLYRHYTHMS -> navigate(ScreenConfiguration.Polyrhythms)
                    Extras.DESTINATION_METRONOME -> navigate(ScreenConfiguration.Metronome)
                }
            }
        }
    }

    private fun openFile(intent: Intent) {
        intent.file()?.let { sharedFiles.open(it.toString()) }
    }

    private fun Intent.file(): Uri? {
        val isReopenedFromRecents = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val uri = if (action == Intent.ACTION_SEND) IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java) else data
        return uri?.takeIf { !isReopenedFromRecents && it.scheme == ContentResolver.SCHEME_CONTENT }
    }

    private fun navigate(configuration: ScreenConfiguration) {
        inAppExport.closeSheet()
        navigation.resetTo(configuration)
    }

    private fun Intent.clickTrackId(): ClickTrackId.Database {
        return getLongExtra(Extras.CLICK_TRACK_ID, -1L)
            .takeIf { it >= 0 }
            ?.let(ClickTrackId::Database)
            ?: throw IllegalArgumentException("No ${Extras.CLICK_TRACK_ID} supplied")
    }
}

@Inject
class IntentFactory(private val application: Application) {
    fun navigate(id: ClickTrackId): Intent? {
        return when (id) {
            is ClickTrackId.Database -> navigateClickTrack(id)
            is ClickTrackId.Opened -> navigateOpenedFile()
            ClickTrackId.Builtin.Metronome -> navigateMetronome()
            is ClickTrackId.Builtin.ClickSoundsTest -> null
        }
    }

    fun navigateClickTrack(id: ClickTrackId.Database): Intent = navigateClickTrack(Extras.DESTINATION_CLICK_TRACK, id)

    fun navigateExport(id: ClickTrackId.Database): Intent = navigateClickTrack(Extras.DESTINATION_EXPORT, id)

    private fun navigateClickTrack(destination: String, id: ClickTrackId.Database): Intent {
        return Intent(application, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$URI_PREFIX$destination/${id.value}".toUri()
            putExtra(Extras.DESTINATION, destination)
            putExtra(Extras.CLICK_TRACK_ID, id.value)
        }
    }

    fun navigatePolyrhythms(): Intent {
        return Intent(application, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$URI_PREFIX${Extras.DESTINATION_POLYRHYTHMS}".toUri()
            putExtra(Extras.DESTINATION, Extras.DESTINATION_POLYRHYTHMS)
        }
    }

    private fun navigateOpenedFile(): Intent {
        return Intent(application, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$URI_PREFIX${Extras.DESTINATION_OPENED_FILE}".toUri()
            putExtra(Extras.DESTINATION, Extras.DESTINATION_OPENED_FILE)
        }
    }

    fun navigateMetronome(): Intent {
        return Intent(application, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$URI_PREFIX${Extras.DESTINATION_METRONOME}".toUri()
            putExtra(Extras.DESTINATION, Extras.DESTINATION_METRONOME)
        }
    }

    private companion object {
        const val URI_PREFIX = "clicktrack:"
    }
}

private object Extras {
    const val DESTINATION = "destination"
    const val DESTINATION_CLICK_TRACK = "click_track"
    const val DESTINATION_EXPORT = "export"
    const val DESTINATION_POLYRHYTHMS = "polyrhythms"
    const val DESTINATION_METRONOME = "metronome"
    const val DESTINATION_OPENED_FILE = "opened_file"
    const val CLICK_TRACK_ID = "click_track_id"
}
