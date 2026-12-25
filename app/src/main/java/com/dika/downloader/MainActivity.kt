package com.example.dikadownloader

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val latar = Color.parseColor("#0B0C10")
    private val kartu = Color.parseColor("#191B23")
    private val emas = Color.parseColor("#E7C272")
    private val putih = Color.parseColor("#F4F1EA")
    private val abu = Color.parseColor("#8C8F9A")

    private val kerja = Executors.newFixedThreadPool(4)
    private val ui = Handler(Looper.getMainLooper())
    private val simpan by lazy { getSharedPreferences("dika", MODE_PRIVATE) }
    private lateinit var isi: LinearLayout
    private val menu = mutableListOf<TextView>()
    private var halaman = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val akar = kolom()
        akar.setBackgroundColor(latar)
        akar.fitsSystemWindows = true
        isi = kolom()
        isi.setPadding(dp(16), dp(16), dp(16), dp(16))
        val gulir = ScrollView(this)
        gulir.addView(isi)
        akar.addView(gulir, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this)
        nav.setBackgroundColor(kartu)
        listOf("Beranda", "Jelajah", "Riwayat", "Favorit", "Atur").forEachIndexed { i, nama ->
            val t = teks(nama, 12f, abu, true)
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(16), 0, dp(16))
            t.setOnClickListener { buka(i) }
            menu.add(t)
            nav.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        akar.addView(nav)
        setContentView(akar)
        if (Build.VERSION.SDK_INT < 29 &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
        buka(0)
    }

    private fun buka(i: Int) {
        halaman = i
        menu.forEachIndexed { n, t -> t.setTextColor(if (n == i) emas else abu) }
        isi.removeAllViews()
        val judul = teks("DikaDownloader", 28f, emas, false)
        judul.typeface = Typeface.create("serif", Typeface.BOLD_ITALIC)
        tambah(judul)
        when (i) {
            0 -> beranda()
            1 -> jelajah("")
            2 -> daftar("riwayat", "Belum ada jejak unduhan.") { }
            3 -> daftar("favorit", "Belum ada pencarian favorit.") { kata ->
                buka(1); isi.removeViews(1, isi.childCount - 1); jelajah(kata)
            }
            else -> atur()
        }
        val cap = teks("G E R I S D E V", 11f, abu, false)
        cap.gravity = Gravity.CENTER
        cap.setPadding(0, dp(28), 0, 0)
        tambah(cap)
    }

    private fun beranda() {
        tambah(teks("Simpan momen favoritmu.", 14f, abu, false))
        val link = input("Tempel tautan TikTok di sini")
        val kotakLink = LinearLayout(this)
        kotakLink.background = bulat(kartu)
        kotakLink.gravity = Gravity.CENTER_VERTICAL
        link.background = null
        kotakLink.addView(link, LinearLayout.LayoutParams(0, -2, 1f))
        val tempel = teks("📋", 20f, emas, false)
        tempel.contentDescription = "Tempel tautan"
        tempel.setPadding(dp(14), dp(12), dp(16), dp(12))
        tempel.setOnClickListener {
            val klip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            link.setText(klip.primaryClip?.getItemAt(0)?.coerceToText(this) ?: "")
        }
        kotakLink.addView(tempel)
        tambah(kotakLink)
        val status = teks("", 13f, abu, false)
        val putar = ProgressBar(this)
        putar.visibility = View.GONE
        fun mulai(jenis: String) {
            val l = link.text.toString().trim()
            if (l.isEmpty()) { status.text = "Tautannya masih kosong."; return }
            putar.visibility = View.VISIBLE
            status.text = "Meracik unduhanmu…"
            latarKerja({ TikTokApi.detail(l) }, { e ->
                putar.visibility = View.GONE
                status.text = "Gagal: ${e.message}"
            }) { v ->
                putar.visibility = View.GONE
                unduh(v, jenis, status)
            }
        }
        tambah(tombol("Unduh Video", true) { mulai("video") })
        tambah(tombol("Ambil Audio (MP3)", false) { mulai("mp3") })
        tambah(tombol("Simpan Foto", false) { mulai("foto") })
        tambah(putar)
        tambah(status)
    }

    private fun jelajah(awal: String) {
        val cari = input("Cari lagu, kreator, atau suasana")
        cari.imeOptions = EditorInfo.IME_ACTION_SEARCH
        val status = teks("", 13f, abu, false)
        val hasil = kolom()
        fun jalan() {
            val k = cari.text.toString().trim()
            if (k.isEmpty()) return
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(cari.windowToken, 0)
            status.text = "Menelusuri…"
            hasil.removeAllViews()
            hasil.addView(ProgressBar(this))
            latarKerja({ TikTokApi.cari(k) }, { e ->
                hasil.removeAllViews()
                status.text = "Gagal: ${e.message}"
            }) { list ->
                hasil.removeAllViews()
                status.text = if (list.isEmpty()) "Tidak ada hasil." else "${list.size} video ditemukan"
                list.chunked(2).forEach { pasang ->
                    val baris = LinearLayout(this)
                    pasang.forEach { baris.addView(kotak(it, status), LinearLayout.LayoutParams(0, -2, 1f)) }
                    if (pasang.size == 1) baris.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                    hasil.addView(baris)
                }
            }
        }
        cari.setOnEditorActionListener { _, _, _ -> jalan(); true }
        tambah(cari)
        tambah(tombol("Cari", true) { jalan() })
        tambah(tombol("♡ Simpan ke Favorit", false) {
            val k = cari.text.toString().trim()
            if (k.isNotEmpty()) { catat("favorit", k); status.text = "Tersimpan di Favorit." }
        })
        tambah(status)
        tambah(hasil)
        if (awal.isNotEmpty()) { cari.setText(awal); jalan() }
    }

    private fun kotak(v: Video, status: TextView): View {
        val k = kolom()
        k.setPadding(dp(3), dp(3), dp(3), dp(12))
        val gambar = ImageView(this)
        gambar.scaleType = ImageView.ScaleType.CENTER_CROP
        gambar.background = bulat(kartu)
        gambar.clipToOutline = true
        k.addView(gambar, LinearLayout.LayoutParams(-1, dp(250)))
        kerja.execute {
            try {
                val o = BitmapFactory.Options()
                o.inSampleSize = 2
                val bmp = URL(v.cover).openStream().use { BitmapFactory.decodeStream(it, null, o) }
                ui.post { gambar.setImageBitmap(bmp) }
            } catch (_: Exception) { }
        }
        val j = teks(v.judul, 13f, putih, false)
        j.maxLines = 2
        k.addView(j)
        val tgl = SimpleDateFormat("d MMM", Locale("id")).format(Date(v.waktu * 1000))
        k.addView(teks("${v.author} · $tgl · ♡ ${v.suka}", 11f, abu, false))
        k.setOnClickListener { unduh(v, if (v.foto.isEmpty()) "video" else "foto", status) }
        return k
    }

    private fun unduh(v: Video, jenis: String, status: TextView) {
        val tautan = when (jenis) {
            "mp3" -> listOf(v.musik)
            "foto" -> v.foto
            else -> listOf(v.url)
        }.filter { it.startsWith("http") }
        if (tautan.isEmpty()) { status.text = "Konten ini tidak punya $jenis."; return }
        val akhiran = if (jenis == "mp3") "mp3" else if (jenis == "foto") "jpg" else "mp4"
        try {
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            tautan.forEachIndexed { i, u ->
                val nama = "Dika_${System.currentTimeMillis()}_$i.$akhiran"
                val r = DownloadManager.Request(Uri.parse(u))
                    .setTitle(nama)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nama)
                if (simpan.getBoolean("wifi", false)) r.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI)
                dm.enqueue(r)
            }
            catat("riwayat", v.judul.ifEmpty { "Tanpa judul" })
            status.text = "Unduhan berjalan. Pantau di notifikasi."
            Toast.makeText(this, status.text, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            status.text = "Gagal: ${e.message}"
        }
    }

    private fun daftar(kunci: String, kosong: String, klik: (String) -> Unit) {
        val semua = simpan.getString(kunci, "")!!.split("\n").filter { it.isNotEmpty() }
        if (semua.isEmpty()) tambah(teks(kosong, 14f, abu, false))
        semua.forEach { s -> tambah(tombol(s, false) { klik(s) }) }
    }

    private fun atur() {
        val wifi = simpan.getBoolean("wifi", false)
        tambah(tombol("Hanya Wi-Fi  •  ${if (wifi) "Aktif" else "Mati"}", false) {
            simpan.edit().putBoolean("wifi", !wifi).apply(); buka(4)
        })
        tambah(tombol("Bersihkan Riwayat", false) {
            AlertDialog.Builder(this).setMessage("Hapus semua riwayat?")
                .setPositiveButton("Hapus") { _, _ -> simpan.edit().remove("riwayat").apply() }
                .setNegativeButton("Batal", null).show()
        })
        tambah(teks("DikaDownloader v3 · Dirancang oleh GERISDEV", 12f, abu, false))
    }

    private fun catat(kunci: String, nilai: String) {
        val bersih = nilai.replace("\n", " ")
        val lama = simpan.getString(kunci, "")!!.split("\n").filter { it.isNotEmpty() && it != bersih }
        simpan.edit().putString(kunci, (listOf(bersih) + lama).take(30).joinToString("\n")).apply()
    }

    private fun <T> latarKerja(tugas: () -> T, gagal: (Exception) -> Unit, sukses: (T) -> Unit) {
        val asal = halaman
        kerja.execute {
            try {
                val h = tugas()
                ui.post { if (asal == halaman) sukses(h) }
            } catch (e: Exception) {
                ui.post { if (asal == halaman) gagal(e) }
            }
        }
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun kolom() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun bulat(warna: Int) = GradientDrawable().apply { setColor(warna); cornerRadius = dp(14).toFloat() }

    private fun teks(s: String, ukuran: Float, warna: Int, tebal: Boolean) = TextView(this).apply {
        text = s
        textSize = ukuran
        setTextColor(warna)
        typeface = Typeface.create(if (tebal) "sans-serif-medium" else "sans-serif-light", Typeface.NORMAL)
        letterSpacing = 0.02f
    }

    private fun input(petunjuk: String) = EditText(this).apply {
        hint = petunjuk
        setHintTextColor(abu)
        setTextColor(putih)
        textSize = 14f
        inputType = InputType.TYPE_CLASS_TEXT
        background = bulat(kartu)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun tombol(s: String, utama: Boolean, aksi: () -> Unit) =
        teks(s, 14f, if (utama) latar else putih, true).apply {
            gravity = Gravity.CENTER
            background = bulat(if (utama) emas else kartu)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setOnClickListener { aksi() }
        }

    private fun tambah(v: View) {
        val p = LinearLayout.LayoutParams(-1, -2)
        p.topMargin = dp(10)
        isi.addView(v, p)
    }
}
