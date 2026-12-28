package com.vandehos.muse4akun;

/** Daftar 20 ruang akun. Suffix = nama folder data WebView yang terpisah.
 *  Empat suffix pertama dipertahankan dari versi awal supaya login lama
 *  tidak hilang saat naik versi. */
public final class Akun {
    public static final int JUMLAH = 20;
    /** Beta: ruang yang dibuka pengguna dibatasi 5 dulu (keputusan Bro
     *  28 Des 2026) biar ringan di HP kentang; kapasitas penuh 20 menyusul. */
    public static final int MAKS_BETA = 5;
    public static final String[] SUFFIX = {"greed", "sibro", "ether", "akun4", "akun5", "akun6", "akun7", "akun8", "akun9", "akun10", "akun11", "akun12", "akun13", "akun14", "akun15", "akun16", "akun17", "akun18", "akun19", "akun20"};
    public static final Class<?>[] ACTIVITY = {
        GreedActivity.class, SibroActivity.class, EtherActivity.class, Akun4Activity.class, Akun5Activity.class, Akun6Activity.class, Akun7Activity.class, Akun8Activity.class, Akun9Activity.class, Akun10Activity.class, Akun11Activity.class, Akun12Activity.class, Akun13Activity.class, Akun14Activity.class, Akun15Activity.class, Akun16Activity.class, Akun17Activity.class, Akun18Activity.class, Akun19Activity.class, Akun20Activity.class
    };
    public static final int[] WARNA = {0xFF2563EB, 0xFF16A34A, 0xFF9333EA, 0xFFEA580C, 0xFF0891B2, 0xFFDB2777, 0xFF65A30D, 0xFF7C3AED, 0xFF0F766E, 0xFFB45309, 0xFF2563EB, 0xFF16A34A, 0xFF9333EA, 0xFFEA580C, 0xFF0891B2, 0xFFDB2777, 0xFF65A30D, 0xFF7C3AED, 0xFF0F766E, 0xFFB45309};
    private Akun() {}
}
