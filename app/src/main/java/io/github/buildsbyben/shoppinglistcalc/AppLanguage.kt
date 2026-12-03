package io.github.buildsbyben.shoppinglistcalc

import android.app.Activity
import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

internal object AppLanguage {
    val supportedTags = listOf("en", "de", "fr", "it", "ja", "ru", "tr")
    private const val LANGUAGE_TAG = "language_tag"

    private fun preferences(context: Context) =
        context.getSharedPreferences("app_language", Context.MODE_PRIVATE)

    fun legacyTag(context: Context): String? =
        preferences(context).getString(LANGUAGE_TAG, null)?.takeIf { it in supportedTags }

    fun selectedTag(context: Context): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
    } else {
        legacyTag(context)
    }

    fun select(activity: Activity, tag: String?) {
        if (tag == selectedTag(activity)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.forLanguageTags(tag.orEmpty())
        } else {
            preferences(activity).edit().putString(LANGUAGE_TAG, tag).apply()
            activity.recreate()
        }
    }

    fun migrateLegacySelection(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val tag = legacyTag(context) ?: return
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        if (manager.applicationLocales.isEmpty) {
            manager.applicationLocales = LocaleList.forLanguageTags(tag)
        }
        preferences(context).edit().remove(LANGUAGE_TAG).apply()
    }
}

class ShoppingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.migrateLegacySelection(this)
    }
}

abstract class LocalizedActivity : Activity() {
    private var attachedLanguageTag: String? = null

    override fun attachBaseContext(newBase: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            attachedLanguageTag = AppLanguage.legacyTag(newBase)
        }
        val localizedContext = attachedLanguageTag?.let { tag ->
            val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(tag)) }
            newBase.createConfigurationContext(configuration)
        }
        super.attachBaseContext(localizedContext ?: newBase)
    }

    protected fun needsLanguageRefresh(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
        attachedLanguageTag != AppLanguage.legacyTag(this)
}
