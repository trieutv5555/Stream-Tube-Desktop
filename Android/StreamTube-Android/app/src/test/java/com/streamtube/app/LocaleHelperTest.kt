package com.streamtube.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class LocaleHelperTest {
    @Test
    fun legacyAndroidAppliesAndRestoresTheSelectedLocale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("app_locale", Context.MODE_PRIVATE).edit().clear().commit()

        LocaleHelper.setLanguage(context, "vi")
        val vietnamese = LocaleHelper.wrap(context)
        assertEquals("vi", vietnamese.resources.configuration.locales[0].language)
        assertEquals("vi", Locale.getDefault().language)

        val deviceLanguage = context.resources.configuration.locales[0].language
        LocaleHelper.setLanguage(context, "")
        LocaleHelper.wrap(context)
        assertEquals(deviceLanguage, Locale.getDefault().language)
    }
}
