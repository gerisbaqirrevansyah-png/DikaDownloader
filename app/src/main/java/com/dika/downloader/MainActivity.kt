package com.dika.downloader

import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

private val Purple = Color(0xFF7B2FF7)

private data class Video(
    val title: String,
    val info: String,
    val cover: Bitmap?,
    val sd: String,
    val hd: String,
    val mp3: String
)

class MainActivity : ComponentActivity() {
    private var video by mutableStateOf<Video?>(null)
    private var loading by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Purple, onPrimary = Color.White)) {
                Screen()
            }
        }
    }

    @Composable
    private fun Screen() {
        var link by remember { mutableStateOf("") }
        Box(
            Modifier.fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF4A32E8), Color(0xFFC000E8))))
        ) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Download Video TikTok",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    placeholder = { Text("Tempel link TikTok di sini") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { search(link) },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD600),
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (loading) "Harap tunggu..." else "Download") }
                video?.let { Result(it) }
            }
        }
    }

    @Composable
    private fun Result(v: Video) {
        Spacer(Modifier.height(24.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF262B66)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                v.cover?.let {
                    Image(
                        it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(v.title, color = Color.White, maxLines = 2)
                Text(v.info, color = Color.LightGray)
                Spacer(Modifier.height(8.dp))
                Option("Tanpa tanda air") { save(v.sd, "mp4") }
                Option("Tanpa tanda air HD") { save(v.hd, "hd.mp4") }
                Option("Unduh MP3") { save(v.mp3, "mp3") }
            }
        }
    }

    @Composable
    private fun Option(label: String, onClick: () -> Unit) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text(label) }
    }

    private fun search(input: String) {
        val url = Regex("https?://\\S+").find(input)?.value
        if (url == null || Uri.parse(url).host?.endsWith("tiktok.com") != true) {
            toast("Masukkan link TikTok yang benar")
            return
        }
        loading = true
        video = null
        thread {
            try {
                val api = "https://www.tikwm.com/api/?hd=1&url=" + URLEncoder.encode(url, "UTF-8")
                val json = JSONObject(fetch(api).decodeToString())
                if (json.getInt("code") != 0) throw Exception(json.optString("msg"))
                val d = json.getJSONObject("data")
                fun full(key: String): String {
                    val s = d.optString(key)
                    return if (s.startsWith("/")) "https://www.tikwm.com$s" else s
                }
                val cover = try {
                    val bytes = fetch(full("cover"))
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (e: Exception) {
                    null
                }
                val result = Video(
                    title = d.optString("title"),
                    info = "Suka ${d.optInt("digg_count")}  •  Komentar ${d.optInt("comment_count")}",
                    cover = cover,
                    sd = full("play"),
                    hd = full("hdplay").ifEmpty { full("play") },
                    mp3 = full("music")
                )
                runOnUiThread { video = result; loading = false }
            } catch (e: Exception) {
                runOnUiThread { toast("Gagal: ${e.message}"); loading = false }
            }
        }
    }

    private fun fetch(address: String): ByteArray {
        val connection = URL(address).openConnection()
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        return connection.getInputStream().use { it.readBytes() }
    }

    private fun save(url: String, extension: String) {
        if (!URLUtil.isNetworkUrl(url)) {
            toast("File tidak tersedia")
            return
        }
        try {
            val name = "tiktok_${System.currentTimeMillis()}.$extension"
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            toast("Mengunduh $name")
        } catch (e: Exception) {
            toast("Gagal: ${e.message}")
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
