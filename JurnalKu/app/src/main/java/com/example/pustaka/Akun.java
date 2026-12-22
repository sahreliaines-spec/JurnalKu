package com.example.pustaka;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.SecureRandom;

public class Akun {

    private static final String NAMA_FILE = "data_akun";
    private static final String KEY_AKUN = "daftar_akun";      // {username: "garam:hash"}
    private static final String KEY_AKTIF = "pengguna_aktif";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE);
    }

    private static JSONObject muatAkun(Context context) throws Exception {
        String data = prefs(context).getString(KEY_AKUN, "");
        return data.isEmpty() ? new JSONObject() : new JSONObject(data);
    }

    // Password tidak disimpan apa adanya, hanya hash SHA-256 + garam acak
    private static String hash(String garam, String password) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hasil = md.digest((garam + password).getBytes("UTF-8"));
        return Base64.encodeToString(hasil, Base64.NO_WRAP);
    }

    // Mengembalikan null kalau berhasil, atau pesan kesalahan
    public static String daftar(Context context, String username, String password) {
        try {
            String id = username.toLowerCase();
            JSONObject akun = muatAkun(context);

            if (akun.has(id)) {
                return "Username sudah dipakai";
            }

            byte[] acak = new byte[16];
            new SecureRandom().nextBytes(acak);
            String garam = Base64.encodeToString(acak, Base64.NO_WRAP);

            akun.put(id, garam + ":" + hash(garam, password));
            prefs(context).edit().putString(KEY_AKUN, akun.toString()).apply();
            return null;

        } catch (Exception e) {
            return "Gagal membuat akun";
        }
    }

    public static boolean cocok(Context context, String username, String password) {
        try {
            JSONObject akun = muatAkun(context);
            String id = username.toLowerCase();

            if (!akun.has(id)) return false;

            String[] bagian = akun.getString(id).split(":");
            return bagian[1].equals(hash(bagian[0], password));

        } catch (Exception e) {
            return false;
        }
    }

    // ---- sesi: akun yang sedang masuk ----

    public static void masuk(Context context, String username) {
        prefs(context).edit().putString(KEY_AKTIF, username.toLowerCase()).apply();
    }

    public static String aktif(Context context) {
        return prefs(context).getString(KEY_AKTIF, "");
    }

    public static void keluar(Context context) {
        prefs(context).edit().remove(KEY_AKTIF).apply();
    }
}
