package com.vsevolodganin.clicktrack.share

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.share_file_name
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.toFileName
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
}
