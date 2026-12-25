package com.example.dikadownloader

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.FrameLayout

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Jembatan(), "Android")
        web.loadDataWithBaseURL("https://dika.local/", HALAMAN, "text/html", "UTF-8", null)
        val wadah = FrameLayout(this)
        wadah.fitsSystemWindows = true
        wadah.addView(web)
        setContentView(wadah)
    }

    inner class Jembatan {
        @JavascriptInterface
        fun tempel(): String {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            return cm.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)?.toString() ?: ""
        }

        @JavascriptInterface
        fun unduh(link: String, hanyaWifi: Boolean, folder: String): String = runCatching {
            val uri = Uri.parse(link.trim())
            require(uri.scheme == "http" || uri.scheme == "https") { "Link harus diawali http" }
            val nama = URLUtil.guessFileName(link, null, null)
            val req = DownloadManager.Request(uri)
                .setTitle(nama)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            if (hanyaWifi) req.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI)
            val dir = if (folder == "Movies") Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_DOWNLOADS
            if (Build.VERSION.SDK_INT >= 29) req.setDestinationInExternalPublicDir(dir, nama)
            else req.setDestinationInExternalFilesDir(this@MainActivity, dir, nama)
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            "Mulai mengunduh $nama"
        }.getOrElse { "Gagal: ${it.message}" }
    }
}

private val HALAMAN = """
<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>DikaDownloader v3</title>
<style>
:root{--bg:#f6f5f2;--card:#fff;--fg:#22201c;--dim:#6d685f;--acc:#7d5f2a;--pil:#ebdcbc}
body.gelap{--bg:#17171a;--card:#242428;--fg:#f2efe9;--dim:#a7a299;--acc:#d6b98c;--pil:#4a3f2b}
*{box-sizing:border-box;font-family:sans-serif}
body{margin:0;background:var(--bg);color:var(--fg);padding:18px 14px 100px}
h1{margin:0 0 16px;font-size:24px}
button,input{font-size:15px;border:0;border-radius:14px;padding:13px;color:var(--fg);background:var(--card)}
input{width:100%;margin-bottom:8px}
.g{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:8px}
.on{background:var(--pil)}
.utama{background:var(--acc);color:var(--bg)}
.baris{display:flex;justify-content:space-between;width:100%;margin-bottom:6px;text-align:left;gap:10px;word-break:break-all}
#s{min-height:20px;font-size:14px;color:var(--dim);margin:10px 0}
#wm{text-align:center;font-weight:300;letter-spacing:5px;font-size:12px;color:var(--dim);margin-top:30px}
#bar{position:fixed;left:12px;right:12px;bottom:14px;display:flex;background:var(--card);border-radius:99px;padding:5px;touch-action:none;user-select:none}
#pil{position:absolute;top:5px;bottom:5px;left:5px;width:calc((100% - 10px)/5);background:var(--pil);border-radius:99px;transition:transform .2s}
#bar button{position:relative;flex:1;background:none;padding:12px 0;display:flex;justify-content:center}
svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}
</style>
</head>
<body>
<h1>DikaDownloader</h1>
<div id="v"></div>
<div id="s" aria-live="polite"></div>
<div id="wm">GERISDEV</div>
<div id="bar"><div id="pil"></div></div>
<script>
const ${'$'}=i=>document.getElementById(i);
const N=[['Rumah','M3 11l9-8 9 8M5 10v10h14V10'],['Cari','M11 4a7 7 0 100 14 7 7 0 000-14M16 16l5 5'],['Riwayat','M12 3a9 9 0 100 18 9 9 0 000-18M12 7v5l4 2'],['Favorit','M12 20L4 12a5 5 0 018-6 5 5 0 018 6z'],['Setting','M4 7h10M18 7h2M4 17h4M12 17h8M16 5v4M10 15v4']];
const K=['Lucu','Anime','Musik','Olahraga','Masak','Game','Wisata','Belajar'];
let D={hist:[],fav:[],wifi:false,gelap:false,folder:'Download'};
try{Object.assign(D,JSON.parse(localStorage.getItem('dika'))||{})}catch(e){}
let tab=0,fmt='Video',link='',cari='';
const simpan=()=>{try{localStorage.setItem('dika',JSON.stringify(D))}catch(e){}};
const aman=t=>String(t).replace(/[&<>"]/g,c=>'&#'+c.charCodeAt(0)+';');
const pesan=t=>${'$'}('s').textContent=t;
const tombol=(attr,isi,cls='')=>`<button ${'$'}{attr} class="${'$'}{cls}">${'$'}{isi}</button>`;
const kategori=a=>`<div class="g">${'$'}{a.map(k=>tombol(`data-k="${'$'}{k}"`,(D.fav.includes(k)?'♥ ':'♡ ')+k,D.fav.includes(k)?'on':'')).join('')}</div>`;
const hasil=()=>kategori(K.filter(k=>k.toLowerCase().includes(cari.toLowerCase())));
function draw(){
 document.body.classList.toggle('gelap',D.gelap);
 ${'$'}('v').innerHTML=[
  `<input id="u" placeholder="Tempel link file video, MP3, atau foto" value="${'$'}{aman(link)}"><div class="g">${'$'}{tombol('id="t"','Tempel')}${'$'}{tombol('id="d"','Unduh','utama')}</div><div class="g">${'$'}{['Video','MP3','Foto','Profil'].map(f=>tombol(`data-f="${'$'}{f}"`,f,f===fmt?'on':'')).join('')}</div>`,
  `<input id="c" placeholder="Cari kategori" value="${'$'}{aman(cari)}"><div id="h">${'$'}{hasil()}</div>`,
  D.hist.map(x=>`<div class="baris">${'$'}{aman(x)}</div>`).join('')||'Belum ada unduhan. Tempel link di Rumah.',
  D.fav.length?kategori(D.fav):'Belum ada favorit. Ketuk kategori di Cari.',
  tombol('data-a="wifi"',`Hanya Wi-Fi<span>${'$'}{D.wifi?'Aktif':'Mati'}</span>`,'baris')+tombol('data-a="folder"',`Folder simpan<span>${'$'}{D.folder}</span>`,'baris')+tombol('data-a="gelap"',`Tema<span>${'$'}{D.gelap?'Gelap':'Terang'}</span>`,'baris')+tombol('data-a="hapus"','Hapus riwayat','baris')+tombol('data-a="info"','Tentang<span>v3</span>','baris')
 ][tab];
 ${'$'}('pil').style.transform=`translateX(${'$'}{tab*100}%)`;
}
const bar=${'$'}('bar');
N.forEach((n,i)=>bar.insertAdjacentHTML('beforeend',`<button data-n="${'$'}{i}" aria-label="${'$'}{n[0]}"><svg viewBox="0 0 24 24"><path d="${'$'}{n[1]}"/></svg></button>`));
function pergi(i){i=Math.max(0,Math.min(4,i));if(i!==tab){tab=i;draw()}pesan(N[i][0])}
let tekan=false;
const geser=e=>{const r=bar.getBoundingClientRect();pergi(Math.floor((e.clientX-r.left-5)/((r.width-10)/5)))};
bar.onpointerdown=e=>{tekan=true;bar.setPointerCapture(e.pointerId);geser(e)};
bar.onpointermove=e=>{if(tekan)geser(e)};
bar.onpointerup=bar.onpointercancel=()=>tekan=false;
document.addEventListener('input',e=>{if(e.target.id==='u')link=e.target.value;if(e.target.id==='c'){cari=e.target.value;${'$'}('h').innerHTML=hasil()}});
${'$'}('v').onclick=e=>{
 const b=e.target.closest('button');if(!b)return;const d=b.dataset;
 if(b.id==='t'){link=window.Android?Android.tempel():'';pesan(link?'Link ditempel':'Belum ada link yang disalin')}
 if(b.id==='d'){
  if(!link.trim())return pesan('Tempel link dulu');
  const r=window.Android?Android.unduh(link,D.wifi,D.folder):'Unduhan hanya jalan di aplikasi';
  pesan(r);if(r.startsWith('Mulai'))D.hist.unshift(fmt+': '+link)}
 if(d.f)fmt=d.f;
 if(d.k)D.fav=D.fav.includes(d.k)?D.fav.filter(x=>x!==d.k):[...D.fav,d.k];
 if(d.a==='wifi')D.wifi=!D.wifi;
 if(d.a==='gelap')D.gelap=!D.gelap;
 if(d.a==='folder')D.folder=D.folder==='Download'?'Movies':'Download';
 if(d.a==='hapus'){D.hist=[];pesan('Riwayat dihapus')}
 if(d.a==='info')pesan('DikaDownloader v3 oleh GERISDEV');
 simpan();draw()};
draw();
</script>
</body>
</html>
"""
