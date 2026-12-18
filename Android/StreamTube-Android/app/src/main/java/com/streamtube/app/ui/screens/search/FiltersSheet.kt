package com.streamtube.app.ui.screens.search

import com.streamtube.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.streamtube.app.data.innertube.SearchFilters
import com.streamtube.app.ui.components.Chip

/** The duration chips in reading order, and the value YouTube uses for each. */
private val DURATION_VALUES = listOf(0, 1, 3, 2)

/** YouTube's "Search filters" sheet. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersSheet(current: SearchFilters, onDismiss: () -> Unit, onApply: (SearchFilters) -> Unit) {
    var f by remember { mutableStateOf(current) }
    val sorts = listOf(stringResource(R.string.ui_filter_relevance), stringResource(R.string.ui_filter_rating), stringResource(R.string.ui_filter_upload_date), stringResource(R.string.ui_filter_view_count))
    val dates = listOf(stringResource(R.string.ui_filter_any_time), stringResource(R.string.ui_filter_last_hour), stringResource(R.string.ui_filter_today), stringResource(R.string.ui_filter_this_week), stringResource(R.string.ui_filter_this_month), stringResource(R.string.ui_filter_this_year))
    val types = listOf(stringResource(R.string.ui_filter_all), stringResource(R.string.ui_filter_video), stringResource(R.string.ui_filter_channel), stringResource(R.string.ui_filter_playlist), stringResource(R.string.ui_filter_movie))
    val durations = listOf(stringResource(R.string.ui_filter_any), stringResource(R.string.ui_filter_under_4_minutes), stringResource(R.string.ui_filter_4_to_20_minutes), stringResource(R.string.ui_filter_over_20_minutes))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ui_search_filters), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { f = SearchFilters() }, enabled = !f.isDefault) { Text(stringResource(R.string.ui_common_reset)) }
            }
            Section(stringResource(R.string.ui_filter_sort_by)) { sorts.forEachIndexed { i, l -> Chip(l, f.sort == i) { f = f.copy(sort = i) } } }
            Section(stringResource(R.string.ui_filter_upload_date)) { dates.forEachIndexed { i, l -> Chip(l, f.date == i) { f = f.copy(date = i) } } }
            Section(stringResource(R.string.ui_filter_type)) { types.forEachIndexed { i, l -> Chip(l, f.type == i) { f = f.copy(type = i) } } }
            Section(stringResource(R.string.ui_filter_duration)) { durations.forEachIndexed { i, l -> val v = DURATION_VALUES[i]; Chip(l, f.duration == v) { f = f.copy(duration = v) } } }
            Section(stringResource(R.string.ui_filter_features)) {
                Chip(stringResource(R.string.ui_filter_live), f.live) { f = f.copy(live = !f.live) }
                Chip("4K", f.fourK) { f = f.copy(fourK = !f.fourK) }
                Chip("HD", f.hd) { f = f.copy(hd = !f.hd) }
                Chip(stringResource(R.string.ui_filter_subtitles), f.subtitles) { f = f.copy(subtitles = !f.subtitles) }
                Chip(stringResource(R.string.ui_filter_creative_commons), f.creativeCommons) { f = f.copy(creativeCommons = !f.creativeCommons) }
                Chip("HDR", f.hdr) { f = f.copy(hdr = !f.hdr) }
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { onApply(f) }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(stringResource(R.string.ui_common_apply)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
