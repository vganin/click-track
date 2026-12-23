package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.export.ExportsFolder
import kotlinx.coroutines.flow.MutableStateFlow

class FakeExportsFolder(
    var isEmpty: Boolean = true,
    var result: ExportsFolder.Result = ExportsFolder.Result.Opened,
) : ExportsFolder {
    val openCount = MutableStateFlow(0)

    override suspend fun isEmpty(): Boolean = isEmpty

    override suspend fun open(): ExportsFolder.Result {
        openCount.value++
        return result
    }
}
