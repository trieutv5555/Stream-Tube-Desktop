package com.streamtube.app.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwipeVertical
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.streamtube.app.AppContainer
import com.streamtube.app.R
import com.streamtube.app.BuildConfig
import com.streamtube.app.data.backup.FullBackup
import com.streamtube.app.data.backup.SubscriptionFormats
import com.streamtube.app.data.prefs.ACCENTS
import com.streamtube.app.data.prefs.AppSettings
import com.streamtube.app.data.prefs.K
import com.streamtube.app.data.prefs.SbCategory
import com.streamtube.app.data.prefs.SegmentAction
import com.streamtube.app.data.services.SponsorBlock
import com.streamtube.app.ui.AppActions
import com.streamtube.app.ui.LocalActions
import com.streamtube.app.ui.LocalContainer
import com.streamtube.app.ui.LocalSettings
import com.streamtube.app.ui.components.AppLogo
import com.streamtube.app.ui.components.BackTopBar
import com.streamtube.app.ui.components.StateMessage
import com.streamtube.app.ui.theme.StreamTubeTheme
import com.streamtube.app.util.Format
import com.streamtube.app.util.speed
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsCategory(val key: String, val title: String, val summary: String, val icon: ImageVector)

private fun settingsCategories(context: Context) = listOf(
    SettingsCategory("general", context.getString(R.string.settings_category_general), context.getString(R.string.settings_category_general_summary), Icons.Outlined.Palette),
    SettingsCategory("content", context.getString(R.string.settings_category_content), context.getString(R.string.settings_category_content_summary), Icons.Outlined.Visibility),
    SettingsCategory("player", context.getString(R.string.settings_category_player), context.getString(R.string.settings_category_player_summary), Icons.Outlined.PlayCircle),
    SettingsCategory("gestures", context.getString(R.string.settings_category_gestures), context.getString(R.string.settings_category_gestures_summary), Icons.Outlined.SwipeVertical),
    SettingsCategory("captions", context.getString(R.string.settings_category_captions), context.getString(R.string.settings_category_captions_summary), Icons.Outlined.ClosedCaption),
    SettingsCategory("shorts", context.getString(R.string.settings_category_shorts), context.getString(R.string.settings_category_shorts_summary), com.streamtube.app.ui.icons.AppIcons.ShortsOutlined),
    SettingsCategory("sponsorblock", context.getString(R.string.settings_category_sponsorblock), context.getString(R.string.settings_category_sponsorblock_summary), Icons.Outlined.Block),
    SettingsCategory("ryd", context.getString(R.string.settings_category_ryd), context.getString(R.string.settings_category_ryd_summary), Icons.Outlined.ThumbDown),
    SettingsCategory("dearrow", context.getString(R.string.settings_category_dearrow), context.getString(R.string.settings_category_dearrow_summary), Icons.Outlined.Title),
    SettingsCategory("downloads", context.getString(R.string.settings_category_downloads), context.getString(R.string.settings_category_downloads_summary), Icons.Outlined.Download),
    SettingsCategory("privacy", context.getString(R.string.settings_category_privacy), context.getString(R.string.settings_category_privacy_summary), Icons.Outlined.PrivacyTip),
    SettingsCategory("backup", context.getString(R.string.settings_category_backup), context.getString(R.string.settings_category_backup_summary), Icons.Outlined.FileUpload),
    SettingsCategory("network", context.getString(R.string.settings_category_network), context.getString(R.string.settings_category_network_summary), Icons.Outlined.Lan),
    SettingsCategory("about", context.getString(R.string.settings_category_about), context.getString(R.string.settings_category_about_summary), Icons.Outlined.Info),
)

private val QUALITIES = listOf(0 to "Auto", 2160 to "2160p (4K)", 1440 to "1440p", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p", 240 to "240p", 144 to "144p")
private val DL_QUALITIES = listOf(2160 to "2160p (4K)", 1440 to "1440p", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")
private val LANGUAGES = listOf(
    "" to "", "en" to "English", "es" to "Español", "fr" to "Français", "de" to "Deutsch", "it" to "Italiano",
    "pt" to "Português", "ru" to "Русский", "uk" to "Українська", "pl" to "Polski", "nl" to "Nederlands", "tr" to "Türkçe",
    "ar" to "العربية", "hi" to "हिन्दी", "ja" to "日本語", "ko" to "한국어", "zh-CN" to "中文 (简体)", "zh-TW" to "中文 (繁體)",
    "id" to "Bahasa Indonesia", "vi" to "Tiếng Việt", "th" to "ไทย",
)
private val REGION_CODES = listOf(
    "", "US", "GB", "IN", "CA", "AU", "DE", "FR", "ES", "IT", "NL", "PL", "SE", "BR", "MX",
    "AR", "JP", "KR", "TW", "RU", "UA", "TR", "ID", "PH", "VN", "TH", "EG", "SA", "ZA", "NG",
)

/** What a settings page needs to change things. */
class SettingsEnv(
    val c: AppContainer,
    val actions: AppActions,
    val scope: CoroutineScope,
    val context: Context,
    val pickImport: () -> Unit,
    val pickRestore: () -> Unit,
    val export: (ExportKind) -> Unit,
) {
    fun <T> set(key: Preferences.Key<T>, value: T) { scope.launch { c.settings.set(key, value) } }
    fun copy(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) actions.toast("$label copied")
    }
}

enum class ExportKind(val fileName: String, val mime: String) {
    NewPipe("newpipe_subscriptions.json", "application/json"),
    Opml("subscriptions.opml", "text/x-opml"),
    Takeout("subscriptions.csv", "text/csv"),
    Full("streamtube_backup.json", "application/json"),
}

private fun qualityIndex(list: List<Pair<Int, String>>, v: Int) = list.indexOfFirst { it.first == v }.coerceAtLeast(0)
private fun <T> idx(list: List<Pair<T, String>>, v: T) = list.indexOfFirst { it.first == v }.coerceAtLeast(0)

/** Settings items of one category, built from the current settings. */
fun categoryItems(key: String, s: AppSettings, env: SettingsEnv): List<PrefItem> = when (key) {
    "general" -> generalItems(s, env)
    "content" -> contentItems(s, env)
    "player" -> playerItems(s, env)
    "gestures" -> gestureItems(s, env)
    "captions" -> captionItems(s, env)
    "shorts" -> shortsItems(s, env)
    "sponsorblock" -> sponsorBlockItems(s, env)
    "ryd" -> rydItems(s, env)
    "dearrow" -> deArrowItems(s, env)
    "downloads" -> downloadItems(s, env)
    "privacy" -> privacyItems(s, env)
    "backup" -> backupItems(env)
    "network" -> networkItems(s, env)
    "about" -> aboutItems(s, env)
    else -> emptyList()
}

private fun generalItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val context = e.context
    val appLocale = context.resources.configuration.locales[0]
    val themes = listOf("system" to e.context.getString(R.string.settings_extra_001), "light" to e.context.getString(R.string.settings_extra_002), "dark" to e.context.getString(R.string.settings_extra_003))
    val starts = listOf("home" to e.context.getString(R.string.settings_extra_004), "shorts" to e.context.getString(R.string.settings_extra_005), "subscriptions" to e.context.getString(R.string.settings_extra_006), "library" to e.context.getString(R.string.settings_extra_007))
    val columns = listOf(0 to e.context.getString(R.string.settings_extra_008), 1 to e.context.getString(R.string.settings_extra_009), 2 to e.context.getString(R.string.settings_extra_010), 3 to e.context.getString(R.string.settings_extra_011), 4 to e.context.getString(R.string.settings_extra_012))
    return listOf(
        PrefItem.Group(e.context.getString(R.string.settings_001)),
        PrefItem.Choice(e.context.getString(R.string.settings_002), themes.map { it.second }, idx(themes, s.theme)) { e.set(K.theme, themes[it].first) },
        PrefItem.Toggle(e.context.getString(R.string.settings_003), e.context.getString(R.string.settings_004), e.context.getString(R.string.settings_005), s.amoled, enabled = s.theme != "light") { e.set(K.amoled, it) },
        PrefItem.Toggle(
            e.context.getString(R.string.settings_006), e.context.getString(R.string.settings_007), e.context.getString(R.string.settings_008),
            s.dynamicColor, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        ) { e.set(K.dynamicColor, it) },
        PrefItem.Custom(e.context.getString(R.string.settings_009), ACCENTS.joinToString(" ") { it.second }) {
            AccentPicker(ACCENTS, s.accent, enabled = !s.dynamicColor) { e.set(K.accent, it) }
        },
        PrefItem.Toggle(e.context.getString(R.string.settings_010), e.context.getString(R.string.settings_011), e.context.getString(R.string.settings_012), s.roundedThumbnails) { e.set(K.roundedThumbnails, it) },
        PrefItem.Group(e.context.getString(R.string.settings_013)),
        PrefItem.Choice(e.context.getString(R.string.settings_014), starts.map { it.second }, idx(starts, s.startPage), description = e.context.getString(R.string.settings_015)) { e.set(K.startPage, starts[it].first) },
        PrefItem.Choice(e.context.getString(R.string.settings_016), columns.map { it.second }, idx(columns, s.gridColumns), description = e.context.getString(R.string.settings_017)) { e.set(K.gridColumns, columns[it].first) },
        PrefItem.Toggle(e.context.getString(R.string.settings_018), e.context.getString(R.string.settings_019), e.context.getString(R.string.settings_020), s.showNavLabels) { e.set(K.showNavLabels, it) },
        PrefItem.Group(e.context.getString(R.string.settings_language_group)),
        PrefItem.Action(
            e.context.getString(R.string.settings_app_language),
            e.context.getString(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) R.string.settings_app_language_picker else R.string.settings_app_language_system),
            icon = Icons.Outlined.Translate,
            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val uri = Uri.fromParts("package", context.packageName, null)
                try {
                    context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, uri))
                } catch (_: ActivityNotFoundException) {
                    e.actions.toast(e.context.getString(R.string.settings_app_language_unavailable))
                }
            }
        },
        PrefItem.Choice(
            e.context.getString(R.string.settings_youtube_language),
            LANGUAGES.map { (code, name) -> if (code.isEmpty()) e.context.getString(R.string.settings_device_language) else name },
            idx(LANGUAGES, s.contentLanguage), description = e.context.getString(R.string.settings_youtube_language_summary),
            icon = Icons.Outlined.Translate,
        ) { e.set(K.contentLanguage, LANGUAGES[it].first) },
        PrefItem.Choice(
            e.context.getString(R.string.settings_region),
            REGION_CODES.map { code ->
                if (code.isEmpty()) e.context.getString(R.string.settings_automatic)
                else Locale.Builder().setRegion(code).build().getDisplayCountry(appLocale)
            },
            REGION_CODES.indexOf(s.region).coerceAtLeast(0), description = e.context.getString(R.string.settings_region_summary),
            icon = Icons.Outlined.Public,
        ) { e.set(K.region, REGION_CODES[it]) },
    )
}

private fun contentItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val feeds = listOf("foryou" to e.context.getString(R.string.settings_extra_013), "subscriptions" to e.context.getString(R.string.settings_extra_014))
    return listOf(
        PrefItem.Group(e.context.getString(R.string.settings_021)),
        PrefItem.Choice(
            e.context.getString(R.string.settings_022), feeds.map { it.second }, idx(feeds, s.homeFeed),
            optionDescriptions = listOf(e.context.getString(R.string.settings_023), e.context.getString(R.string.settings_024)),
        ) { e.set(K.homeFeed, feeds[it].first) },
        PrefItem.Toggle(e.context.getString(R.string.settings_025), e.context.getString(R.string.settings_026), e.context.getString(R.string.settings_027), s.hideExplore) { e.set(K.hideExplore, it) },
        PrefItem.Group(e.context.getString(R.string.settings_028)),
        PrefItem.Toggle(e.context.getString(R.string.settings_029), e.context.getString(R.string.settings_030), e.context.getString(R.string.settings_031), s.hideShorts) { e.set(K.hideShorts, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_032), e.context.getString(R.string.settings_033), e.context.getString(R.string.settings_034), s.hideShortsNavButton) { e.set(K.hideShortsNavButton, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_035), e.context.getString(R.string.settings_036), e.context.getString(R.string.settings_037), s.hideLive) { e.set(K.hideLive, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_038), e.context.getString(R.string.settings_039), e.context.getString(R.string.settings_040), s.hideUpcoming) { e.set(K.hideUpcoming, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_041), e.context.getString(R.string.settings_042), e.context.getString(R.string.settings_043), s.hideWatched) { e.set(K.hideWatched, it) },
        PrefItem.Group(e.context.getString(R.string.settings_044)),
        PrefItem.Toggle(e.context.getString(R.string.settings_045), e.context.getString(R.string.settings_046), e.context.getString(R.string.settings_047), s.hideChannelAvatars) { e.set(K.hideChannelAvatars, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_048), e.context.getString(R.string.settings_049), e.context.getString(R.string.settings_050), s.hideViewCounts) { e.set(K.hideViewCounts, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_051), e.context.getString(R.string.settings_052), e.context.getString(R.string.settings_053), s.hideSubscriberCounts) { e.set(K.hideSubscriberCounts, it) },
        PrefItem.Group(e.context.getString(R.string.settings_054)),
        PrefItem.Toggle(e.context.getString(R.string.settings_055), e.context.getString(R.string.settings_056), e.context.getString(R.string.settings_057), s.hideComments) { e.set(K.hideComments, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_058), e.context.getString(R.string.settings_059), e.context.getString(R.string.settings_060), s.hideRelated) { e.set(K.hideRelated, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_061), e.context.getString(R.string.settings_062), e.context.getString(R.string.settings_063), s.hideDescription) { e.set(K.hideDescription, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_064), e.context.getString(R.string.settings_065), e.context.getString(R.string.settings_066), s.hideChapters) { e.set(K.hideChapters, it) },
        PrefItem.Group(e.context.getString(R.string.settings_067)),
        PrefItem.Custom(e.context.getString(R.string.settings_068), s.blockedKeywords.joinToString(" ")) { BlockedKeywords(s, e) },
        PrefItem.Custom(e.context.getString(R.string.settings_069), "unblock") { BlockedChannels(e) },
        PrefItem.Action(
            e.context.getString(R.string.settings_070),
            if (s.notInterested.isEmpty()) e.context.getString(R.string.settings_071) else "${s.notInterested.size} hidden from your feeds. Tap to show them again.",
            Icons.Outlined.RestartAlt,
        ) {
            if (s.notInterested.isNotEmpty()) { e.set(K.notInterested, emptySet()); e.actions.toast("Those videos can show up in your feeds again") }
        },
    )
}

private fun playerItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val codecs = listOf("auto" to e.context.getString(R.string.settings_extra_008), "av1" to "AV1", "vp9" to "VP9", "h264" to e.context.getString(R.string.settings_extra_015))
    val timeouts = listOf(2, 3, 4, 5, 8)
    val miniPlayers = listOf("classic" to e.context.getString(R.string.settings_extra_016), "youtube" to e.context.getString(R.string.settings_extra_017))
    return listOf(
        PrefItem.Group(e.context.getString(R.string.settings_072)),
        PrefItem.Choice(e.context.getString(R.string.settings_073), QUALITIES.map { it.second }, qualityIndex(QUALITIES, s.qualityWifi), description = e.context.getString(R.string.settings_074)) { e.set(K.qualityWifi, QUALITIES[it].first) },
        PrefItem.Choice(e.context.getString(R.string.settings_075), QUALITIES.map { it.second }, qualityIndex(QUALITIES, s.qualityMobile)) { e.set(K.qualityMobile, QUALITIES[it].first) },
        PrefItem.Toggle(e.context.getString(R.string.settings_076), e.context.getString(R.string.settings_077), e.context.getString(R.string.settings_078), s.rememberQuality) { e.set(K.rememberQuality, it) },
        PrefItem.Choice(
            e.context.getString(R.string.settings_079), codecs.map { it.second }, idx(codecs, s.preferredCodec),
            optionDescriptions = listOf(e.context.getString(R.string.settings_080), e.context.getString(R.string.settings_081), e.context.getString(R.string.settings_082), e.context.getString(R.string.settings_083)),
        ) { e.set(K.preferredCodec, codecs[it].first) },
        PrefItem.Group(e.context.getString(R.string.settings_084)),
        floatChoice("Default speed", SPEEDS, s.defaultSpeed, { Format.speed(it) }) { e.set(K.defaultSpeed, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_085), e.context.getString(R.string.settings_086), e.context.getString(R.string.settings_087), s.rememberSpeedPerChannel) { e.set(K.rememberSpeedPerChannel, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_088), e.context.getString(R.string.settings_089), e.context.getString(R.string.settings_090), s.autoplayNext) { e.set(K.autoplayNext, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_091), e.context.getString(R.string.settings_092), e.context.getString(R.string.settings_093), s.showEndScreens) { e.set(K.showEndScreens, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_094), e.context.getString(R.string.settings_095), e.context.getString(R.string.settings_096), s.loop) { e.set(K.loop, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_097), e.context.getString(R.string.settings_098), e.context.getString(R.string.settings_099), s.resumePlayback) { e.set(K.resumePlayback, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_100), e.context.getString(R.string.settings_101), e.context.getString(R.string.settings_102), s.audioOnly) { e.set(K.audioOnly, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_103), e.context.getString(R.string.settings_104), e.context.getString(R.string.settings_105), s.forceOriginalAudio) { e.set(K.forceOriginalAudio, it) },
        PrefItem.Group(e.context.getString(R.string.settings_106)),
        PrefItem.Toggle(e.context.getString(R.string.settings_107), e.context.getString(R.string.settings_108), e.context.getString(R.string.settings_109), s.backgroundPlay) { e.set(K.backgroundPlay, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_110), e.context.getString(R.string.settings_111), e.context.getString(R.string.settings_112), s.autoPip) { e.set(K.autoPip, it) },
        PrefItem.Group(e.context.getString(R.string.settings_113)),
        PrefItem.Choice(
            e.context.getString(R.string.settings_114), miniPlayers.map { it.second }, idx(miniPlayers, s.miniPlayerStyle),
            optionDescriptions = listOf(e.context.getString(R.string.settings_115), e.context.getString(R.string.settings_116)),
        ) { e.set(K.miniPlayerStyle, miniPlayers[it].first) },
        PrefItem.Toggle(e.context.getString(R.string.settings_117), e.context.getString(R.string.settings_118), e.context.getString(R.string.settings_119), s.rotateToFullscreen) { e.set(K.rotateToFullscreen, it) },
        PrefItem.Choice(e.context.getString(R.string.settings_120), timeouts.map { "$it seconds" }, timeouts.indexOf(s.controlsTimeoutSec).coerceAtLeast(1)) { e.set(K.controlsTimeoutSec, timeouts[it]) },
        PrefItem.Toggle(e.context.getString(R.string.settings_121), e.context.getString(R.string.settings_122), e.context.getString(R.string.settings_123), s.showTitleInPlayer) { e.set(K.showTitleInPlayer, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_124), e.context.getString(R.string.settings_125), e.context.getString(R.string.settings_126), s.seekbarThumbnails) { e.set(K.seekbarThumbnails, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_127), e.context.getString(R.string.settings_128), e.context.getString(R.string.settings_129), s.seekbarChapters) { e.set(K.seekbarChapters, it) },
    )
}

private fun gestureItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val seeks = listOf(5, 10, 15, 20, 30)
    return listOf(
        PrefItem.Group(e.context.getString(R.string.settings_130)),
        PrefItem.Choice(e.context.getString(R.string.settings_131), seeks.map { "$it seconds" }, seeks.indexOf(s.doubleTapSeekSec).coerceAtLeast(1), description = e.context.getString(R.string.settings_132)) { e.set(K.doubleTapSeekSec, seeks[it]) },
        PrefItem.Toggle(e.context.getString(R.string.settings_133), e.context.getString(R.string.settings_134), e.context.getString(R.string.settings_135), s.holdForSpeed) { e.set(K.holdForSpeed, it) },
        floatChoice("Hold speed", HOLD_SPEEDS, s.holdSpeed, { Format.speed(it) }, enabled = s.holdForSpeed) { e.set(K.holdSpeed, it) },
        PrefItem.Group(e.context.getString(R.string.settings_136)),
        PrefItem.Toggle(e.context.getString(R.string.settings_137), e.context.getString(R.string.settings_138), e.context.getString(R.string.settings_139), s.swipeBrightness) { e.set(K.swipeBrightness, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_140), e.context.getString(R.string.settings_141), e.context.getString(R.string.settings_142), s.swipeVolume) { e.set(K.swipeVolume, it) },
        PrefItem.Toggle(e.context.getString(R.string.settings_143), e.context.getString(R.string.settings_144), e.context.getString(R.string.settings_145), s.swipeToDismissFullscreen) { e.set(K.swipeToDismissFullscreen, it) },
    )
}

private fun captionItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Toggle(e.context.getString(R.string.settings_146), e.context.getString(R.string.settings_147), e.context.getString(R.string.settings_148), s.captionsByDefault) { e.set(K.captionsByDefault, it) },
    PrefItem.Choice(e.context.getString(R.string.settings_149), LANGUAGES.map { if (it.first.isEmpty()) e.context.getString(R.string.settings_150) else it.second }, idx(LANGUAGES, s.captionLanguage), description = e.context.getString(R.string.settings_151)) { e.set(K.captionLanguage, LANGUAGES[it].first) },
    floatChoice("Caption size", CAPTION_SIZES, s.captionScale, { if (it == 1f) "100% (default)" else "${(it * 100).toInt()}%" }) { e.set(K.captionScale, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_152), e.context.getString(R.string.settings_153), e.context.getString(R.string.settings_154), s.captionBackground) { e.set(K.captionBackground, it) },
    PrefItem.Custom(e.context.getString(R.string.settings_155), "") { CaptionPreview(s) },
)

private fun shortsItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Toggle(e.context.getString(R.string.settings_156), e.context.getString(R.string.settings_157), e.context.getString(R.string.settings_158), s.shortsAutoAdvance) { e.set(K.shortsAutoAdvance, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_159), e.context.getString(R.string.settings_160), e.context.getString(R.string.settings_161), s.shortsFullscreen) { e.set(K.shortsFullscreen, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_162), e.context.getString(R.string.settings_163), e.context.getString(R.string.settings_164), s.shortsInRegularPlayer) { e.set(K.shortsInRegularPlayer, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_165), e.context.getString(R.string.settings_166), e.context.getString(R.string.settings_167), s.rydShorts, enabled = s.rydEnabled) { e.set(K.rydShorts, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_029), e.context.getString(R.string.settings_168), e.context.getString(R.string.settings_031), s.hideShorts) { e.set(K.hideShorts, it) },
)

private fun sponsorBlockItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val actions = SegmentAction.entries
    val mins = listOf(0f, 1f, 2f, 3f, 5f, 10f)
    val items = mutableListOf<PrefItem>(
        PrefItem.Toggle(e.context.getString(R.string.settings_169), e.context.getString(R.string.settings_170), e.context.getString(R.string.settings_171), s.sbEnabled) { e.set(K.sbEnabled, it) },
        PrefItem.Custom(e.context.getString(R.string.settings_172), e.context.getString(R.string.settings_173)) {
            Text(
                "SponsorBlock is a crowdsourced database of sponsor segments, intros and other parts of videos you may want to skip. Videos are looked up by a short hash prefix, so the server never learns what you watch.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        },
        PrefItem.Group(e.context.getString(R.string.settings_174)),
    )
    SbCategory.entries.forEach { cat ->
        items += PrefItem.Choice(
            cat.label, actions.map { it.label }, actions.indexOf(s.sbAction(cat)),
            summary = s.sbAction(cat).label, description = cat.description, enabled = s.sbEnabled,
            leading = Color(cat.color),
        ) { e.scope.launch { e.c.settings.setSbAction(cat, actions[it]) } }
    }
    items += listOf(
        PrefItem.Group(e.context.getString(R.string.settings_175)),
        PrefItem.Toggle(e.context.getString(R.string.settings_176), e.context.getString(R.string.settings_177), e.context.getString(R.string.settings_178), s.sbShowToast, enabled = s.sbEnabled) { e.set(K.sbShowToast, it) },
        PrefItem.Choice(e.context.getString(R.string.settings_179), mins.map { if (it == 0f) e.context.getString(R.string.settings_180) else "${it.toInt()} seconds" }, mins.indexOf(s.sbMinDuration).coerceAtLeast(0), description = e.context.getString(R.string.settings_181), enabled = s.sbEnabled) { e.set(K.sbMinDuration, mins[it]) },
        PrefItem.Group(e.context.getString(R.string.settings_182)),
        PrefItem.Custom(e.context.getString(R.string.settings_183), "stats time saved") { SponsorBlockStats(s, e) },
        PrefItem.Action(e.context.getString(R.string.settings_184), e.context.getString(R.string.settings_185), Icons.Outlined.ContentCopy) { e.copy("Private ID", s.sbUserId) },
        PrefItem.Input(e.context.getString(R.string.settings_186), "", e.context.getString(R.string.settings_187), e.context.getString(R.string.settings_188)) { v ->
            if (v.length >= 30) e.set(K.sbUserId, v) else e.actions.toast("A private ID has at least 30 characters")
        },
        PrefItem.Action(e.context.getString(R.string.settings_189), e.context.getString(R.string.settings_190), Icons.Outlined.Refresh, confirm = e.context.getString(R.string.settings_191)) {
            e.set(K.sbUserId, SponsorBlock.newUserId()); e.actions.toast("New SponsorBlock ID created")
        },
        PrefItem.Input(e.context.getString(R.string.settings_192), s.sbServer, s.sbServer, "https://sponsor.ajay.app") { v -> e.set(K.sbServer, v.ifBlank { AppSettings().sbServer }.trimEnd('/')) },
    )
    return items
}

private fun rydItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Toggle(e.context.getString(R.string.settings_193), e.context.getString(R.string.settings_194), e.context.getString(R.string.settings_195), s.rydEnabled) { e.set(K.rydEnabled, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_196), e.context.getString(R.string.settings_197), e.context.getString(R.string.settings_198), s.rydPercentage, enabled = s.rydEnabled) { e.set(K.rydPercentage, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_165), e.context.getString(R.string.settings_199), e.context.getString(R.string.settings_167), s.rydShorts, enabled = s.rydEnabled) { e.set(K.rydShorts, it) },
    PrefItem.Custom(e.context.getString(R.string.settings_200), "returnyoutubedislike.com") {
        Text(
            "Dislike counts come from returnyoutubedislikeapi.com. They're estimated from archived data and extension users' votes, so they aren't exact.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    },
)

private fun deArrowItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Toggle(e.context.getString(R.string.settings_201), e.context.getString(R.string.settings_202), e.context.getString(R.string.settings_203), s.daTitles) { e.set(K.daTitles, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_204), e.context.getString(R.string.settings_205), e.context.getString(R.string.settings_206), s.daThumbnails) { e.set(K.daThumbnails, it) },
    PrefItem.Group(e.context.getString(R.string.settings_207)),
    PrefItem.Input(e.context.getString(R.string.settings_208), s.daServer, s.daServer, "https://sponsor.ajay.app") { e.set(K.daServer, it.ifBlank { AppSettings().daServer }.trimEnd('/')) },
    PrefItem.Input(e.context.getString(R.string.settings_209), s.daThumbServer, s.daThumbServer, "https://dearrow-thumb.ajay.app") { e.set(K.daThumbServer, it.ifBlank { AppSettings().daThumbServer }.trimEnd('/')) },
)

private fun downloadItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Choice(e.context.getString(R.string.settings_210), DL_QUALITIES.map { it.second }, qualityIndex(DL_QUALITIES, s.dlQuality), description = e.context.getString(R.string.settings_211)) { e.set(K.dlQuality, DL_QUALITIES[it].first) },
    PrefItem.Toggle(e.context.getString(R.string.settings_100), e.context.getString(R.string.settings_212), e.context.getString(R.string.settings_213), s.dlAudioOnly) { e.set(K.dlAudioOnly, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_214), e.context.getString(R.string.settings_215), e.context.getString(R.string.settings_216), s.dlWifiOnly) { e.set(K.dlWifiOnly, it) },
    PrefItem.Toggle(
        e.context.getString(R.string.settings_217), e.context.getString(R.string.settings_218), e.context.getString(R.string.settings_219),
        s.dlPublicFolder, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    ) { e.set(K.dlPublicFolder, it) },
    PrefItem.Action(e.context.getString(R.string.settings_220), null, Icons.AutoMirrored.Outlined.ArrowForward) { e.actions.openDownloads() },
)

private fun privacyItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Group(e.context.getString(R.string.settings_221)),
    PrefItem.Toggle(e.context.getString(R.string.settings_222), e.context.getString(R.string.settings_223), e.context.getString(R.string.settings_224), s.saveWatchHistory) { e.set(K.saveWatchHistory, it) },
    PrefItem.Action(e.context.getString(R.string.settings_225), e.context.getString(R.string.settings_226), Icons.Outlined.DeleteOutline, destructive = true, confirm = e.context.getString(R.string.settings_227)) {
        e.scope.launch { e.c.library.clearHistory(); e.actions.toast("Watch history cleared") }
    },
    PrefItem.Group(e.context.getString(R.string.settings_228)),
    PrefItem.Toggle(e.context.getString(R.string.settings_229), e.context.getString(R.string.settings_230), e.context.getString(R.string.settings_231), s.saveSearchHistory) { e.set(K.saveSearchHistory, it) },
    PrefItem.Action(e.context.getString(R.string.settings_232), null, Icons.Outlined.DeleteOutline, destructive = true, confirm = e.context.getString(R.string.settings_233)) {
        e.scope.launch { e.c.library.clearSearches(); e.actions.toast("Search history cleared") }
    },
    PrefItem.Custom(e.context.getString(R.string.settings_234), "account google") {
        Text(
            "Stream Tube has no account. Everything (subscriptions, history, playlists) stays on this device. Video pages are fetched straight from YouTube; SponsorBlock and DeArrow use hash prefixes so they don't learn what you watch.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
    },
)

private fun backupItems(e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Group(e.context.getString(R.string.settings_235)),
    PrefItem.Action(e.context.getString(R.string.settings_236), e.context.getString(R.string.settings_237), Icons.Outlined.FileDownload) { e.pickImport() },
    PrefItem.Action(e.context.getString(R.string.settings_238), e.context.getString(R.string.settings_239), Icons.Outlined.RestartAlt) { e.pickRestore() },
    PrefItem.Group(e.context.getString(R.string.settings_240)),
    PrefItem.Action(e.context.getString(R.string.settings_241), e.context.getString(R.string.settings_242), Icons.Outlined.FileUpload) { e.export(ExportKind.NewPipe) },
    PrefItem.Action(e.context.getString(R.string.settings_243), e.context.getString(R.string.settings_244), Icons.Outlined.FileUpload) { e.export(ExportKind.Opml) },
    PrefItem.Action(e.context.getString(R.string.settings_245), e.context.getString(R.string.settings_246), Icons.Outlined.FileUpload) { e.export(ExportKind.Takeout) },
    PrefItem.Action(e.context.getString(R.string.settings_247), e.context.getString(R.string.settings_248), Icons.Outlined.FileUpload) { e.export(ExportKind.Full) },
)

private fun networkItems(s: AppSettings, e: SettingsEnv): List<PrefItem> {
    val types = listOf("none" to e.context.getString(R.string.settings_extra_018), "http" to e.context.getString(R.string.settings_extra_019), "socks" to e.context.getString(R.string.settings_extra_020))
    return listOf(
        PrefItem.Toggle(e.context.getString(R.string.settings_249), e.context.getString(R.string.settings_250), e.context.getString(R.string.settings_251), s.ipv4Only) { e.set(K.ipv4Only, it) },
        PrefItem.Group(e.context.getString(R.string.settings_252)),
        PrefItem.Choice(e.context.getString(R.string.settings_253), types.map { it.second }, idx(types, s.proxyType)) { e.set(K.proxyType, types[it].first) },
        PrefItem.Input(e.context.getString(R.string.settings_254), s.proxyHost, s.proxyHost.ifBlank { e.context.getString(R.string.settings_255) }, "127.0.0.1", enabled = s.proxyType != "none") { e.set(K.proxyHost, it) },
        PrefItem.Input(e.context.getString(R.string.settings_256), if (s.proxyPort > 0) s.proxyPort.toString() else "", if (s.proxyPort > 0) s.proxyPort.toString() else e.context.getString(R.string.settings_255), "8080", numeric = true, enabled = s.proxyType != "none") {
            e.set(K.proxyPort, it.toIntOrNull()?.coerceIn(0, 65535) ?: 0)
        },
    )
}

private fun aboutItems(s: AppSettings, e: SettingsEnv): List<PrefItem> = listOf(
    PrefItem.Custom("Stream Tube", "version") { AboutHeader() },
    PrefItem.Group(e.context.getString(R.string.settings_257)),
    PrefItem.Custom(e.context.getString(R.string.settings_258), "check update") { UpdateStatusRow(e) },
    PrefItem.Toggle(e.context.getString(R.string.settings_259), e.context.getString(R.string.settings_260), e.context.getString(R.string.settings_261), s.checkUpdates) { e.set(K.checkUpdates, it) },
    PrefItem.Toggle(e.context.getString(R.string.settings_262), e.context.getString(R.string.settings_263), e.context.getString(R.string.settings_264), s.deleteApkAfterInstall) { e.set(K.deleteApkAfterInstall, it) },
    PrefItem.Group(e.context.getString(R.string.settings_265)),
    PrefItem.Action(e.context.getString(R.string.settings_266), e.context.getString(R.string.settings_267)) { e.actions.openUrl("https://github.com/TeamNewPipe/NewPipeExtractor") },
    PrefItem.Action("SponsorBlock", "sponsor.ajay.app") { e.actions.openUrl("https://sponsor.ajay.app") },
    PrefItem.Action("Return YouTube Dislike", "returnyoutubedislike.com") { e.actions.openUrl("https://returnyoutubedislike.com") },
    PrefItem.Action("DeArrow", "dearrow.ajay.app") { e.actions.openUrl("https://dearrow.ajay.app") },
    PrefItem.Action(e.context.getString(R.string.settings_268), e.context.getString(R.string.settings_269)) {},
    PrefItem.Group(e.context.getString(R.string.settings_270)),
    PrefItem.Action(e.context.getString(R.string.settings_271), e.context.getString(R.string.settings_272), Icons.Outlined.RestartAlt, destructive = true, confirm = e.context.getString(R.string.settings_273)) {
        e.scope.launch {
            val id = e.c.settings.current.sbUserId
            e.c.settings.resetAll()
            e.c.settings.set(K.sbUserId, id)
            e.actions.toast("Settings reset")
        }
    },
)

// ------------------------------------------------------------------ custom rows

@Composable
private fun AboutHeader() {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppLogo()
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.settings_extra_021, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.settings_extra_022), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UpdateStatusRow(e: SettingsEnv) {
    val state by e.c.updater.state.collectAsState()
    UpdateStatusRow(state, onCheck = { e.c.updater.checkForUpdate(manual = true) }, onUpdate = { e.c.updater.openDialog() })
}

@Composable
internal fun UpdateStatusRow(state: com.streamtube.app.data.update.UpdateState, onCheck: () -> Unit, onUpdate: () -> Unit) {
    val idleText = stringResource(R.string.settings_extra_023)
    val currentText = stringResource(R.string.settings_extra_024, BuildConfig.VERSION_NAME)
    val subtitle = when (val st = state) {
        com.streamtube.app.data.update.UpdateState.Idle -> idleText
        com.streamtube.app.data.update.UpdateState.Checking -> stringResource(R.string.settings_extra_025)
        com.streamtube.app.data.update.UpdateState.UpToDate -> currentText
        is com.streamtube.app.data.update.UpdateState.Available -> stringResource(R.string.settings_extra_026, st.release.version)
        is com.streamtube.app.data.update.UpdateState.Downloading -> stringResource(R.string.settings_extra_027, (st.progress * 100).toInt())
        is com.streamtube.app.data.update.UpdateState.ReadyToInstall -> stringResource(R.string.settings_extra_028, st.release.version)
        is com.streamtube.app.data.update.UpdateState.Error -> st.message
    }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val padding = ButtonDefaults.TextButtonContentPadding
    val slotWidth = with(LocalDensity.current) {
        maxOf(measurer.measure(stringResource(R.string.settings_extra_029), labelStyle).size.width, measurer.measure(stringResource(R.string.settings_extra_030), labelStyle).size.width).toDp()
    } + padding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + padding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
    val actionSlot = Modifier.width(maxOf(ButtonDefaults.MinWidth, slotWidth))
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Updates", style = MaterialTheme.typography.bodyLarge)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val style = MaterialTheme.typography.bodyMedium
                // Reserve only the lines the resting status needs at this width and font scale.
                val lines = maxOf(
                    measurer.measure(idleText, style, constraints = constraints).lineCount,
                    measurer.measure(currentText, style, constraints = constraints).lineCount,
                )
                Text(subtitle, minLines = lines, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        when (val st = state) {
            is com.streamtube.app.data.update.UpdateState.Available,
            is com.streamtube.app.data.update.UpdateState.ReadyToInstall -> {
                TextButton(onClick = onUpdate, modifier = actionSlot) { Text(stringResource(R.string.settings_extra_030)) }
            }
            com.streamtube.app.data.update.UpdateState.Checking,
            is com.streamtube.app.data.update.UpdateState.Downloading -> {
                Box(actionSlot.height(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            else -> {
                TextButton(onClick = onCheck, modifier = actionSlot) { Text(stringResource(R.string.settings_extra_029)) }
            }
        }
    }
}

@Composable
private fun CaptionPreview(s: AppSettings) {
    Box(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF3A4A5A), Color(0xFF1B2530)))),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            stringResource(R.string.settings_extra_031),
            color = Color.White,
            fontSize = MaterialTheme.typography.bodyLarge.fontSize * s.captionScale,
            style = if (s.captionBackground) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyLarge.copy(
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 6f),
            ),
            modifier = Modifier.padding(bottom = 14.dp)
                .then(if (s.captionBackground) Modifier.background(Color.Black.copy(alpha = 0.75f)).padding(horizontal = 6.dp, vertical = 2.dp) else Modifier),
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BlockedKeywords(s: AppSettings, e: SettingsEnv) {
    var text by rememberSaveable { mutableStateOf("") }
    fun add() {
        val k = text.trim()
        if (k.isNotEmpty()) e.set(K.blockedKeywords, s.blockedKeywords + k)
        text = ""
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text("Blocked keywords", style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.settings_extra_032), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            text, { text = it }, singleLine = true, placeholder = { Text(stringResource(R.string.settings_extra_033)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            trailingIcon = { TextButton(onClick = { add() }, enabled = text.isNotBlank()) { Text(stringResource(R.string.settings_extra_034)) } },
            modifier = Modifier.fillMaxWidth(),
        )
        if (s.blockedKeywords.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            s.blockedKeywords.sorted().forEach { k ->
                InputChip(
                    selected = false, onClick = { e.set(K.blockedKeywords, s.blockedKeywords - k) }, label = { Text(k) },
                    trailingIcon = { Icon(Icons.Outlined.Close, stringResource(R.string.settings_extra_035, k), Modifier.size(16.dp)) },
                )
            }
        }
    }
}

@Composable
private fun BlockedChannels(e: SettingsEnv) {
    val blocked by e.c.library.blocked.collectAsState(emptyList())
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text("Blocked channels", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
        Text(
            if (blocked.isEmpty()) stringResource(R.string.settings_extra_036) else stringResource(R.string.settings_extra_037),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp),
        )
        blocked.forEach { b ->
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(b.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).clickable { e.actions.openChannel(b.url, b.name) }.padding(vertical = 12.dp))
                TextButton(onClick = { e.scope.launch { e.c.library.unblock(b.url) } }) { Text(stringResource(R.string.settings_extra_038)) }
            }
        }
    }
}

@Composable
private fun SponsorBlockStats(s: AppSettings, e: SettingsEnv) {
    var reload by remember { mutableIntStateOf(0) }
    val stats by produceState<Result<com.streamtube.app.data.services.SbUserInfo>?>(null, s.sbUserId, s.sbServer, reload) {
        value = null
        value = runCatching { e.c.sponsorBlock.userInfo(s.sbServer, s.sbUserId) }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        val r = stats
        when {
            s.sbUserId.isBlank() -> Text(stringResource(R.string.settings_extra_039), style = MaterialTheme.typography.bodyMedium)
            r == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.settings_extra_040), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            r.isFailure -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_extra_041), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { reload++ }) { Text(stringResource(R.string.settings_extra_042)) }
            }
            else -> {
                val u = r.getOrThrow()
                if (u.segmentCount == 0) Text(stringResource(R.string.settings_extra_043), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(stringResource(R.string.settings_extra_044), u.segmentCount.toString(), Modifier.weight(1f))
                    StatTile(stringResource(R.string.settings_extra_045), Format.compact(u.viewCount), Modifier.weight(1f))
                    StatTile(stringResource(R.string.settings_extra_046), "${(u.minutesSaved / 60).let { if (it >= 1) "%.1f h".format(it) else "${u.minutesSaved.toInt()} min" }}", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(StreamTubeTheme.extra.chip).padding(12.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- the screen

@Composable
fun SettingsScreen(category: String?) {
    val c = LocalContainer.current
    val actions = LocalActions.current
    val s = LocalSettings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingExport by remember { mutableStateOf<ExportKind?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = context.getString(R.string.settings_extra_047)
            val msg = runCatching { importSubscriptions(c, context, uri) }.getOrElse { context.getString(R.string.settings_extra_048, it.message ?: it::class.java.simpleName) }
            busy = null
            actions.toast(msg)
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = context.getString(R.string.settings_extra_049)
            val msg = runCatching {
                val text = readText(context, uri)
                if (SubscriptionFormats.detect(text) != SubscriptionFormats.Format.StreamTube) error(context.getString(R.string.settings_extra_050))
                val r = FullBackup.restore(text, c.db, c.settings)
                context.getString(R.string.settings_extra_051, r.subscriptions, r.history, r.playlists)
            }.getOrElse { context.getString(R.string.settings_extra_052, it.message ?: it::class.java.simpleName) }
            busy = null
            actions.toast(msg)
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val kind = pendingExport
        pendingExport = null
        if (uri != null && kind != null) scope.launch {
            busy = context.getString(R.string.settings_extra_053)
            val msg = runCatching {
                val subs = c.db.subscriptions().list()
                val text = when (kind) {
                    ExportKind.NewPipe -> SubscriptionFormats.toNewPipe(subs)
                    ExportKind.Opml -> SubscriptionFormats.toOpml(subs)
                    ExportKind.Takeout -> SubscriptionFormats.toTakeoutCsv(subs)
                    ExportKind.Full -> FullBackup.export(c.db, c.settings)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                }
                if (kind == ExportKind.Full) context.getString(R.string.settings_extra_054) else context.getString(R.string.settings_extra_055, subs.size)
            }.getOrElse { context.getString(R.string.settings_extra_056, it.message ?: it::class.java.simpleName) }
            busy = null
            actions.toast(msg)
        }
    }
    val env = SettingsEnv(
        c, actions, scope, context,
        pickImport = { importLauncher.launch(arrayOf("*/*")) },
        pickRestore = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
        export = { kind -> pendingExport = kind; exportLauncher.launch(kind.fileName) },
    )

    val categories = settingsCategories(context)
    val cat = categories.firstOrNull { it.key == category }
    Column(Modifier.fillMaxSize()) {
        if (cat == null) RootSettings(s, env, categories) else {
            BackTopBar(cat.title)
            Box(Modifier.fillMaxSize()) {
                PrefList(categoryItems(cat.key, s, env), Modifier.fillMaxSize())
                busy?.let { BusyBanner(it, Modifier.align(Alignment.BottomCenter)) }
            }
        }
    }
}

@Composable
private fun BusyBanner(text: String, modifier: Modifier) {
    Row(
        modifier.padding(16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.inverseSurface).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.inverseOnSurface)
        Spacer(Modifier.width(12.dp))
        Text(text, color = MaterialTheme.colorScheme.inverseOnSurface)
    }
}

@Composable
private fun RootSettings(s: AppSettings, env: SettingsEnv, categories: List<SettingsCategory>) {
    var query by rememberSaveable { mutableStateOf("") }
    BackTopBar(stringResource(R.string.settings_title))
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(StreamTubeTheme.extra.chip).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(stringResource(R.string.settings_search), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            BasicTextField(
                query, { query = it }, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) IconButton(onClick = { query = "" }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.Close, stringResource(R.string.settings_clear)) }
    }
    AnimatedContent(query.isBlank(), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "settingsSearch") { browsing ->
        if (browsing) LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "account") { AccountEntry(env) }
            items(categories, key = { it.key }) { cat ->
                BaseRow(cat.title, cat.summary, onClick = { env.actions.openSettings(cat.key) }, leading = {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                        Icon(cat.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                })
            }
        } else {
            val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
            val index = remember(categories, s, env) {
                categories.map { it to categoryItems(it.key, s, env) }
            }
            val results = index.flatMap { (cat, items) ->
                items.filter { it !is PrefItem.Group && words.all { w -> it.search.lowercase().contains(w) || cat.title.lowercase().contains(w) } }.map { cat to it }
            }
            if (results.isEmpty()) StateMessage(Icons.Outlined.Tune, stringResource(R.string.settings_empty))
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                var last: SettingsCategory? = null
                results.forEachIndexed { i, (cat, item) ->
                    if (cat != last) {
                        last = cat
                        item(key = "h:${cat.key}") {
                            Text(cat.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp))
                        }
                    }
                    item(key = "r:$i:${item.title}") { PrefRow(item) }
                }
            }
        }
    }
}

/** The account row at the top of Settings, like ReVanced's account entry. */
@Composable
private fun AccountEntry(env: SettingsEnv) {
    val account by env.c.account.account.collectAsState(null)
    BaseRow(
        account?.name ?: stringResource(R.string.settings_sign_in),
        account?.let { listOfNotNull(it.handle, stringResource(R.string.settings_account_signed_in)).joinToString(" · ") } ?: stringResource(R.string.settings_account_signed_out),
        onClick = { env.actions.openAccount() },
        leading = {
            if (account?.avatar != null) com.streamtube.app.ui.components.Avatar(account?.avatar, 40.dp)
            else Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AccountCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        },
    )
}

private suspend fun readText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
}

/** Imports subscriptions from any supported file; a full backup restores just its subscriptions. */
suspend fun importSubscriptions(c: AppContainer, context: Context, uri: Uri): String {
    val text = readText(context, uri)
    val format = SubscriptionFormats.detect(text) ?: error(context.getString(R.string.settings_extra_057))
    val subs = withContext(Dispatchers.Default) { SubscriptionFormats.parse(text, format) }
    if (subs.isEmpty()) return context.getString(R.string.settings_extra_058, format.label)
    val added = c.library.importSubscriptions(subs)
    if (added > 0) c.scope.launch { runCatching { c.feed.refresh() } }
    return context.getString(R.string.settings_extra_059, added, subs.size, format.label)
}


private val SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)
private val HOLD_SPEEDS = listOf(1.5f, 2f, 2.5f, 3f, 4f)
private val CAPTION_SIZES = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** A choice between fixed numbers; a stored value between two steps selects the nearest. */
private fun floatChoice(
    title: String,
    values: List<Float>,
    current: Float,
    label: (Float) -> String,
    enabled: Boolean = true,
    set: (Float) -> Unit,
) = PrefItem.Choice(
    title, values.map(label), values.indices.minBy { kotlin.math.abs(values[it] - current) }, enabled = enabled,
) { set(values[it]) }
