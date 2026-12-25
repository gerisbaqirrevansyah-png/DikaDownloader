package com.example.dikadownloader

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Video(
    val judul: String, val cover: String, val url: String, val author: String,
    val suka: Int, val waktu: Long, val musik: String, val foto: List<String>
)

object TikTokApi {
    private const val BASE = "https://www.tikwm.com"

    private fun penuh(u: String) = if (u.startsWith("/")) BASE + u else u

    private fun ambil(path: String): JSONObject {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        try {
            val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            check(json.optInt("code", -1) == 0) { json.optString("msg", "Gagal") }
            return json.getJSONObject("data")
        } finally {
            c.disconnect()
        }
    }

    private fun baca(v: JSONObject): Video {
        val gambar = v.optJSONArray("images")
        return Video(
            v.optString("title"),
            penuh(v.optString("cover")),
            penuh(v.optString("play")),
            v.optJSONObject("author")?.optString("nickname") ?: "",
            v.optInt("digg_count"),
            v.optLong("create_time"),
            penuh(v.optString("music")),
            if (gambar == null) emptyList() else (0 until gambar.length()).map { penuh(gambar.getString(it)) }
        )
    }

    // Panggil di background thread, jangan di UI thread.
    fun cari(kata: String): List<Video> {
        val q = URLEncoder.encode(kata, "UTF-8")
        val arr = ambil("/api/feed/search?keywords=$q&count=20").getJSONArray("videos")
        return (0 until arr.length()).map { baca(arr.getJSONObject(it)) }
    }

    fun detail(link: String): Video = baca(ambil("/api/?url=" + URLEncoder.encode(link, "UTF-8")))
}
