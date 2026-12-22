package com.example.pustaka;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;

public class DataReferensi {

    private static ArrayList<Referensi> daftar = new ArrayList<>();

    private static final String NAMA_FILE = "data_referensi";
    private static final String KEY_DAFTAR = "daftar_referensi";

    // Data disimpan per akun: daftar_referensi_<username>
    private static String kunci(Context context) {
        return KEY_DAFTAR + "_" + Akun.aktif(context);
    }


    public static ArrayList<Referensi> getDaftar() {
        return daftar;
    }

    public static void tambah(Referensi referensi) {
        daftar.add(referensi);
    }

    public static void hapus(int posisi) {
        if (posisi >= 0 && posisi < daftar.size()) {
            daftar.remove(posisi);
        }
    }

    // Nama projek yang sudah dipakai (tanpa duplikat, urut abjad)
    public static ArrayList<String> daftarProjek() {
        ArrayList<String> hasil = new ArrayList<>();
        for (Referensi r : daftar) {
            if (!r.projek.isEmpty() && !hasil.contains(r.projek)) {
                hasil.add(r.projek);
            }
        }
        java.util.Collections.sort(hasil, String.CASE_INSENSITIVE_ORDER);
        return hasil;
    }


    // ==========================================
    // MENYIMPAN DATA KE HP
    // ==========================================

    public static void simpanData(Context context) {
        try {
            JSONArray jsonArray = new JSONArray();

            for (Referensi r : daftar) {
                jsonArray.put(r.keJson());
            }

            SharedPreferences preferences =
                    context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE);

            preferences.edit()
                    .putString(kunci(context), jsonArray.toString())
                    .apply();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    // ==========================================
    // MEMUAT DATA DARI HP
    // ==========================================

    public static void muatData(Context context) {
        try {
            SharedPreferences preferences =
                    context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE);

            daftar.clear();

            String data = preferences.getString(kunci(context), "");

            // Data lama (sebelum ada akun) dipindahkan ke akun yang pertama masuk
            if (data.isEmpty()) {
                data = preferences.getString(KEY_DAFTAR, "");
                if (!data.isEmpty()) {
                    preferences.edit()
                            .putString(kunci(context), data)
                            .remove(KEY_DAFTAR)
                            .apply();
                }
            }

            if (data.isEmpty()) {
                return;
            }

            JSONArray jsonArray = new JSONArray(data);

            for (int i = 0; i < jsonArray.length(); i++) {
                daftar.add(Referensi.dariJson(jsonArray.getJSONObject(i)));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
