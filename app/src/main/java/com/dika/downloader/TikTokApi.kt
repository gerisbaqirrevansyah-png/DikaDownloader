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
    private const val DOWN = "https://tdownv4.sl-bjs.workers.dev/"
    private const val AGEN = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    private fun penuh(u: String) = if (u.startsWith("/")) BASE + u else u

    private fun enkode(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun ambil(path: String, isiForm: String): JSONObject {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("User-Agent", AGEN)
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            c.outputStream.use { it.write(isiForm.toByteArray()) }

            val kode = c.responseCode
            val aliran = if (kode in 200..299) c.inputStream else c.errorStream
            val teks = aliran?.bufferedReader()?.use { it.readText() } ?: ""
            check(kode in 200..299) { "server menolak (kode $kode)" }
            check(teks.trimStart().startsWith("{")) { "balasan server bukan data (kode $kode)" }

            val json = JSONObject(teks)
            check(json.optInt("code", -1) == 0) { json.optString("msg", "permintaan ditolak") }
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
        val data = ambil("/api/feed/search", "keywords=${enkode(kata)}&count=20&cursor=0")
        val arr = data.optJSONArray("videos") ?: return emptyList()
        return (0 until arr.length()).map { baca(arr.getJSONObject(it)) }
    }

    fun profil(nama: String): List<Video> {
        val data = ambil("/api/user/posts", "unique_id=${enkode(nama)}&count=20&cursor=0")
        val arr = data.optJSONArray("videos") ?: return emptyList()
        return (0 until arr.length()).map { baca(arr.getJSONObject(it)) }
    }

    // Pakai API baru (tdownv4) supaya download dan share tidak kena 403.
    fun detail(link: String): Video {
        val c = URL(DOWN + "?down=" + enkode(link)).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        try {
            c.requestMethod = "GET"
            c.setRequestProperty("User-Agent", AGEN)
            c.setRequestProperty("Accept", "application/json")

            val kode = c.responseCode
            val aliran = if (kode in 200..299) c.inputStream else c.errorStream
            val teks = aliran?.bufferedReader()?.use { it.readText() } ?: ""
            check(kode in 200..299) { "server menolak (kode $kode)" }
            check(teks.trimStart().startsWith("{")) { "balasan server bukan data (kode $kode)" }

            val j = JSONObject(teks)
            val unduh = j.optString("download_url")
            check(unduh.isNotEmpty()) { "link video tidak ditemukan" }
            val pembuat = j.optJSONObject("author")
            return Video(
                j.optString("title"),
                "",
                unduh,
                pembuat?.optString("nickname") ?: "",
                pembuat?.optInt("like_count") ?: 0,
                0L,
                pembuat?.optString("audio_url") ?: "",
                emptyList()
            )
        } finally {
            c.disconnect()
        }
    }
}
