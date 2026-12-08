package com.atvluma.app.data.library

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.atvluma.app.ui.PlaybackRequest
import com.atvluma.app.ui.NextEpisodePlayback
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LibraryEntry(
    val mediaType: String,
    val mediaId: String,
    val episodeId: String?,
    val title: String,
    val poster: String?,
    val backdrop: String?,
    val streamUrl: String?,
    val requestHeaders: Map<String, String>,
    val positionMs: Long,
    val durationMs: Long,
    val season: Int?,
    val episode: Int?,
    val nextEpisodeId: String?,
    val nextEpisodeTitle: String?,
    val updatedAt: Long,
    val nextEpisodes: List<NextEpisodePlayback> = emptyList()
) {
    val progress: Float get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    fun playbackRequest(): PlaybackRequest? {
        val url = streamUrl?.takeIf { it.isNotBlank() } ?: return null
        return PlaybackRequest(
            streamUrl = url, title = title, mediaType = mediaType, mediaId = mediaId,
            poster = poster, backdrop = backdrop, episodeId = episodeId,
            season = season, episode = episode, requestHeaders = requestHeaders,
            nextEpisodeId = nextEpisodeId, nextEpisodeTitle = nextEpisodeTitle,
            resumePositionMs = positionMs,
            nextEpisodes = nextEpisodes
        )
    }
}

class LibraryDatabase(context: Context) : SQLiteOpenHelper(context.applicationContext, "luma_library.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE watch_progress (
            media_type TEXT NOT NULL, media_id TEXT NOT NULL, episode_id TEXT NOT NULL DEFAULT '',
            title TEXT NOT NULL, poster TEXT, backdrop TEXT, stream_url TEXT NOT NULL, headers TEXT NOT NULL,
            position_ms INTEGER NOT NULL, duration_ms INTEGER NOT NULL, season INTEGER, episode INTEGER,
            next_episode_id TEXT, next_episode_title TEXT, next_episodes TEXT NOT NULL DEFAULT '[]', updated_at INTEGER NOT NULL,
            PRIMARY KEY(media_type, media_id, episode_id))""")
        db.execSQL("""CREATE TABLE watchlist (
            media_type TEXT NOT NULL, media_id TEXT NOT NULL, title TEXT NOT NULL, poster TEXT, backdrop TEXT,
            added_at INTEGER NOT NULL, PRIMARY KEY(media_type, media_id))""")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE watch_progress ADD COLUMN next_episodes TEXT NOT NULL DEFAULT '[]'")
    }

    suspend fun saveProgress(entry: LibraryEntry) = withContext(Dispatchers.IO) { saveProgressBlocking(entry) }

    fun saveProgressBlocking(entry: LibraryEntry) {
        if (entry.positionMs <= 0L || entry.durationMs <= 0L || entry.positionMs >= entry.durationMs) {
            deleteProgressNow(entry.mediaType, entry.mediaId, entry.episodeId)
            return
        }
        val values = ContentValues().apply {
            put("media_type", entry.mediaType); put("media_id", entry.mediaId)
            put("episode_id", entry.episodeId.orEmpty()); put("title", entry.title)
            put("poster", entry.poster); put("backdrop", entry.backdrop); put("stream_url", entry.streamUrl)
            put("headers", JSONObject(entry.requestHeaders).toString())
            put("position_ms", entry.positionMs); put("duration_ms", entry.durationMs)
            if (entry.season == null) putNull("season") else put("season", entry.season)
            if (entry.episode == null) putNull("episode") else put("episode", entry.episode)
            put("next_episode_id", entry.nextEpisodeId); put("next_episode_title", entry.nextEpisodeTitle)
            put("next_episodes", org.json.JSONArray().apply {
                entry.nextEpisodes.forEach { episode ->
                    put(JSONObject().apply {
                        put("id", episode.id); put("title", episode.title)
                        if (episode.season == null) put("season", JSONObject.NULL) else put("season", episode.season)
                        if (episode.episode == null) put("episode", JSONObject.NULL) else put("episode", episode.episode)
                    })
                }
            }.toString())
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("watch_progress", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun continueWatching(): List<LibraryEntry> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT * FROM watch_progress ORDER BY updated_at DESC", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toEntry())
            }
        }
    }

    suspend fun watchlist(): List<LibraryEntry> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT * FROM watchlist ORDER BY added_at DESC", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(LibraryEntry(
                        cursor.getString(cursor.getColumnIndexOrThrow("media_type")),
                        cursor.getString(cursor.getColumnIndexOrThrow("media_id")), null,
                        cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        cursor.getStringOrNull("poster"), cursor.getStringOrNull("backdrop"),
                        null, emptyMap(), 0L, 0L, null, null, null, null,
                        cursor.getLong(cursor.getColumnIndexOrThrow("added_at"))
                    ))
                }
            }
        }
    }

    suspend fun addToWatchlist(mediaType: String, mediaId: String, title: String, poster: String?, backdrop: String?) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("media_type", mediaType); put("media_id", mediaId); put("title", title)
            put("poster", poster); put("backdrop", backdrop); put("added_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("watchlist", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun removeFromWatchlist(mediaType: String, mediaId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("watchlist", "media_type=? AND media_id=?", arrayOf(mediaType, mediaId))
    }

    suspend fun isInWatchlist(mediaType: String, mediaId: String): Boolean = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT 1 FROM watchlist WHERE media_type=? AND media_id=? LIMIT 1", arrayOf(mediaType, mediaId)).use { it.moveToFirst() }
    }

    suspend fun deleteProgress(mediaType: String, mediaId: String, episodeId: String?) = withContext(Dispatchers.IO) {
        deleteProgressNow(mediaType, mediaId, episodeId)
    }

    private fun deleteProgressNow(mediaType: String, mediaId: String, episodeId: String?) {
        writableDatabase.delete("watch_progress", "media_type=? AND media_id=? AND episode_id=?",
            arrayOf(mediaType, mediaId, episodeId.orEmpty()))
    }

    private fun android.database.Cursor.toEntry(): LibraryEntry {
        val headers = runCatching { JSONObject(getString(getColumnIndexOrThrow("headers"))) }.getOrDefault(JSONObject())
        val map = mutableMapOf<String, String>()
        headers.keys().forEach { key -> headers.optString(key).takeIf { it.isNotBlank() }?.let { map[key] = it } }
        return LibraryEntry(
            getString(getColumnIndexOrThrow("media_type")),
            getString(getColumnIndexOrThrow("media_id")),
            getString(getColumnIndexOrThrow("episode_id")).takeIf { it.isNotBlank() },
            getString(getColumnIndexOrThrow("title")),
            getStringOrNull("poster"), getStringOrNull("backdrop"),
            getStringOrNull("stream_url"), map,
            getLong(getColumnIndexOrThrow("position_ms")), getLong(getColumnIndexOrThrow("duration_ms")),
            getIntOrNull("season"), getIntOrNull("episode"),
            getStringOrNull("next_episode_id"), getStringOrNull("next_episode_title"),
            getLong(getColumnIndexOrThrow("updated_at")),
            runCatching {
                val array = org.json.JSONArray(getString(getColumnIndexOrThrow("next_episodes")))
                (0 until array.length()).mapNotNull { index ->
                    array.optJSONObject(index)?.let { obj ->
                        val id = obj.optString("id")
                        if (id.isBlank()) null else NextEpisodePlayback(
                            id, obj.optString("title"),
                            if (obj.isNull("season")) null else obj.optInt("season"),
                            if (obj.isNull("episode")) null else obj.optInt("episode")
                        )
                    }
                }
            }.getOrDefault(emptyList())
        )
    }
    private fun android.database.Cursor.getStringOrNull(name: String): String? {
        val index = getColumnIndexOrThrow(name)
        return if (isNull(index)) null else getString(index)
    }
    private fun android.database.Cursor.getIntOrNull(name: String): Int? {
        val index = getColumnIndexOrThrow(name)
        return if (isNull(index)) null else getInt(index)
    }
}
