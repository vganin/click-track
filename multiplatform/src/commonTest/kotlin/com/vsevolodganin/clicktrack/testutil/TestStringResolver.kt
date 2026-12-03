package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.common.StringResolver
import org.jetbrains.compose.resources.StringResource

class TestStringResolver : StringResolver {
    override suspend fun resolve(resource: StringResource): String = resource.key
}
