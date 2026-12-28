package com.vandehos.muse4akun;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView judul = new TextView(this);
        judul.setText("Multi Akun AI Agen");
        judul.setTextSize(28);
        judul.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(judul);

        TextView sub = new TextView(this);
        sub.setText("Pilih akun. Setiap akun punya ruang login sendiri, "
            + "jadi berpindah akun tidak perlu keluar-masuk. "
            + "Ketuk pensil untuk mengganti nama akun. Versi Beta: 5 akun.");
        sub.setTextSize(16);
        sub.setPadding(0, dp(8), 0, dp(14));
        root.addView(sub);

        String[] nama = NamaAkun.semua(this);
        int tampil = jumlahTampil();
        for (int i = 0; i < tampil; i++) {
            final int idx = i;
            LinearLayout baris = new LinearLayout(this);
            baris.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lpBaris = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
            lpBaris.bottomMargin = dp(10);
            baris.setLayoutParams(lpBaris);

            Button b = new Button(this);
            b.setText(nama[i]);
            b.setTextSize(19);
            b.setTextColor(Color.WHITE);
            b.setBackgroundColor(Akun.WARNA[i]);
            b.setAllCaps(false);
            b.setOnClickListener(v -> bukaAkun(idx));
            baris.addView(b, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

            Button edit = new Button(this);
            edit.setText("\u270E");
            edit.setContentDescription("Ganti nama " + nama[i]);
            edit.setTextSize(20);
            edit.setAllCaps(false);
            edit.setOnClickListener(v -> NamaAkun.dialogEdit(this, idx));
            LinearLayout.LayoutParams lpEdit = new LinearLayout.LayoutParams(
                dp(64), LinearLayout.LayoutParams.MATCH_PARENT);
            lpEdit.leftMargin = dp(8);
            baris.addView(edit, lpEdit);
            root.addView(baris);
        }

        if (tampil < Akun.MAKS_BETA) {
            Button tambah = new Button(this);
            tambah.setText("\uFF0B Tambahkan akun lagi (" + tampil + "/" + Akun.MAKS_BETA + ")");
            tambah.setTextSize(17);
            tambah.setAllCaps(false);
            LinearLayout.LayoutParams lpTambah = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
            lpTambah.bottomMargin = dp(6);
            tambah.setLayoutParams(lpTambah);
            tambah.setOnClickListener(v -> {
                simpanJumlahTampil(Math.min(Akun.MAKS_BETA, jumlahTampil() + 1));
                recreate();
            });
            root.addView(tambah);
        }

        Button donasi = new Button(this);
        donasi.setText("\u2615 Traktir kopi untuk pengembang");
        donasi.setTextSize(16);
        donasi.setSingleLine(true);
        donasi.setAllCaps(false);
        LinearLayout.LayoutParams lpDonasi = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lpDonasi.topMargin = dp(6);
        lpDonasi.bottomMargin = dp(16);
        donasi.setLayoutParams(lpDonasi);
        donasi.setOnClickListener(v -> bukaDonasi());
        donasi.setOnLongClickListener(v -> {
            if (!DonasiConfig.PUBLIK) editTautanDonasi();
            return true;
        });
        root.addView(donasi);

        TextView subDonasi = new TextView(this);
        subDonasi.setText("Aplikasi ini gratis. Dukunganmu membantu "
            + "perbaikan dan fitur berikutnya.");
        subDonasi.setTextSize(13);
        subDonasi.setGravity(Gravity.CENTER);
        subDonasi.setPadding(0, 0, 0, dp(16));
        root.addView(subDonasi);

        TextView catatan = new TextView(this);
        catatan.setText("Aplikasi tidak resmi, bukan dari Meta. "
            + "Masukkan kata sandi hanya bila halaman login berasal dari "
            + "domain resmi layanan AI yang kamu pakai.");
        catatan.setTextSize(14);
        catatan.setGravity(Gravity.CENTER);
        root.addView(catatan);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    private java.io.File berkasJumlah() {
        return new java.io.File(getFilesDir(), "jumlah-tampil.txt");
    }

    private int jumlahTampil() {
        try {
            byte[] isi = new byte[(int) berkasJumlah().length()];
            try (java.io.FileInputStream in =
                    new java.io.FileInputStream(berkasJumlah())) {
                int n = in.read(isi);
                if (n > 0) {
                    int v = Integer.parseInt(new String(isi, 0, n, "UTF-8").trim());
                    return Math.max(1, Math.min(Akun.MAKS_BETA, v));
                }
            }
        } catch (Exception ignored) {}
        return 4;
    }

    private void simpanJumlahTampil(int v) {
        try (java.io.FileOutputStream out =
                new java.io.FileOutputStream(berkasJumlah())) {
            out.write(String.valueOf(v).getBytes("UTF-8"));
        } catch (Exception ignored) {}
    }

    private java.io.File berkasDonasi() {
        return new java.io.File(getFilesDir(), "tautan-donasi.txt");
    }

    private String tautanDonasi() {
        try {
            byte[] isi = new byte[(int) berkasDonasi().length()];
            try (java.io.FileInputStream in =
                    new java.io.FileInputStream(berkasDonasi())) {
                int n = in.read(isi);
                if (n > 0) return new String(isi, 0, n, "UTF-8").trim();
            }
        } catch (Exception ignored) {}
        return "";
    }

    private static final String ALAMAT_ETH_DONASI =
        "0xd085032b8AD86cA8C87881F0c237B568Bd1df8E3";

    private void bukaDonasi() {
        String[] pilihan = {"Saweria", "QRIS (semua e-wallet & bank)", "Alamat ETH (salin)"};
        new android.app.AlertDialog.Builder(this)
            .setTitle("Traktir kopi untuk pengembang")
            .setItems(pilihan, (d, i) -> {
                if (i == 0) bukaSaweria();
                else if (i == 1) tampilQrDana();
                else salinEth();
            })
            .show();
    }

    private static final String TAUTAN_SAWERIA_BAWAAN =
        "https://saweria.co/Vandehos";

    private void bukaSaweria() {
        String tautan = DonasiConfig.PUBLIK ? TAUTAN_SAWERIA_BAWAAN
            : tautanDonasi();
        if (tautan.isEmpty()) tautan = TAUTAN_SAWERIA_BAWAAN;
        if (tautan.isEmpty()) {
            android.widget.Toast.makeText(this,
                "Tautan Saweria belum diatur. Tekan lama tombol kopi untuk mengaturnya.",
                android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse(tautan)));
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Tautan Saweria tidak bisa dibuka",
                android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void tampilQrDana() {
        android.widget.ImageView qr = new android.widget.ImageView(this);
        qr.setImageResource(R.drawable.qr_dana);
        qr.setAdjustViewBounds(true);
        qr.setPadding(dp(16), dp(16), dp(16), dp(16));
        new android.app.AlertDialog.Builder(this)
            .setTitle("QRIS (semua e-wallet & bank)")
            .setMessage("Pindai dengan e-wallet atau m-banking apa pun.\nAgen digital berkah")
            .setView(qr)
            .setPositiveButton("Tutup", null)
            .show();
    }

    private void salinEth() {
        android.content.ClipboardManager papan =
            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        papan.setPrimaryClip(android.content.ClipData.newPlainText(
            "Alamat ETH donasi", ALAMAT_ETH_DONASI));
        android.widget.Toast.makeText(this,
            "Alamat ETH donasi tersalin: " + ALAMAT_ETH_DONASI,
            android.widget.Toast.LENGTH_LONG).show();
    }

    private void editTautanDonasi() {
        android.widget.EditText masukan = new android.widget.EditText(this);
        masukan.setText(tautanDonasi());
        masukan.setHint("https://saweria.co/namakamu");
        masukan.setSingleLine(true);
        new android.app.AlertDialog.Builder(this)
            .setTitle("Tautan donasi")
            .setMessage("Tempel tautan Saweria atau donasi milikmu. "
                + "Tombol donasi di layar awal akan membuka tautan ini.")
            .setView(masukan)
            .setPositiveButton("Simpan", (d, w) -> {
                String tautan = masukan.getText().toString().trim();
                try (java.io.FileOutputStream out =
                        new java.io.FileOutputStream(berkasDonasi())) {
                    out.write(tautan.getBytes("UTF-8"));
                } catch (Exception ignored) {}
                android.widget.Toast.makeText(this, "Tautan donasi disimpan",
                    android.widget.Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void bukaAkun(int idx) {
        Intent it = new Intent(this, Akun.ACTIVITY[idx]);
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(it);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
