package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

interface StringResolver {
    suspend fun resolve(resource: StringResource): String
}

@ContributesBinding(ApplicationScope::class)
@Inject
class ComposeStringResolver : StringResolver {
    override suspend fun resolve(resource: StringResource): String = getString(resource)
}
