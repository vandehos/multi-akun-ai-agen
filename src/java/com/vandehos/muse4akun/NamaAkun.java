package com.vandehos.muse4akun;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Nama akun bisa diedit pengguna, bawaan "Akun 1" sampai "Akun 20".
 * Disimpan di berkas bersama supaya terbaca semua proses akun.
 * Mengganti nama TIDAK mengubah ruang loginnya.
 */
public final class NamaAkun {
    public static final String[] BAWAAN = buatBawaan();

    private static String[] buatBawaan() {
        String[] b = new String[Akun.JUMLAH];
        for (int i = 0; i < b.length; i++) b[i] = "Akun " + (i + 1);
        return b;
    }

    private NamaAkun() {}

    private static File berkas(Context c) {
        return new File(c.getFilesDir(), "nama-akun.txt");
    }

    public static String[] semua(Context c) {
        String[] nama = BAWAAN.clone();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new FileInputStream(berkas(c)), StandardCharsets.UTF_8))) {
            String baris;
            int i = 0;
            while ((baris = r.readLine()) != null && i < nama.length) {
                baris = baris.trim();
                if (!baris.isEmpty()) nama[i] = baris;
                i++;
            }
        } catch (Exception ignored) {}
        return nama;
    }

    public static String satu(Context c, int idx) {
        return semua(c)[idx];
    }

    public static void simpan(Context c, int idx, String namaBaru) {
        String[] nama = semua(c);
        String bersih = namaBaru == null ? "" : namaBaru.trim()
            .replaceAll("[\\r\\n]+", " ");
        if (bersih.length() > 24) bersih = bersih.substring(0, 24).trim();
        nama[idx] = bersih.isEmpty() ? BAWAAN[idx] : bersih;
        try (FileOutputStream out = new FileOutputStream(berkas(c))) {
            for (String n : nama) {
                out.write(n.getBytes(StandardCharsets.UTF_8));
                out.write('\n');
            }
        } catch (Exception ignored) {}
    }

    /** Dialog ganti nama; sesudah simpan, layar dimuat ulang. */
    public static void dialogEdit(Activity a, int idx) {
        EditText masukan = new EditText(a);
        masukan.setText(satu(a, idx));
        masukan.setSelection(masukan.getText().length());
        masukan.setHint(BAWAAN[idx]);
        masukan.setSingleLine(true);
        new AlertDialog.Builder(a)
            .setTitle("Nama " + BAWAAN[idx])
            .setMessage("Beri nama sesukamu, misalnya nama Muse di akun ini. "
                + "Login akunnya tidak berubah.")
            .setView(masukan)
            .setPositiveButton("Simpan", (d, w) -> {
                simpan(a, idx, masukan.getText().toString());
                Toast.makeText(a, "Nama disimpan: " + satu(a, idx),
                    Toast.LENGTH_SHORT).show();
                a.recreate();
            })
            .setNegativeButton("Batal", null)
            .show();
    }
}
