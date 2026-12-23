package com.streamtube.app.data.innertube

import android.util.Base64
import com.streamtube.app.data.innertube.J.get
import com.streamtube.app.data.model.ContentItem
import com.streamtube.app.data.model.VideoItem
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream

/** YouTube's search filters, as the official app's "Search filters" sheet offers them. */
data class SearchFilters(
    /** 0 relevance, 1 rating, 2 upload date, 3 view count */
    val sort: Int = 0,
    /** 0 any, 1 last hour, 2 today, 3 this week, 4 this month, 5 this year */
    val date: Int = 0,
    /** 0 any, 1 video, 2 channel, 3 playlist, 4 movie */
    val type: Int = 0,
    /** 0 any, 1 under 4 minutes, 2 over 20 minutes, 3 4–20 minutes */
    val duration: Int = 0,
    val live: Boolean = false,
    val fourK: Boolean = false,
    val hd: Boolean = false,
    val subtitles: Boolean = false,
    val creativeCommons: Boolean = false,
    val hdr: Boolean = false,
) {
    val isDefault: Boolean get() = this == SearchFilters()
    val activeCount: Int get() = listOf(sort != 0, date != 0, type != 0, duration != 0, live, fourK, hd, subtitles, creativeCommons, hdr).count { it }

    /** The protobuf `params` youtube.com sends for these filters (port of the desktop's SearchFilter::encode). */
    fun encode(): String? {
        if (isDefault) return null
        fun ByteArrayOutputStream.varint(value: Long) {
            var v = value
            while (true) {
                val b = (v and 0x7f).toInt()
                v = v ushr 7
                if (v == 0L) { write(b); return }
                write(b or 0x80)
            }
        }
        fun ByteArrayOutputStream.field(num: Int, v: Long) { varint((num shl 3).toLong()); varint(v) }
        val filters = ByteArrayOutputStream().apply {
            if (date > 0) field(1, date.toLong())
            if (type > 0) field(2, type.toLong())
            if (duration > 0) field(3, duration.toLong())
            if (hd) field(4, 1)
            if (subtitles) field(5, 1)
            if (creativeCommons) field(6, 1)
            if (live) field(8, 1)
            if (fourK) field(14, 1)
            if (hdr) field(25, 1)
        }.toByteArray()
        val out = ByteArrayOutputStream().apply {
            if (sort > 0) field(1, sort.toLong())
            if (filters.isNotEmpty()) { varint(((2 shl 3) or 2).toLong()); varint(filters.size.toLong()); write(filters) }
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}

class ChannelHome(val featured: VideoItem?, val shelves: List<Shelf>)

/** Requests that NewPipeExtractor doesn't cover, ported from the desktop app. */
object YouTubeWeb {
    suspend fun search(query: String, filters: SearchFilters, auth: InnerTubeAuth? = null): ItemPage {
        val r = InnerTube.call("search", auth = auth) {
            put("query", query)
            filters.encode()?.let { put("params", it) }
        }
        return Items.collect(r["contents"])
    }

    suspend fun searchMore(token: String): ItemPage {
        val r = InnerTube.call("search") { put("continuation", token) }
        return Items.collect(r["onResponseReceivedCommands"])
    }

    /**
     * The Shorts player's feed: a varied sequence, or one that follows on from [seed] (a Short the
     * user watched). Items carry ids only; the player fills in the rest.
     */
    suspend fun shortsFeed(token: String?, seed: String?, auth: InnerTubeAuth? = null): Pair<List<VideoItem>, String?> {
        val first = ArrayList<VideoItem>()
        val seq = token ?: if (seed != null) {
            val id = seed.toByteArray()
            Base64.encodeToString(byteArrayOf(0x0a, id.size.toByte()) + id, Base64.URL_SAFE or Base64.NO_WRAP)
        } else {
            val r = InnerTube.call("reel/reel_item_watch", auth = auth) {
                put("params", "CA8%3D")
                put("disablePlayerResponse", true)
                put("inputType", "REEL_WATCH_INPUT_TYPE_SEEDLESS")
            }
            if (!J.isAd(r["replacementEndpoint"])) J.s(r, "/replacementEndpoint/reelWatchEndpoint/videoId")?.takeIf { it.isNotEmpty() }?.let { first += short(it) }
            J.str(r["sequenceContinuation"]) ?: throw java.io.IOException("YouTube sent no Shorts")
        }
        val s = InnerTube.call("reel/reel_watch_sequence", auth = auth) { put("sequenceParams", seq) }
        // Sponsored Shorts come in the same sequence, marked as ads: leave them out.
        val ids = J.arr(s["entries"]).filterNot { J.isAd(it) }.mapNotNull { J.s(it, "/command/reelWatchEndpoint/videoId") }
        val items = (first + ids.map(::short)).distinctBy { it.id }
        return items to J.s(s, "/continuationEndpoint/continuationCommand/token")
    }

    private fun short(id: String) = VideoItem(id = id, title = "", thumbnail = "https://i.ytimg.com/vi/$id/oar2.jpg", isShort = true)

    /** A watch page's related videos (its "Up next" column): far cheaper than a full video lookup. */
    suspend fun related(videoId: String): List<ContentItem> {
        val r = InnerTube.call("next") { put("videoId", videoId) }
        val column = J.at(r, "/contents/twoColumnWatchNextResults/secondaryResults") ?: return emptyList()
        return Items.collect(column).items
    }

    /** A channel's avatar, from its page header. */
    suspend fun channelAvatar(channelUrl: String): String? {
        val id = channelUrl.substringAfter("/channel/", "").substringBefore('/').substringBefore('?').takeIf { it.startsWith("UC") }
            ?: J.str(J.find(InnerTube.call("navigation/resolve_url") { put("url", channelUrl) }, "browseEndpoint")["browseId"])
            ?: return null
        val page = InnerTube.call("browse") { put("browseId", id) }
        val header = page["header"] ?: page["metadata"]
        val avatar = J.findAll(header, "avatarViewModel").firstOrNull()?.let { it["image"] }
            ?: J.find(header, "avatar")
            ?: J.at(page, "/metadata/channelMetadataRenderer/avatar")
        return J.smallThumb(avatar)
    }

    /** A channel's Home tab. */
    suspend fun channelHome(channelId: String): ChannelHome {
        val r = InnerTube.call("browse") { put("browseId", channelId) }
        val tabs = J.arr(J.at(r, "/contents/twoColumnBrowseResultsRenderer/tabs"))
        val selected = tabs.mapNotNull { it["tabRenderer"] }.firstOrNull { J.bool(it["selected"]) == true }
        val (featured, shelves) = Items.shelves(selected["content"])
        return ChannelHome(featured, shelves)
    }
}
