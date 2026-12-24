package com.dika.downloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DikaColors = darkColorScheme(
    primary = Color(0xFFB14CFF),
    background = Color(0xFF0B0712),
    surface = Color(0xFF151021)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = DikaColors) {
                Surface(Modifier.fillMaxSize()) {
                    var link by remember { mutableStateOf("") }
                    Column(
                        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Dika Downloader",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(Modifier.height(24.dp))
                        OutlinedTextField(
                            value = link,
                            onValueChange = { link = it },
                            label = { Text("Tempel link file") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { download(link.trim()) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Download") }
                    }
                }
            }
        }
    }

    private fun download(url: String) {
        val message = try {
            val name = URLUtil.guessFileName(url, null, null)
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            "Mengunduh $name"
        } catch (e: Exception) {
            "Gagal: ${e.message}"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
