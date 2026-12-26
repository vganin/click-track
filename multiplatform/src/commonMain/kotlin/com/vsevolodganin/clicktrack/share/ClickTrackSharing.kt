package com.vsevolodganin.clicktrack.share

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.share_file_name
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

@Inject
class ClickTrackSharing(
    private val clickTrackRepository: ClickTrackRepository,
    private val fileFormat: ClickTrackFileFormat,
    private val sharedFiles: SharedFiles,
    private val stringResolver: StringResolver,
) {
    suspend fun share(ids: Collection<ClickTrackId.Database>) {
        val clickTracks = clickTrackRepository.getAll().first().filter { it.id in ids }.map { it.value }
        if (clickTracks.isEmpty()) return
        val name = clickTracks.singleOrNull()?.name ?: stringResolver.resolve(Res.string.share_file_name)
        sharedFiles.share(name = "${name.toFileName()}.clicktrack.json", text = fileFormat.encode(clickTracks))
    }

    private fun String.toFileName(): String {
        return map { if (it in FORBIDDEN_FILE_NAME_CHARACTERS || it.isISOControl()) '_' else it }
            .joinToString("")
            .take(MAX_FILE_NAME_LENGTH)
            .trimEnd { it.isHighSurrogate() || it.isWhitespace() || it == '.' }
            .trimStart { it.isWhitespace() || it == '.' }
            .ifEmpty { DEFAULT_FILE_NAME }
    }

    private companion object {
        const val DEFAULT_FILE_NAME = "Click Track"
        const val MAX_FILE_NAME_LENGTH = 80
        const val FORBIDDEN_FILE_NAME_CHARACTERS = "\\/:*?\"<>|"
    }
}
