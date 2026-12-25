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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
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
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

private val Biru = Color(0xFF2979FF)
private val Hitam = Color(0xFF05070D)
private val Panel = Color(0xFF0D1424)

private data class Video(
    val title: String,
    val info: String,
    val cover: Bitmap?,
    val sd: String,
    val hd: String,
    val mp3: String,
    val foto: List<String>
)

class MainActivity : ComponentActivity() {
    private var video by mutableStateOf<Video?>(null)
    private var loading by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Biru, onPrimary = Color.White)) {
                var opening by remember { mutableStateOf(savedInstanceState == null) }
                if (opening) Opening { opening = false } else Screen()
            }
        }
    }

    // Cahaya berkumpul, kilatan, lalu nama muncul dengan kilau berjalan
    @Composable
    private fun Opening(selesai: () -> Unit) {
        val t = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            t.animateTo(1f, tween(3200, easing = LinearEasing))
            selesai()
        }
        fun fase(mulai: Float, akhir: Float) =
            ((t.value - mulai) / (akhir - mulai)).coerceIn(0f, 1f)

        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .graphicsLayer { alpha = 1f - fase(0.9f, 1f) },
            Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val kumpul = FastOutSlowInEasing.transform(fase(0f, 0.3f))
                if (kumpul < 1f) {
                    repeat(36) { i ->
                        val sudut = i * 2.4f
                        val arah = Offset(cos(sudut), sin(sudut))
                        val jauh = size.width * (0.9f + (i % 4) * 0.15f) * (1f - kumpul)
                        drawLine(
                            Biru.copy(alpha = kumpul),
                            center + arah * jauh,
                            center + arah * (jauh * 1.25f + 8f),
                            5f, StrokeCap.Round
                        )
                    }
                }
                val kilat = fase(0.27f, 0.55f)
                if (kilat > 0f && kilat < 1f) {
                    drawCircle(
                        Biru.copy(alpha = 1f - kilat),
                        radius = size.width * kilat,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(14f * (1f - kilat))
                    )
                }
                // Cahaya lembut di belakang nama
                val terang = fase(0.27f, 0.45f)
                if (terang > 0f) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Biru.copy(alpha = 0.35f * terang), Color.Transparent),
                            radius = size.width * 0.6f
                        ),
                        radius = size.width * 0.6f
                    )
                    // Bar loading di bawah nama
                    val lebar = size.width * 0.3f
                    val y = center.y + 90.dp.toPx()
                    val awal = Offset(center.x - lebar, y)
                    drawLine(Color(0xFF15213D), awal, Offset(center.x + lebar, y), 10f, StrokeCap.Round)
                    val isi = fase(0.4f, 0.88f)
                    if (isi > 0f) {
                        drawLine(Biru, awal, Offset(awal.x + 2 * lebar * isi, y), 10f, StrokeCap.Round)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val geser = fase(0.45f, 0.8f) * 900f - 200f
                val gaya = TextStyle(fontSize = 96.sp, fontWeight = FontWeight.Black)
                Box(
                    Modifier.graphicsLayer {
                        val p = fase(0.28f, 0.45f)
                        alpha = p
                        val besar = 1f + (1f - FastOutSlowInEasing.transform(p)) * 1.2f
                        scaleX = besar
                        scaleY = besar
                        // Berputar lalu berhenti agak miring supaya terasa 3D
                        rotationY = -70f + 55f * FastOutSlowInEasing.transform(fase(0.28f, 0.75f))
                        rotationX = 8f
                        cameraDistance = 12f * density
                    }
                ) {
                    // Lapisan samping huruf, dari paling belakang ke depan
                    for (i in 14 downTo 1) {
                        Text(
                            "Dika",
                            modifier = Modifier.graphicsLayer {
                                translationX = i * 2.2f
                                translationY = i * 2.2f
                            },
                            style = gaya.copy(
                                color = androidx.compose.ui.graphics.lerp(
                                    Color(0xFF1565FF), Color(0xFF061A4D), i / 14f
                                ),
                                shadow = if (i == 14) Shadow(Color(0xFF1565FF), blurRadius = 60f) else null
                            )
                        )
                    }
                    val geser = fase(0.45f, 0.8f) * 900f - 200f
                    Text(
                        "Dika",
                        style = gaya.copy(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF8FC0FF), Color.White, Color(0xFF8FC0FF)),
                                start = Offset(geser, 0f),
                                end = Offset(geser + 200f, 120f)
                            )
                        )
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "DOWNLOADER",
                    color = Color(0xFFB8D4FF),
                    fontSize = 16.sp,
                    letterSpacing = 8.sp,
                    modifier = Modifier.graphicsLayer {
                        val p = fase(0.5f, 0.7f)
                        alpha = p
                        translationY = (1f - p) * 40f
                    }
                )
            }
            // Watermark di bagian bawah opening
            Text(
                "by geris",
                color = Color(0xFF7C8DB0),
                fontSize = 14.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .safeDrawingPadding().padding(bottom = 32.dp)
                    .graphicsLayer { alpha = fase(0.5f, 0.7f) }
            )
        }
    }

    @Composable
    private fun Screen() {
        var link by remember { mutableStateOf("") }
        Column(
            Modifier.fillMaxSize().background(Hitam).safeDrawingPadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "DikaDownloader",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium
            )
            Text("Download video TikTok • v2.0", color = Color(0xFF7C8DB0))
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                placeholder = { Text("Tempel link TikTok di sini") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(onClick = {
                        val papan = getSystemService(Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                        val salinan = papan.primaryClip?.getItemAt(0)?.text?.toString()
                        if (salinan.isNullOrBlank()) toast("Belum ada link yang disalin")
                        else link = salinan.trim()
                    }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Tempel", tint = Biru)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Tombol(if (loading) "Harap tunggu..." else "Download", aktif = !loading) { search(link) }
            if (loading) {
                Spacer(Modifier.height(32.dp))
                CircularProgressIndicator(color = Biru)
                Spacer(Modifier.height(8.dp))
                Text("Sedang mengambil...", color = Color(0xFF7C8DB0))
            }
            video?.let { Result(it) }
        }
    }

    @Composable
    private fun Result(v: Video) {
        Spacer(Modifier.height(24.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                v.cover?.let {
                    Image(
                        it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                }
                Text(v.title, color = Color.White, maxLines = 2)
                Text(v.info, color = Color(0xFF7C8DB0))
                if (v.foto.isNotEmpty()) {
                    // Postingan foto
                    Tombol("Unduh semua foto (${v.foto.size})", urutan = 1) {
                        v.foto.forEachIndexed { i, url -> save(url, "${i + 1}.jpg", diam = true) }
                        toast("Mengunduh ${v.foto.size} foto ke galeri")
                    }
                    Tombol("Unduh MP3", utama = false, urutan = 2) { save(v.mp3, "mp3") }
                } else {
                    Tombol("Unduh MP4 HD", urutan = 1) { save(v.hd, "hd.mp4") }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tombol("Tanpa tanda air", Modifier.weight(1f), utama = false, urutan = 2) {
                            save(v.sd, "mp4")
                        }
                        Tombol("Unduh MP3", Modifier.weight(1f), utama = false, urutan = 3) {
                            save(v.mp3, "mp3")
                        }
                    }
                }
            }
        }
    }

    // Tombol beranimasi: muncul bergantian dan mengecil saat ditekan
    @Composable
    private fun Tombol(
        label: String,
        modifier: Modifier = Modifier.fillMaxWidth(),
        utama: Boolean = true,
        aktif: Boolean = true,
        urutan: Int = 0,
        onClick: () -> Unit
    ) {
        val sumber = remember { MutableInteractionSource() }
        val ditekan by sumber.collectIsPressedAsState()
        val skala by animateFloatAsState(if (ditekan) 0.94f else 1f, label = "skala")
        val muncul = remember { Animatable(if (urutan == 0) 1f else 0f) }
        LaunchedEffect(Unit) {
            delay(urutan * 120L)
            muncul.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 300f))
        }
        val gaya = modifier.height(52.dp).graphicsLayer {
            scaleX = skala
            scaleY = skala
            alpha = muncul.value.coerceIn(0f, 1f)
            translationY = (1f - muncul.value) * 80f
        }
        val bentuk = RoundedCornerShape(14.dp)
        if (utama) {
            Button(onClick, gaya, enabled = aktif, shape = bentuk, interactionSource = sumber) {
                Text(label)
            }
        } else {
            OutlinedButton(
                onClick, gaya, enabled = aktif, shape = bentuk,
                border = BorderStroke(1.dp, Biru),
                contentPadding = PaddingValues(horizontal = 8.dp),
                interactionSource = sumber
            ) { Text(label, maxLines = 1) }
        }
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
                    mp3 = full("music"),
                    foto = d.optJSONArray("images")?.let { a ->
                        List(a.length()) { a.getString(it) }
                    } ?: emptyList()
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

    private fun save(url: String, extension: String, diam: Boolean = false) {
        if (!URLUtil.isNetworkUrl(url)) {
            toast("File tidak tersedia")
            return
        }
        // Android 8-9 perlu izin penyimpanan yang diminta saat aplikasi berjalan
        val izin = android.Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (android.os.Build.VERSION.SDK_INT <= 28 &&
            checkSelfPermission(izin) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(izin), 1)
            toast("Izinkan akses penyimpanan, lalu tekan unduh lagi")
            return
        }
        try {
            val name = "tiktok_${System.currentTimeMillis()}.$extension"
            // Foto ke Pictures, video ke Movies, MP3 ke Music
            val folder = when {
                extension == "mp3" -> Environment.DIRECTORY_MUSIC
                extension.endsWith("jpg") -> Environment.DIRECTORY_PICTURES
                else -> Environment.DIRECTORY_MOVIES
            }
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(folder, "DikaDownloader/$name")
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            if (!diam) toast(if (extension == "mp3") "Mengunduh ke folder Music" else "Mengunduh ke galeri")
        } catch (e: Exception) {
            toast("Gagal: ${e.message}")
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
