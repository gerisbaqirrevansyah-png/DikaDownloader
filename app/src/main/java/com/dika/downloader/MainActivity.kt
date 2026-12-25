package com.example.dikadownloader

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.*
import android.graphics.drawable.Drawable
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
    private val gelap by lazy { simpan.getBoolean("gelap", true) }
    private val latar by lazy { warna("#14131C", "#FBF7EC") }
    private val kartu by lazy { warna("#211F2B", "#FFFFFF") }
    private val tinta = Color.parseColor("#14131C")
    private val pink = Color.parseColor("#E7C272")
    private val cyan = Color.parseColor("#E7C272")
    private val hijau = Color.parseColor("#E7C272")
    private val kuning = Color.parseColor("#E7C272")
    private val ungu = Color.parseColor("#E7C272")
    private val putih by lazy { warna("#F4F1EA", "#14131C") }
    private val abu by lazy { warna("#9C99A8", "#6B675C") }

    private fun warna(g: String, t: String) = Color.parseColor(if (gelap) g else t)

    private val kerja = Executors.newFixedThreadPool(4)
    private val ui = Handler(Looper.getMainLooper())
    private val simpan by lazy { getSharedPreferences("dika", MODE_PRIVATE) }
    private lateinit var isi: LinearLayout
    private val menu = mutableListOf<ImageView>()
    private var halaman = 0
    private var contoh: List<Video> = emptyList()
    private var idUnduhan = -1L
    private var teksProgres: TextView? = null
    private var batang: ProgressBar? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = latar
        window.navigationBarColor = kartu
        window.decorView.systemUiVisibility = if (gelap) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        idUnduhan = b?.getLong("unduhan", -1L) ?: -1L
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
        nav.setPadding(dp(6), dp(8), dp(6), dp(8))
        listOf("Beranda", "Jelajah", "Riwayat", "Favorit", "Atur").forEachIndexed { i, nama ->
            val t = ImageView(this)
            t.setImageDrawable(Ikon(i))
            t.contentDescription = nama
            t.scaleType = ImageView.ScaleType.CENTER
            t.setOnClickListener { buka(i) }
            menu.add(t)
            nav.addView(t, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        akar.addView(nav)
        setContentView(akar)
        if (Build.VERSION.SDK_INT < 29 &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
        buka(b?.getInt("halaman") ?: 0)
        if (b == null) pembuka()
    }

    private fun pembuka() {
        val layar = kolom()
        layar.gravity = Gravity.CENTER
        layar.setBackgroundColor(tinta)
        layar.isClickable = true
        val logo = ImageView(this)
        logo.setImageResource(resources.getIdentifier("ic_splash", "drawable", packageName))
        layar.addView(logo, LinearLayout.LayoutParams(dp(96), dp(96)))
        val nama = teks("DIKA DOWN", 24f, Color.WHITE, true)
        nama.typeface = Typeface.create("serif", Typeface.NORMAL)
        nama.letterSpacing = 0.25f
        nama.setPadding(0, dp(18), 0, dp(20))
        nama.gravity = Gravity.CENTER
        layar.addView(nama)
        val garis = View(this)
        garis.setBackgroundColor(Color.parseColor("#E7C272"))
        garis.pivotX = 0f
        garis.scaleX = 0f
        layar.addView(garis, LinearLayout.LayoutParams(dp(120), dp(2)))
        addContentView(layar, android.view.ViewGroup.LayoutParams(-1, -1))
        garis.animate().scaleX(1f).setDuration(1200).start()
        ui.postDelayed({ (layar.parent as? android.view.ViewGroup)?.removeView(layar) }, 1300)
    }

    override fun onSaveInstanceState(out: Bundle) {
        out.putInt("halaman", halaman)
        out.putLong("unduhan", idUnduhan)
        super.onSaveInstanceState(out)
    }

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        kerja.shutdown()
        super.onDestroy()
    }

    private fun buka(i: Int, awal: String = "") {
        halaman = i
        menu.forEachIndexed { n, t ->
            t.setColorFilter(if (n == i) tinta else abu)
            t.background = if (n == i) bulat(pink) else null
        }
        isi.removeAllViews()
        val kepala = LinearLayout(this)
        kepala.gravity = Gravity.CENTER_VERTICAL
        val logo = ImageView(this)
        logo.setImageResource(resources.getIdentifier("ic_dd", "drawable", packageName))
        kepala.addView(logo, LinearLayout.LayoutParams(dp(40), dp(40)))
        val nama = teks("DIKA DOWN", 24f, putih, true)
        nama.setPadding(dp(10), 0, 0, 0)
        kepala.addView(nama, LinearLayout.LayoutParams(0, -2, 1f))
        val lonceng = teks("🔔", 20f, putih, false)
        lonceng.contentDescription = "Buka unduhan"
        lonceng.setPadding(dp(12), dp(8), dp(4), dp(8))
        lonceng.setOnClickListener { bukaUnduhan() }
        kepala.addView(lonceng)
        tambah(kepala)
        when (i) {
            0 -> beranda()
            1 -> jelajah(awal)
            2 -> daftar("riwayat", "Belum ada unduhan.") { bukaUnduhan() }
            3 -> daftar("favorit", "Belum ada pencarian favorit.") { buka(1, it) }
            else -> atur()
        }
        val cap = teks("G E R I S D E V", 11f, abu, false)
        cap.gravity = Gravity.CENTER
        cap.setPadding(0, dp(24), 0, 0)
        tambah(cap)
    }

    private fun beranda() {
        val hero = kolom()
        hero.background = bulat(pink)
        hero.setPadding(dp(18), dp(18), dp(18), dp(18))
        hero.addView(teks("Simpan video favoritmu", 20f, tinta, true))
        val link = input("Tempel tautan TikTok di sini", Color.WHITE, tinta)
        val status = teks("", 13f, abu, false)

        fun mulai(jenis: String) {
            val l = link.text.toString().trim()
            if (!l.startsWith("http")) { status.text = "Tempel tautan TikTok dulu."; return }
            status.text = "Menyiapkan unduhan…"
            latarKerja({ TikTokApi.detail(l) }, { status.text = "Gagal: ${it.message}" }) {
                unduh(it, jenis, status)
            }
        }

        val baris = LinearLayout(this)
        baris.gravity = Gravity.CENTER_VERTICAL
        baris.addView(link, LinearLayout.LayoutParams(0, -2, 1f))
        fun ikon(s: String, nama: String, aksi: () -> Unit) {
            val t = teks(s, 20f, tinta, false)
            t.contentDescription = nama
            t.setPadding(dp(10), dp(8), 0, dp(8))
            t.setOnClickListener { aksi() }
            baris.addView(t)
        }
        ikon("📋", "Tempel") {
            val klip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            link.setText(klip.primaryClip?.getItemAt(0)?.coerceToText(this) ?: "")
        }
        val p = LinearLayout.LayoutParams(-1, -2)
        p.topMargin = dp(12)
        hero.addView(baris, p)
        tambah(hero)
        if (simpan.getBoolean("tempel", false)) link.postDelayed({
            val klip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val t = klip.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() ?: ""
            if (link.text.isEmpty() && t.contains("tiktok.com")) link.setText(t)
        }, 500)

        fun petak(ikon: String, nama: String, warna: Int, aksi: () -> Unit): View {
            val k = kolom()
            k.gravity = Gravity.CENTER
            val t = teks(ikon, 26f, tinta, true)
            t.gravity = Gravity.CENTER
            t.background = bulat(warna)
            k.addView(t, LinearLayout.LayoutParams(dp(62), dp(62)))
            k.addView(teks(nama, 13f, putih, false).apply { gravity = Gravity.CENTER })
            k.setOnClickListener { aksi() }
            return k
        }
        fun pasang(a: View, b: View) {
            val r = LinearLayout(this)
            r.addView(a, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
            tambah(r)
        }
        pasang(petak("▶", "Video", cyan) { mulai("video") }, petak("♫", "MP3", hijau) { mulai("mp3") })
        pasang(petak("▣", "Foto", kuning) { mulai("foto") }, petak("☺", "Profil", ungu) {
            val n = link.text.toString().trim().removePrefix("@")
            if (n.isEmpty() || n.startsWith("http")) status.text = "Ketik username di kotak atas, lalu tekan Profil."
            else buka(1, "@$n")
        })
        tambah(status)

        val prog = teks("", 13f, warna("#E7C272", "#7A5A12"), false)
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        teksProgres = prog
        batang = bar
        prog.visibility = View.GONE
        bar.visibility = View.GONE
        tambah(prog)
        tambah(bar)
        pantau()

        if (!simpan.getBoolean("jelajahi", true)) return
        tambah(tombol("Jelajahi  •  Lihat semua", false) { buka(1, "lucu") })
        val hasil = LinearLayout(this)
        tambah(hasil)
        fun tampil(list: List<Video>) {
            hasil.removeAllViews()
            list.take(2).forEach { hasil.addView(kotak(it, status), LinearLayout.LayoutParams(0, -2, 1f)) }
        }
        if (contoh.isNotEmpty()) tampil(contoh)
        else latarKerja({ TikTokApi.cari("lucu") }, { }) {
            contoh = it
            tampil(it)
        }
    }

    private fun jelajah(awal: String) {
        val cari = input("Cari video atau @username", kartu, putih)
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
            latarKerja({
                if (k.startsWith("@")) TikTokApi.profil(k.drop(1)) else TikTokApi.cari(k)
            }, { status.text = "Gagal: ${it.message}" }) { list ->
                hasil.removeAllViews()
                status.text = if (list.isEmpty()) "Tidak ada hasil." else "${list.size} video ditemukan"
                list.chunked(2).forEach { pasang ->
                    val r = LinearLayout(this)
                    pasang.forEach { r.addView(kotak(it, status), LinearLayout.LayoutParams(0, -2, 1f)) }
                    if (pasang.size == 1) r.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                    hasil.addView(r)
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
        tambah(tombol("Cari di TikTok", false) {
            val k = cari.text.toString().trim()
            if (k.isNotEmpty()) startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.tiktok.com/search?q=" + Uri.encode(k))))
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
        k.addView(gambar, LinearLayout.LayoutParams(-1, dp(220)))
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
                idUnduhan = dm.enqueue(r)
            }
            catat("riwayat", v.judul.ifEmpty { "Tanpa judul" })
            status.text = "Unduhan berjalan."
            Toast.makeText(this, status.text, Toast.LENGTH_SHORT).show()
            pantau()
        } catch (e: Exception) {
            status.text = "Gagal: ${e.message}"
        }
    }

    private val cek = object : Runnable {
        override fun run() {
            if (idUnduhan < 0) return
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            var lanjut = false
            dm.query(DownloadManager.Query().setFilterById(idUnduhan))?.use { c ->
                if (c.moveToFirst()) {
                    val s = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val ada = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val persen = if (total > 0) (ada * 100 / total).toInt() else 0
                    teksProgres?.visibility = View.VISIBLE
                    batang?.visibility = View.VISIBLE
                    batang?.progress = if (s == DownloadManager.STATUS_SUCCESSFUL) 100 else persen
                    teksProgres?.text = when (s) {
                        DownloadManager.STATUS_SUCCESSFUL -> "Unduhan selesai"
                        DownloadManager.STATUS_FAILED -> "Unduhan gagal"
                        DownloadManager.STATUS_PAUSED -> "Menunggu jaringan"
                        else -> "Mengunduh $persen%"
                    }
                    lanjut = s != DownloadManager.STATUS_SUCCESSFUL && s != DownloadManager.STATUS_FAILED
                }
            }
            if (lanjut) ui.postDelayed(this, 700)
        }
    }

    private fun pantau() {
        ui.removeCallbacks(cek)
        ui.post(cek)
    }

    private fun bukaUnduhan() {
        try {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (e: Exception) {
            Toast.makeText(this, "Buka folder Download lewat pengelola file.", Toast.LENGTH_LONG).show()
        }
    }

    private fun daftar(kunci: String, kosong: String, klik: (String) -> Unit) {
        val semua = simpan.getString(kunci, "")!!.split("\n").filter { it.isNotEmpty() }
        if (semua.isEmpty()) tambah(teks(kosong, 14f, abu, false))
        semua.forEach { s -> tambah(tombol(s, false) { klik(s) }) }
    }

    private fun atur() {
        fun saklar(judul: String, kunci: String, bawaan: Boolean) {
            val sk = Switch(this)
            sk.text = judul
            sk.textSize = 14f
            sk.setTextColor(putih)
            sk.background = bulat(kartu)
            sk.setPadding(dp(16), dp(14), dp(16), dp(14))
            sk.isChecked = simpan.getBoolean(kunci, bawaan)
            if (Build.VERSION.SDK_INT >= 23) {
                sk.thumbTintList = android.content.res.ColorStateList.valueOf(pink)
                sk.trackTintList = android.content.res.ColorStateList.valueOf(abu)
            }
            sk.setOnCheckedChangeListener { _, aktif ->
                simpan.edit().putBoolean(kunci, aktif).apply()
                if (kunci == "gelap") sk.postDelayed({ recreate() }, 250)
            }
            tambah(sk)
        }
        fun hapus(judul: String, kunci: String) {
            tambah(tombol(judul, false) {
                AlertDialog.Builder(this).setMessage("$judul?")
                    .setPositiveButton("Hapus") { _, _ -> simpan.edit().remove(kunci).apply() }
                    .setNegativeButton("Batal", null).show()
            })
        }
        saklar("Mode gelap", "gelap", true)
        saklar("Hanya Wi-Fi", "wifi", false)
        saklar("Tempel otomatis", "tempel", false)
        saklar("Jelajahi di beranda", "jelajahi", true)
        hapus("Bersihkan riwayat", "riwayat")
        hapus("Bersihkan favorit", "favorit")
        tambah(teks("DIKA DOWN v4 · Dirancang oleh GERISDEV", 12f, abu, false))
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
    private fun bulat(warna: Int) = GradientDrawable().apply { setColor(warna); cornerRadius = dp(18).toFloat() }

    private fun teks(s: String, ukuran: Float, warna: Int, tebal: Boolean) = TextView(this).apply {
        text = s
        textSize = ukuran
        setTextColor(warna)
        if (tebal) setTypeface(typeface, Typeface.BOLD)
    }

    private fun input(petunjuk: String, dasar: Int, warna: Int) = EditText(this).apply {
        hint = petunjuk
        setHintTextColor(Color.GRAY)
        setTextColor(warna)
        textSize = 14f
        inputType = InputType.TYPE_CLASS_TEXT
        background = bulat(dasar)
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    private fun tombol(s: String, utama: Boolean, aksi: () -> Unit) =
        teks(s, 14f, if (utama) tinta else putih, true).apply {
            gravity = Gravity.CENTER
            background = bulat(if (utama) pink else kartu)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setOnClickListener { aksi() }
        }

    private fun tambah(v: View) {
        val p = LinearLayout.LayoutParams(-1, -2)
        p.topMargin = dp(10)
        isi.addView(v, p)
    }
}

// Ikon garis untuk menu bawah
private class Ikon(private val jenis: Int) : Drawable() {
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val skala = Resources.getSystem().displayMetrics.density

    override fun getIntrinsicWidth() = (24 * skala).toInt()
    override fun getIntrinsicHeight() = (24 * skala).toInt()

    override fun draw(c: Canvas) {
        c.save()
        c.translate(bounds.left.toFloat(), bounds.top.toFloat())
        c.scale(bounds.width() / 24f, bounds.height() / 24f)
        val p = Path()
        when (jenis) {
            0 -> { p.moveTo(3f, 11f); p.lineTo(12f, 3f); p.lineTo(21f, 11f)
                   p.moveTo(5f, 10f); p.lineTo(5f, 21f); p.lineTo(19f, 21f); p.lineTo(19f, 10f) }
            1 -> { p.addCircle(10.5f, 10.5f, 7f, Path.Direction.CW); p.moveTo(16f, 16f); p.lineTo(21f, 21f) }
            2 -> { p.addCircle(12f, 12f, 9f, Path.Direction.CW)
                   p.moveTo(12f, 7f); p.lineTo(12f, 12f); p.lineTo(16f, 14f) }
            3 -> { p.moveTo(12f, 20f); p.cubicTo(-3f, 11f, 6f, -1f, 12f, 8f)
                   p.cubicTo(18f, -1f, 27f, 11f, 12f, 20f) }
            else -> { p.moveTo(3f, 7f); p.lineTo(21f, 7f); p.moveTo(3f, 17f); p.lineTo(21f, 17f)
                      p.addCircle(9f, 7f, 2.5f, Path.Direction.CW); p.addCircle(15f, 17f, 2.5f, Path.Direction.CW) }
        }
        c.drawPath(p, cat)
        c.restore()
    }

    override fun setAlpha(alpha: Int) { cat.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { cat.colorFilter = filter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
        
