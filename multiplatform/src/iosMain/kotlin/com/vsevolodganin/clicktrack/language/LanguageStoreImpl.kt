package com.vsevolodganin.clicktrack.language

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults

@OptIn(DelicateCoroutinesApi::class)
@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class LanguageStoreImpl : LanguageStore {
    private val userDefaults = NSUserDefaults.standardUserDefaults

    override val appLanguage: MutableStateFlow<AppLanguage> = MutableStateFlow(storedAppLanguage)

    init {
        GlobalScope.launch(context = Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
            appLanguage.collect {
                storedAppLanguage = it
            }
        }
    }

    private var storedAppLanguage: AppLanguage
        set(value) {
            when (value) {
                AppLanguage.SYSTEM -> userDefaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
                AppLanguage.ENGLISH -> userDefaults.setObject(listOf(LANGUAGE_EN), APPLE_LANGUAGES_KEY)
                AppLanguage.RUSSIAN -> userDefaults.setObject(listOf(LANGUAGE_RU), APPLE_LANGUAGES_KEY)
            }
        }
        get() {
            val appDomain = NSBundle.mainBundle.bundleIdentifier?.let(userDefaults::persistentDomainForName)
            val appLanguages = appDomain?.get(APPLE_LANGUAGES_KEY) as? List<*>
            val language = (appLanguages?.firstOrNull() as? String)?.substringBefore('-')
            return when (language) {
                LANGUAGE_EN -> AppLanguage.ENGLISH
                LANGUAGE_RU -> AppLanguage.RUSSIAN
                else -> AppLanguage.SYSTEM
            }
        }

    private companion object {
        const val APPLE_LANGUAGES_KEY = "AppleLanguages"
        const val LANGUAGE_EN = "en"
        const val LANGUAGE_RU = "ru"
    }
}
