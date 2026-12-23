package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportsFolderImpl(
    private val savedExports: SavedExports,
    private val presenter: ExportPresenter,
) : ExportsFolder {

    override suspend fun isEmpty(): Boolean = savedExports.isEmpty()

    override suspend fun open(): ExportsFolder.Result = withContext(Dispatchers.Main) {
        presenter.showInFiles(savedExports.directory)
        ExportsFolder.Result.Opened
    }
}
