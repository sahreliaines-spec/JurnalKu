package com.example.pustaka;

import android.text.Html;
import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class Referensi {

    // =========================
    // DATA REFERENSI
    // =========================

    public String judul = "";
    public String penulis = "";      // satu penulis per baris: Belakang, Depan
    public String tahun = "";
    public String jenis = "Jurnal";  // "Jurnal" atau "Buku"
    public String sumber = "";       // nama jurnal atau penerbit
    public String volume = "";
    public String nomor = "";
    public String halaman = "";
    public String doi = "";          // DOI atau link
    public String projek = "";
    public String catatan = "";
    public boolean dibaca = false;


    // =========================
    // JSON (untuk penyimpanan)
    // =========================

    public JSONObject keJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("judul", judul);
        o.put("penulis", penulis);
        o.put("tahun", tahun);
        o.put("jenis", jenis);
        o.put("sumber", sumber);
        o.put("volume", volume);
        o.put("nomor", nomor);
        o.put("halaman", halaman);
        o.put("doi", doi);
        o.put("projek", projek);
        o.put("catatan", catatan);
        o.put("dibaca", dibaca);
        return o;
    }

    public static Referensi dariJson(JSONObject o) {
        Referensi r = new Referensi();
        r.judul = o.optString("judul");
        r.penulis = o.optString("penulis");
        r.tahun = o.optString("tahun");
        r.jenis = o.optString("jenis", "Jurnal");
        r.sumber = o.optString("sumber");
        r.volume = o.optString("volume");
        r.nomor = o.optString("nomor");
        r.halaman = o.optString("halaman");
        r.doi = o.optString("doi");
        r.projek = o.optString("projek");
        r.catatan = o.optString("catatan");
        r.dibaca = o.optBoolean("dibaca");
        return r;
    }


    // =========================
    // PENULIS: "Pratama, Budi" -> "Pratama, B."
    // =========================

    public ArrayList<String> daftarPenulis() {
        ArrayList<String> hasil = new ArrayList<>();

        for (String baris : penulis.split("\n")) {
            baris = baris.trim();
            if (baris.isEmpty()) continue;

            String belakang;
            String depan = "";

            if (baris.contains(",")) {
                int koma = baris.indexOf(',');
                belakang = baris.substring(0, koma).trim();
                depan = baris.substring(koma + 1).trim();
            } else {
                // "Budi Pratama" -> belakang = kata terakhir
                String[] kata = baris.split("\\s+");
                belakang = kata[kata.length - 1];
                for (int i = 0; i < kata.length - 1; i++) {
                    depan += kata[i] + " ";
                }
            }

            StringBuilder inisial = new StringBuilder();
            for (String nama : depan.trim().split("[\\s.]+")) {
                if (!nama.isEmpty()) {
                    inisial.append(nama.substring(0, 1).toUpperCase()).append(". ");
                }
            }

            if (inisial.length() == 0) {
                hasil.add(belakang);
            } else {
                hasil.add(belakang + ", " + inisial.toString().trim());
            }
        }
        return hasil;
    }

    public String penulisRingkas() {
        ArrayList<String> p = daftarPenulis();
        if (p.isEmpty()) return "Tanpa penulis";
        if (p.size() == 1) return p.get(0);
        return p.get(0) + " dkk.";
    }

    private String penulisApa() {
        ArrayList<String> p = daftarPenulis();
        if (p.isEmpty()) return "";
        if (p.size() == 1) return p.get(0);
        if (p.size() == 2) return p.get(0) + ", & " + p.get(1);

        StringBuilder s = new StringBuilder();
        for (int i = 0; i < p.size() - 1; i++) {
            s.append(p.get(i)).append(", ");
        }
        return s.append("& ").append(p.get(p.size() - 1)).toString();
    }


    // =========================
    // SITASI APA 7
    // =========================

    public String linkDoi() {
        String d = doi.trim();
        if (d.isEmpty()) return "";
        if (d.startsWith("http")) return d;
        return "https://doi.org/" + d;
    }

    private String titik(String teks) {
        teks = teks.trim();
        if (teks.isEmpty() || teks.matches(".*[.?!]$")) return teks;
        return teks + ".";
    }

    private String e(String teks) {
        return TextUtils.htmlEncode(teks);
    }

    // Versi HTML supaya miring (italic) ikut tersalin ke Word
    public String sitasiHtml() {
        StringBuilder s = new StringBuilder();

        String p = penulisApa();
        if (!p.isEmpty()) {
            s.append(e(titik(p))).append(" ");
        }

        s.append("(").append(tahun.isEmpty() ? "t.t." : e(tahun)).append("). ");

        if (jenis.equals("Buku")) {
            s.append("<i>").append(e(titik(judul))).append("</i>");
            if (!sumber.isEmpty()) {
                s.append(" ").append(e(titik(sumber)));
            }
        } else {
            s.append(e(titik(judul)));
            if (!sumber.isEmpty()) {
                s.append(" <i>").append(e(sumber)).append("</i>");
                if (!volume.isEmpty()) {
                    s.append(", <i>").append(e(volume)).append("</i>");
                }
                if (!nomor.isEmpty()) {
                    s.append("(").append(e(nomor)).append(")");
                }
                if (!halaman.isEmpty()) {
                    s.append(", ").append(e(halaman.replace("-", "–")));
                }
                s.append(".");
            }
        }

        String link = linkDoi();
        if (!link.isEmpty()) {
            s.append(" ").append(e(link));
        }
        return s.toString().trim();
    }

    public String sitasiTeks() {
        return Html.fromHtml(sitasiHtml(), Html.FROM_HTML_MODE_LEGACY).toString();
    }


    // =========================
    // KUNCI URUT (nama belakang penulis pertama)
    // =========================

    public String kunciUrut() {
        String pertama = penulis.trim().split("\n")[0].trim();
        if (pertama.isEmpty()) return judul.toLowerCase();

        int koma = pertama.indexOf(',');
        if (koma > 0) return pertama.substring(0, koma).trim().toLowerCase();

        String[] kata = pertama.split("\\s+");
        return kata[kata.length - 1].toLowerCase();
    }
}
