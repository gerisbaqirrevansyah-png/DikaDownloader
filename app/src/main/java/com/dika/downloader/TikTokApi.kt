fun detail(link: String): Video {
    val c = URL("https://tdownv4.sl-bjs.workers.dev/?down=${enkode(link)}")
        .openConnection() as HttpURLConnection
    c.connectTimeout = 15000
    c.readTimeout = 20000
    try {
        c.setRequestProperty("User-Agent", AGEN)
        val kode = c.responseCode
        val aliran = if (kode in 200..299) c.inputStream else c.errorStream
        val teks = aliran?.bufferedReader()?.use { it.readText() } ?: ""
        check(kode in 200..299) { "server menolak (kode $kode)" }
        check(teks.trimStart().startsWith("{")) { "balasan server bukan data (kode $kode)" }

        val j = JSONObject(teks)
        val a = j.optJSONObject("author")
        return Video(
            j.optString("title"),
            a?.optString("avatar") ?: "",
            j.optString("download_url"),
            a?.optString("nickname") ?: "",
            a?.optInt("like_count") ?: 0,
            0L,
            a?.optString("audio_url") ?: "",
            emptyList()
        )
    } finally {
        c.disconnect()
    }
}
