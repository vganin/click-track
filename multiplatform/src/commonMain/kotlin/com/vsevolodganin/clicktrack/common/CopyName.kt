package com.vsevolodganin.clicktrack.common

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_copy_suffix

suspend fun StringResolver.copyName(name: String): String = "$name ${resolve(Res.string.general_copy_suffix)}"
