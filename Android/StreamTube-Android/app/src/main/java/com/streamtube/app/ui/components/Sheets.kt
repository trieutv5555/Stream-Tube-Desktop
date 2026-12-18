package com.streamtube.app.ui.components

import com.streamtube.app.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.NotInterested
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.streamtube.app.data.db.AppDatabase
import com.streamtube.app.data.model.VideoItem
import com.streamtube.app.ui.LocalActions
import com.streamtube.app.ui.LocalContainer
import com.streamtube.app.ui.LocalSettings
import kotlinx.coroutines.launch

/** Long-press / three-dot menu of a video. */
@Composable
fun VideoMenuSheet(
    video: VideoItem,
    playlistId: Long?,
    fromHistory: Boolean = false,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDownload: () -> Unit,
) {
    val c = LocalContainer.current
    val actions = LocalActions.current
    val context = LocalContext.current
    // Actions run on the app scope (c.scope): each item closes the menu, which would cancel a scope of its own first.
    val playing = c.player.state.collectAsState().value.current != null
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            VideoThumbnail(video, Modifier.width(112.dp), shape = RoundedCornerShape(8.dp), showBadges = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(video.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Hairline(Modifier.padding(vertical = 6.dp))
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            if (playlistId != null) {
                val liked = playlistId == com.streamtube.app.data.db.AppDatabase.LIKED
                val watchLater = playlistId == com.streamtube.app.data.db.AppDatabase.WATCH_LATER
                val label = when { liked -> stringResource(R.string.ui_sheet_remove_liked); watchLater -> stringResource(R.string.ui_sheet_remove_watch_later); else -> stringResource(R.string.ui_sheet_remove_playlist) }
                MenuItem(Icons.Outlined.Delete, label) {
                    c.scope.launch {
                        val msg = if (liked) c.engagement.rate(video, com.streamtube.app.data.Rating.None)
                        else { c.library.removeFromPlaylist(playlistId, video.id); null }
                        actions.toast(msg ?: context.getString(R.string.ui_common_removed), if (msg == null) context.getString(R.string.ui_common_undo) else null) {
                            c.scope.launch {
                                if (liked) c.engagement.rate(video, com.streamtube.app.data.Rating.Liked)
                                else c.library.addToPlaylist(playlistId, video)
                            }
                        }
                    }
                    onDismiss()
                }
            }
            if (playing) {
                MenuItem(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.ui_sheet_play_next_in_queue)) { c.player.addToQueue(video, next = true); actions.toast(context.getString(R.string.ui_sheet_playing_next)); onDismiss() }
                MenuItem(Icons.AutoMirrored.Outlined.PlaylistPlay, stringResource(R.string.ui_sheet_add_to_queue)) { c.player.addToQueue(video, next = false); actions.toast(context.getString(R.string.ui_sheet_added_to_queue)); onDismiss() }
            }
            MenuItem(Icons.Outlined.Headphones, stringResource(R.string.ui_sheet_play_as_audio)) {
                actions.playVideo(video)
                c.player.setAudioOnly(true)
                onDismiss()
            }
            MenuItem(Icons.Outlined.WatchLater, stringResource(R.string.ui_watch_watch_later)) {
                c.scope.launch {
                    val added = c.library.toggleWatchLater(video)
                    actions.toast(context.getString(if (added) R.string.ui_watch_saved_to_watch_later else R.string.ui_watch_removed_from_watch_later))
                }
                onDismiss()
            }
            MenuItem(Icons.AutoMirrored.Outlined.PlaylistAdd, stringResource(R.string.ui_sheet_save_to_playlist)) { onDismiss(); onSave() }
            if (!video.isLive) MenuItem(Icons.Outlined.Download, stringResource(R.string.ui_common_download)) { onDismiss(); onDownload() }
            MenuItem(Icons.Outlined.Share, stringResource(R.string.ui_common_share)) { actions.share(video.title, video.url); onDismiss() }
            if (!fromHistory) MenuItem(Icons.Outlined.NotInterested, stringResource(R.string.ui_sheet_not_interested)) {
                val id = video.id
                c.scope.launch {
                    c.settings.edit { it[com.streamtube.app.data.prefs.K.notInterested] = (it[com.streamtube.app.data.prefs.K.notInterested] ?: emptySet()) + id }
                    actions.toast(context.getString(R.string.ui_sheet_video_removed), context.getString(R.string.ui_common_undo)) {
                        c.scope.launch { c.settings.edit { it[com.streamtube.app.data.prefs.K.notInterested] = (it[com.streamtube.app.data.prefs.K.notInterested] ?: emptySet()) - id } }
                    }
                }
                onDismiss()
            }
            if (video.channelUrl.isNotBlank()) {
                MenuItem(Icons.Outlined.Person, stringResource(R.string.ui_sheet_go_to_channel)) { actions.openChannel(video.channelUrl, video.channelName); onDismiss() }
                MenuItem(Icons.Outlined.Block, stringResource(R.string.ui_sheet_dont_recommend_channel)) {
                    c.scope.launch { c.library.block(video.channelUrl, video.channelName) }
                    actions.toast(context.getString(R.string.ui_sheet_channel_blocked, video.channelName))
                    onDismiss()
                }
            }
            if (fromHistory) MenuItem(Icons.Outlined.Delete, stringResource(R.string.ui_sheet_remove_watch_history)) {
                c.scope.launch {
                    val entry = c.db.history().get(video.id)
                    c.library.removeFromHistory(video.id)
                    if (entry != null) actions.toast(context.getString(R.string.ui_sheet_removed_watch_history), context.getString(R.string.ui_common_undo)) { c.scope.launch { c.db.history().upsert(entry) } }
                }
                onDismiss()
            }
        }
    }
}

@Composable
fun MenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null)
        Spacer(Modifier.width(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Pick local playlists for a video, or create a new one. */
@Composable
fun SaveToPlaylistSheet(video: VideoItem, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val actions = LocalActions.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playlists by c.library.playlists.collectAsState(emptyList())
    var member by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var creating by remember { mutableStateOf(false) }
    LaunchedEffect(video.id) { member = c.library.playlistsContaining(video.id) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.ui_sheet_save_video_to), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        LazyColumn(Modifier.navigationBarsPadding()) {
            items(playlists.filter { it.id != AppDatabase.LIKED }, key = { it.id }) { p ->
                val on = p.id in member
                Row(
                    Modifier.fillMaxWidth().clickable {
                        scope.launch {
                            if (on) c.library.removeFromPlaylist(p.id, video.id) else c.library.addToPlaylist(p.id, video)
                            member = c.library.playlistsContaining(video.id)
                            actions.toast(if (on) "Removed from ${p.name}" else "Saved to ${p.name}")
                        }
                    }.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (on) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank, null, tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(20.dp))
                    Text(p.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("${p.count}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { MenuItem(Icons.Outlined.Add, stringResource(R.string.ui_sheet_new_playlist)) { creating = true } }
        }
    }
    if (creating) NameDialog(stringResource(R.string.ui_sheet_new_playlist), "", stringResource(R.string.ui_sheet_create), onDismiss = { creating = false }) { name ->
        scope.launch {
            val id = c.library.createPlaylist(name)
            c.library.addToPlaylist(id, video)
            member = c.library.playlistsContaining(video.id)
            actions.toast(context.getString(R.string.ui_sheet_saved_to_name, name))
        }
        creating = false
    }
}

@Composable
fun NameDialog(title: String, initial: String, confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true, label = { Text(stringResource(R.string.ui_sheet_name)) }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_common_cancel)) } },
    )
}

/** Quality picker before a download starts. */
@Composable
fun DownloadDialog(video: VideoItem, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val actions = LocalActions.current
    val context = LocalContext.current
    val qualities = listOf(2160, 1440, 1080, 720, 480, 360, 240, 144)
    var quality by remember { mutableIntStateOf(s.dlQuality) }
    var audio by remember { mutableStateOf(s.dlAudioOnly) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_common_download)) },
        text = {
            Column {
                Text(video.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().clickable { audio = !audio }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_sheet_audio_only_m4a), modifier = Modifier.weight(1f))
                    Switch(audio, { audio = it })
                }
                if (!audio) qualities.forEach { q ->
                    Row(Modifier.fillMaxWidth().clickable { quality = q }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(quality == q, { quality = q })
                        Text(if (q >= 2160) "${q}p (4K)" else "${q}p")
                    }
                }
                Text(
                    stringResource(R.string.ui_sheet_quality_fallback),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // The app scope: closing the dialog would cancel a scope of its own before the download is queued.
                c.scope.launch { c.downloads.enqueue(video, audio, quality) }
                actions.toast(context.getString(R.string.ui_sheet_download_started), context.getString(R.string.ui_common_view)) { actions.openDownloads() }
                onDismiss()
            }) { Text(stringResource(R.string.ui_common_download)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_common_cancel)) } },
    )
}
