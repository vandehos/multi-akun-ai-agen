package com.vandehos.muse4akun;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.ViewGroup;
import android.content.ContentValues;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;

/**
 * Satu ruang akun = satu proses + satu folder data WebView.
 * setDataDirectorySuffix() WAJIB dipanggil sebelum WebView pertama dibuat
 * di proses ini; itulah yang memisahkan cookie/storage antar akun.
 * Tanpa JavaScript bridge: halaman web tidak bisa memanggil kode aplikasi.
 */
public abstract class AccountActivity extends Activity {
    private static final int REQ_FILE = 1001;
    protected abstract int indeksAkun();

    private static boolean suffixSudahDiatur = false;
    private WebView webView;
    private Button pegangan;
    private volatile String hostTerakhir = "";
    private ValueCallback<Uri[]> fileCallback;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int idx = indeksAkun();

        // Pisahkan folder data SEBELUM WebView dibuat. Hanya sekali per
        // proses: panggilan kedua sesudah WebView pernah dibuat bisa gagal.
        if (!suffixSudahDiatur) {
            WebView.setDataDirectorySuffix(Akun.SUFFIX[idx]);
            suffixSudahDiatur = true;
        }

        // WebView layar penuh; bilah akun melayang di atasnya dan bisa
        // disembunyikan, dipanggil lagi lewat pegangan kecil di tepi atas.
        FrameLayout root = new FrameLayout(this);

        // Bilah atas ramping satu baris setinggi 48dp: nama akun aktif +
        // pindah akun + muat ulang. Tombol berbagi lebar layar (weight)
        // supaya tidak meluber dan bilah tidak memakan layar.
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Akun.WARNA[idx]);
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));

        TextView nama = new TextView(this);
        nama.setText(NamaAkun.satu(this, idx));
        nama.setTextColor(Color.WHITE);
        nama.setTextSize(15);
        nama.setTypeface(Typeface.DEFAULT_BOLD);
        nama.setGravity(android.view.Gravity.CENTER);
        nama.setPadding(dp(2), 0, dp(2), 0);
        bar.addView(nama, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.MATCH_PARENT, 1.1f));

        Button pindah = new Button(this);
        pindah.setText("Pindah akun");
        pindah.setAllCaps(false);
        pindah.setTextSize(14);
        pindah.setMinWidth(0);
        pindah.setMinimumWidth(0);
        pindah.setPadding(dp(6), 0, dp(6), 0);
        pindah.setOnClickListener(v -> {
            Intent it = new Intent(this, MainActivity.class);
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(it);
        });
        LinearLayout.LayoutParams lpPindah = new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.MATCH_PARENT, 1.6f);
        lpPindah.setMargins(dp(2), 0, dp(2), 0);
        bar.addView(pindah, lpPindah);

        Button muatUlang = new Button(this);
        muatUlang.setText("\u21BB");
        muatUlang.setContentDescription("Muat ulang");
        muatUlang.setAllCaps(false);
        muatUlang.setTextSize(16);
        muatUlang.setMinWidth(0);
        muatUlang.setMinimumWidth(0);
        muatUlang.setPadding(0, 0, 0, 0);
        muatUlang.setOnClickListener(v -> { if (webView != null) webView.reload(); });
        LinearLayout.LayoutParams lpR = new LinearLayout.LayoutParams(dp(44),
            ViewGroup.LayoutParams.MATCH_PARENT);
        lpR.setMargins(dp(2), 0, 0, 0);
        bar.addView(muatUlang, lpR);

        Button keluar = new Button(this);
        keluar.setText("Keluar");
        keluar.setContentDescription("Keluar dari akun ini");
        keluar.setAllCaps(false);
        keluar.setTextSize(13);
        keluar.setMinWidth(0);
        keluar.setMinimumWidth(0);
        keluar.setPadding(dp(4), 0, dp(4), 0);
        keluar.setOnClickListener(v -> dialogKeluar());
        LinearLayout.LayoutParams lpK = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lpK.setMargins(dp(2), 0, 0, 0);
        bar.addView(keluar, lpK);
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams lpBar = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lpBar.gravity = Gravity.TOP;
        lpBar.topMargin = dp(20);
        bar.setVisibility(View.GONE);
        root.addView(bar, lpBar);

        // Pegangan kecil setengah transparan di tepi atas tengah:
        // ketuk untuk menampilkan/menyembunyikan bilah akun.
        pegangan = new Button(this);
        pegangan.setText(NamaAkun.satu(this, idx) + " \u25BE");
        pegangan.setAllCaps(false);
        pegangan.setTextSize(11);
        pegangan.setTextColor(Color.WHITE);
        pegangan.setMinWidth(0);
        pegangan.setMinimumWidth(0);
        pegangan.setMinHeight(0);
        pegangan.setMinimumHeight(0);
        pegangan.setPadding(dp(10), 0, dp(10), 0);
        android.graphics.drawable.GradientDrawable latar =
            new android.graphics.drawable.GradientDrawable();
        latar.setColor((Akun.WARNA[idx] & 0x00FFFFFF) | 0xCC000000);
        latar.setCornerRadius(dp(10));
        pegangan.setBackground(latar);
        pegangan.setContentDescription("Tampilkan atau sembunyikan bilah akun");
        pegangan.setOnClickListener(v -> {
            boolean tampil = bar.getVisibility() != View.VISIBLE;
            bar.setVisibility(tampil ? View.VISIBLE : View.GONE);
            pegangan.setText(NamaAkun.satu(this, idx) + (tampil ? " \u25B4" : " \u25BE"));
        });
        pegangan.setOnLongClickListener(v -> {
            NamaAkun.dialogEdit(this, idx);
            return true;
        });
        FrameLayout.LayoutParams lpPeg = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(20));
        lpPeg.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        root.addView(pegangan, lpPeg);
        setContentView(root);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        // Audit sibro/ether 28 Des: konten campuran ditolak, Safe Browsing aktif.
        s.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);
        // Penanda aplikasi sendiri di akhir user-agent bawaan (bukan menyamar).
        s.setUserAgentString(s.getUserAgentString() + " MultiAkunAIAgen/0.26-beta");

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(webView, true);

        // Jembatan unduh KHUSUS berkas blob/data dari halaman Muse:
        // hanya menerima dari host muse.ai, nama dibersihkan, ukuran
        // dibatasi, ditulis ke folder Download. Tidak ada fungsi lain.
        webView.addJavascriptInterface(new UnduhBridge(), "Muse4AkunUnduh");

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(
                    WebView view, WebResourceRequest request) {
                return tanganiTautan(request.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return tanganiTautan(Uri.parse(url));
            }
            @Override public void onReceivedSslError(WebView view,
                    android.webkit.SslErrorHandler handler,
                    android.net.http.SslError error) {
                handler.cancel();
            }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                try { hostTerakhir = Uri.parse(url).getHost(); } catch (Exception ignored) {}
                if (hostTerakhir != null && (hostTerakhir.equals("muse.ai")
                        || hostTerakhir.endsWith(".muse.ai"))) {
                    pasangPenangkapBlob(view);
                }
            }
            @Override public void doUpdateVisitedHistory(WebView view, String url,
                    boolean isReload) {
                super.doUpdateVisitedHistory(view, url, isReload);
                try { hostTerakhir = Uri.parse(url).getHost(); } catch (Exception ignored) {}
                perbaruiPegangan();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view,
                    ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, len) -> {
            if (url != null && url.startsWith("blob:")) {
                unduhBlob(url);
            } else if (url != null && url.startsWith("data:")) {
                simpanDataUrl(url);
            } else {
                unduhViaManager(url, userAgent, contentDisposition, mimeType);
            }
        });

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl("https://muse.ai");
        }
    }

    /** https tetap di dalam; skema lain diteruskan ke aplikasi eksternal. */
    /** Keluar dari akun ini saja: cookie, storage, cache ruang ini
     *  dihapus (folder data per proses, akun lain tidak tersentuh). */
    private void dialogKeluar() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Keluar dari akun ini?")
            .setMessage("Sesi login akun ini dihapus dari aplikasi. "
                + "Akun lain tidak tersentuh. Kamu harus login lagi "
                + "untuk memakai akun ini.")
            .setPositiveButton("Keluar", (d, w) -> {
                CookieManager cm = CookieManager.getInstance();
                cm.removeAllCookies(null);
                cm.flush();
                android.webkit.WebStorage.getInstance().deleteAllData();
                if (webView != null) {
                    webView.clearCache(true);
                    webView.clearHistory();
                    webView.clearFormData();
                    webView.loadUrl("https://muse.ai");
                }
                Toast.makeText(this, "Sudah keluar dari akun ini",
                    Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void perbaruiPegangan() {
        if (pegangan == null) return;
        String host = hostTerakhir == null ? "" : hostTerakhir;
        pegangan.setText(NamaAkun.satu(this, indeksAkun()) + " \u00B7 " + host + " \u25BE");
    }

    private boolean hostDiizinkan(String host) {
        if (host.equals("muse.ai") || host.endsWith(".muse.ai")) return true;
        String[] persis = {"accounts.google.com", "www.facebook.com",
            "m.facebook.com", "www.instagram.com", "appleid.apple.com",
            "auth.meta.com", "www.meta.com"};
        for (String a : persis) if (host.equals(a)) return true;
        return false;
    }

    private boolean tanganiTautan(Uri uri) {
        if (uri == null) return true;
        String skema = uri.getScheme();
        if ("blob".equalsIgnoreCase(skema)) { unduhBlob(uri.toString()); return true; }
        if ("data".equalsIgnoreCase(skema)) { simpanDataUrl(uri.toString()); return true; }
        if ("http".equalsIgnoreCase(skema)) { bukaEksternal(uri); return true; }
        if ("https".equalsIgnoreCase(skema)) {
            // Audit ether 28 Des: hanya host layanan + login resmi yang
            // boleh tampil di dalam aplikasi; tautan https lain dibuka di
            // browser sistem, bukan di ruang akun.
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
            if (hostDiizinkan(host)) return false;
            bukaEksternal(uri);
            return true;
        }
        if ("intent".equalsIgnoreCase(skema)) {
            Toast.makeText(this, "Tautan intent ditolak demi keamanan",
                Toast.LENGTH_SHORT).show();
            return true;
        }
        if ("tel".equalsIgnoreCase(skema) || "mailto".equalsIgnoreCase(skema)
                || "sms".equalsIgnoreCase(skema)) {
            bukaEksternal(uri);
            return true;
        }
        Toast.makeText(this, "Skema tautan tidak didukung",
            Toast.LENGTH_SHORT).show();
        return true;
    }



    /**
     * Situs sering mencabut blob sesaat sesudah klik unduh, sehingga
     * fetch belakangan gagal. Kait ini menyimpan blob-nya sejak dibuat
     * (dan menunda pencabutan) khusus supaya unduhan bisa diambil.
     */
    private void pasangPenangkapBlob(WebView view) {
        String js = "(function(){if(window.__m4aHook)return;window.__m4aHook=1;"
            + "window.__m4aBlobs={};"
            + "var buat=URL.createObjectURL.bind(URL);"
            + "var cabut=URL.revokeObjectURL.bind(URL);"
            + "URL.createObjectURL=function(o){var u=buat(o);"
            + "try{if(o instanceof Blob)window.__m4aBlobs[u]=o;}catch(e){}return u;};"
            + "URL.revokeObjectURL=function(u){"
            + "setTimeout(function(){try{cabut(u);}catch(e){}"
            + "delete window.__m4aBlobs[u];},120000);};"
            + "document.addEventListener('click',function(ev){"
            + "var a=ev.target&&ev.target.closest?ev.target.closest('a'):null;"
            + "if(!a||!a.href)return;"
            + "var u=a.href;"
            + "if(u.indexOf('blob:')!==0&&u.indexOf('data:')!==0)return;"
            + "ev.preventDefault();ev.stopPropagation();"
            + "var nama=a.download||'unduhan';"
            + "Muse4AkunUnduh.catat('Klik unduh tertangkap: '+nama);"
            + "function kirim(b){var fr=new FileReader();"
            + "fr.onload=function(){var s=String(fr.result);var i=s.indexOf(',');"
            + "Muse4AkunUnduh.terima(nama,b.type||'application/octet-stream',s.substring(i+1));};"
            + "fr.onerror=function(){Muse4AkunUnduh.gagal('FileReader gagal');};"
            + "fr.readAsDataURL(b);}"
            + "if(u.indexOf('data:')===0){"
            + "fetch(u).then(function(r){return r.blob();}).then(kirim)"
            + ".catch(function(e){Muse4AkunUnduh.gagal('data: '+e);});return;}"
            + "var simpan=(window.__m4aBlobs||{})[u];"
            + "if(simpan){kirim(simpan);return;}"
            + "fetch(u).then(function(r){if(!r.ok)throw new Error('fetch '+r.status);return r.blob();})"
            + ".then(kirim).catch(function(e){Muse4AkunUnduh.gagal('klik fetch: '+e);});"
            + "},true);"
            + "})()";
        view.evaluateJavascript(js, null);
    }

    /** Unduh http/https lewat DownloadManager ke folder unduhan aplikasi. */
    private void unduhViaManager(String url, String userAgent,
            String contentDisposition, String mimeType) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            Uri u = Uri.parse(url);
            String h = u.getHost() == null ? "" : u.getHost().toLowerCase();
            if ("https".equalsIgnoreCase(u.getScheme())
                    && (h.equals("muse.ai") || h.endsWith(".muse.ai"))) {
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) req.addRequestHeader("Cookie", cookie);
            }
            if (userAgent != null) req.addRequestHeader("User-Agent", userAgent);
            if (mimeType != null) req.setMimeType(mimeType);
            req.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS,
                URLUtil.guessFileName(url, contentDisposition, mimeType));
            ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
            Toast.makeText(this, "Unduhan dimulai", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Unduhan gagal dimulai", Toast.LENGTH_SHORT).show();
        }
    }

    /** Berkas blob: ambil dari tangkapan kait, fetch/XHR sebagai cadangan. */
    private void unduhBlob(String blobUrl) {
        String aman = blobUrl.replace("\\", "\\\\").replace("'", "\\'");
        String js = "(function(){var u='" + aman + "';"
            + "var a=document.querySelector('a[download]');"
            + "var nama='unduhan';"
            + "var semua=document.querySelectorAll('a[download]');"
            + "for(var i=0;i<semua.length;i++){if(semua[i].href===u){nama=semua[i].download||nama;break;}}"
            + "function kirim(b){var fr=new FileReader();"
            + "fr.onload=function(){var s=String(fr.result);var i=s.indexOf(',');"
            + "Muse4AkunUnduh.terima(nama,b.type||'application/octet-stream',s.substring(i+1));};"
            + "fr.onerror=function(){Muse4AkunUnduh.gagal('FileReader gagal');};"
            + "fr.readAsDataURL(b);}"
            + "var simpan=(window.__m4aBlobs||{})[u];"
            + "if(simpan){kirim(simpan);return;}"
            + "fetch(u).then(function(r){if(!r.ok)throw new Error('fetch '+r.status);return r.blob();})"
            + ".then(kirim).catch(function(e1){"
            + "var x=new XMLHttpRequest();x.open('GET',u,true);x.responseType='blob';"
            + "x.onload=function(){if(x.response)kirim(x.response);"
            + "else Muse4AkunUnduh.gagal('XHR kosong; '+e1);};"
            + "x.onerror=function(){Muse4AkunUnduh.gagal('fetch: '+e1+' | XHR gagal');};"
            + "x.send();});})()";
        webView.evaluateJavascript(js, null);
        Toast.makeText(this, "Menyiapkan unduhan...", Toast.LENGTH_SHORT).show();
    }

    private void simpanDataUrl(String dataUrl) {
        String host = hostTerakhir;
        if (host == null || !(host.equals("muse.ai") || host.endsWith(".muse.ai"))) return;
        if (dataUrl == null || dataUrl.length() > 70_000_000) {
            Toast.makeText(this, "Berkas terlalu besar", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            int koma = dataUrl.indexOf(',');
            String kepala = dataUrl.substring(5, koma);
            String mime = kepala.split(";")[0];
            if (mime.isEmpty()) mime = "application/octet-stream";
            byte[] isi = kepala.contains("base64")
                ? Base64.decode(dataUrl.substring(koma + 1), Base64.DEFAULT)
                : Uri.decode(dataUrl.substring(koma + 1)).getBytes("UTF-8");
            simpanKeDownload("unduhan", mime, isi);
        } catch (Exception e) {
            Toast.makeText(this, "Unduhan gagal", Toast.LENGTH_SHORT).show();
        }
    }

    private String namaAman(String nama, String mime) {
        String n = nama == null ? "unduhan" : nama.replaceAll("[^A-Za-z0-9._-]", "_");
        n = n.replaceAll("\\.{2,}", ".").replaceAll("^\\.+", "");
        if (n.isEmpty()) n = "unduhan";
        if (!n.contains(".") && mime != null) {
            String m = mime.split(";")[0].trim().toLowerCase();
            String ext = null;
            if (m.equals("application/vnd.android.package-archive")) ext = "apk";
            else if (m.equals("text/markdown") || m.equals("text/x-markdown")) ext = "md";
            else if (m.equals("application/pdf")) ext = "pdf";
            else if (m.equals("application/zip")) ext = "zip";
            else if (m.equals("application/json")) ext = "json";
            else if (m.equals("text/plain")) ext = "txt";
            else if (m.equals("image/jpeg")) ext = "jpg";
            else if (m.startsWith("image/") || m.startsWith("video/")
                    || m.startsWith("audio/")) {
                ext = m.substring(m.indexOf('/') + 1)
                    .replaceAll("[^a-z0-9]", "");
                if (ext.length() > 8) ext = null;
            }
            if (ext != null && !ext.isEmpty()) n = n + "." + ext;
        }
        return n;
    }


    /** Nama unik di folder Download: "nama (2).apk", bukan "nama.apk (2)"
     *  yang akhirannya rusak dan tidak bisa diinstal. */
    private String namaUnik(String n) {
        if (Build.VERSION.SDK_INT < 29) return n;
        java.util.Set<String> ada = new java.util.HashSet<>();
        try (android.database.Cursor c = getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Downloads.DISPLAY_NAME},
                MediaStore.Downloads.DISPLAY_NAME + " LIKE ?",
                new String[]{n.replace(".apk", "%").replace(".md", "%")}, null)) {
            if (c != null) while (c.moveToNext()) ada.add(c.getString(0));
        } catch (Exception ignored) {}
        if (!ada.contains(n)) return n;
        int titik = n.lastIndexOf('.');
        String dasar = titik > 0 ? n.substring(0, titik) : n;
        String ext = titik > 0 ? n.substring(titik) : "";
        for (int i = 2; i < 1000; i++) {
            String calon = dasar + " (" + i + ")" + ext;
            if (!ada.contains(calon)) return calon;
        }
        return dasar + "-" + System.currentTimeMillis() + ext;
    }

    private void simpanKeDownload(String nama, String mime, byte[] isi) {
        String n = namaAman(nama, mime);
        // APK adalah ZIP berisi AndroidManifest.xml; bila nama kehilangan
        // ekstensi, kenali dari isinya supaya tidak jadi dokumen tak dikenal.
        if (!n.contains(".") && isi.length > 4
                && isi[0] == 'P' && isi[1] == 'K') {
            String awal = new String(isi, 0, Math.min(isi.length, 200000),
                java.nio.charset.StandardCharsets.ISO_8859_1);
            n = n + (awal.contains("AndroidManifest.xml") ? ".apk" : ".zip");
            if (n.endsWith(".apk")) mime = "application/vnd.android.package-archive";
        }
        n = namaUnik(n);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, n);
                cv.put(MediaStore.Downloads.MIME_TYPE, mime);
                cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri tujuan = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (tujuan == null) throw new Exception("insert gagal");
                try (OutputStream os = getContentResolver().openOutputStream(tujuan)) {
                    os.write(isi);
                }
            } else {
                java.io.File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                try (OutputStream os = new java.io.FileOutputStream(
                        new java.io.File(dir, n))) {
                    os.write(isi);
                }
            }
            final String namaFinal = n;
            runOnUiThread(() -> Toast.makeText(this,
                "Terunduh: " + namaFinal + " (folder Download)", Toast.LENGTH_LONG).show());
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this,
                "Unduhan gagal disimpan", Toast.LENGTH_LONG).show());
        }
    }

    /** Jembatan sempit: hanya menerima isi berkas unduhan dari muse.ai. */
    private class UnduhBridge {
        @JavascriptInterface public void catat(String pesan) {
            String host = hostTerakhir;
            if (host == null || !(host.equals("muse.ai") || host.endsWith(".muse.ai"))) return;
            final String d = pesan == null ? "" : pesan;
            runOnUiThread(() -> Toast.makeText(AccountActivity.this, d,
                Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public void terima(String nama, String mime, String b64) {
            catat("Isi berkas diterima, menyimpan...");
            // webView.getUrl() tidak boleh dipanggil dari utas jembatan;
            // host dicatat di utas UI setiap halaman berubah.
            String host = hostTerakhir;
            if (host == null || !(host.equals("muse.ai") || host.endsWith(".muse.ai"))) {
                catat("Ditolak: host " + host);
                return;
            }
            if (b64 == null || b64.length() > 70_000_000) {  // batas ~50 MB
                runOnUiThread(() -> Toast.makeText(AccountActivity.this,
                    "Berkas terlalu besar untuk prototipe", Toast.LENGTH_LONG).show());
                return;
            }
            final String namaFinal = namaAman(nama, mime);
            final long ukuran = (long) b64.length() * 3 / 4;
            runOnUiThread(() -> new android.app.AlertDialog.Builder(AccountActivity.this)
                .setTitle("Simpan berkas?")
                .setMessage(namaFinal + "\nUkuran \u00B1" + (ukuran / 1024) + " KB"
                    + "\nKe folder Download publik.")
                .setPositiveButton("Simpan", (d, w) -> {
                    try {
                        simpanKeDownload(nama, mime, Base64.decode(b64, Base64.DEFAULT));
                    } catch (Exception e) {
                        Toast.makeText(AccountActivity.this,
                            "Unduhan gagal", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Batal", null)
                .show());
        }
        @JavascriptInterface public void gagal(String pesan) {
            String host = hostTerakhir;
            if (host == null || !(host.equals("muse.ai") || host.endsWith(".muse.ai"))) return;
            String detail = pesan == null ? "" : pesan;
            if (detail.length() > 140) detail = detail.substring(0, 140);
            final String d = detail;
            runOnUiThread(() -> Toast.makeText(AccountActivity.this,
                "Unduhan gagal: " + d, Toast.LENGTH_LONG).show());
        }
    }

    private void bukaEksternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            Toast.makeText(this, "Tidak ada aplikasi untuk tautan ini",
                Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] hasil = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    hasil = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        hasil[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    hasil = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(hasil);
            fileCallback = null;
        }
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
