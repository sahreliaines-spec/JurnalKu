package com.example.pustaka;

import android.Manifest;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Html;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;

public class CariOnlineActivity extends AppCompatActivity {

    // GANTI dengan emailmu sendiri. Dipakai Crossref dan Unpaywall untuk
    // mengenali pemakai (bukan untuk mengirim email). Unpaywall menolak email palsu.
    private static final String EMAIL = "isi-emailmu@gmail.com";

    private static final int HIJAU = Color.rgb(47, 107, 94);
    private static final int HIJAU_MUDA = Color.rgb(227, 238, 233);
    private static final int GELAP = Color.rgb(37, 51, 46);
    private static final int ABU = Color.rgb(122, 133, 127);

    // Kategori yang terakhir dipakai, jadi tidak perlu mengetik ulang
    private static String kategoriTerakhir = "";

    private EditText edtKataKunci;
    private Button btnCari;
    private RadioButton radioJurnalOnline, radioBukuOnline;
    private TextView txtStatus, btnKembali;
    private LinearLayout containerHasil;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cari_online);

        edtKataKunci = findViewById(R.id.edtKataKunci);
        btnCari = findViewById(R.id.btnCari);
        radioJurnalOnline = findViewById(R.id.radioJurnalOnline);
        radioBukuOnline = findViewById(R.id.radioBukuOnline);
        txtStatus = findViewById(R.id.txtStatus);
        containerHasil = findViewById(R.id.containerHasil);
        btnKembali = findViewById(R.id.btnKembali);

        radioJurnalOnline.setChecked(true);

        btnCari.setOnClickListener(v -> cari());
        btnKembali.setOnClickListener(v -> finish());
        edtKataKunci.setOnEditorActionListener((v, actionId, event) -> {
            cari();
            return true;
        });
    }


    // ==========================================
    // PENCARIAN (jalan di thread terpisah)
    // ==========================================

    private void cari() {
        String kata = edtKataKunci.getText().toString().trim();

        if (kata.isEmpty()) {
            edtKataKunci.setError("Isi kata kunci dulu");
            return;
        }

        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(edtKataKunci.getWindowToken(), 0);

        boolean buku = radioBukuOnline.isChecked();

        containerHasil.removeAllViews();
        txtStatus.setText("Mencari...");
        btnCari.setEnabled(false);

        new Thread(() -> {
            try {
                ArrayList<Referensi> hasil = buku ? cariBuku(kata) : cariJurnal(kata);

                runOnUiThread(() -> {
                    btnCari.setEnabled(true);
                    txtStatus.setText(hasil.isEmpty()
                            ? "Tidak ada hasil. Coba kata kunci lain."
                            : hasil.size() + " hasil. Tekan Simpan untuk memasukkan ke kategori.");
                    for (Referensi r : hasil) {
                        buatKartu(r);
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnCari.setEnabled(true);
                    txtStatus.setText("Gagal mencari. Periksa koneksi internet. (" + e.getMessage() + ")");
                });
            }
        }).start();
    }

    // Jurnal (dan sebagian buku) dari Crossref
    private ArrayList<Referensi> cariJurnal(String kata) throws Exception {
        String alamat = "https://api.crossref.org/works?rows=20"
                + "&select=DOI,title,author,issued,container-title,volume,issue,page,type,publisher"
                + "&mailto=" + URLEncoder.encode(EMAIL, "UTF-8")
                + "&query=" + URLEncoder.encode(kata, "UTF-8");

        JSONArray items = new JSONObject(ambil(alamat))
                .getJSONObject("message").getJSONArray("items");

        ArrayList<Referensi> hasil = new ArrayList<>();

        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.getJSONObject(i);

            JSONArray judul = o.optJSONArray("title");
            if (judul == null || judul.length() == 0) continue;

            Referensi r = new Referensi();
            r.judul = bersih(judul.getString(0));
            r.doi = o.optString("DOI");
            r.volume = o.optString("volume");
            r.nomor = o.optString("issue");
            r.halaman = o.optString("page");

            // Penulis: "Belakang, Depan" (maksimal 20, sesuai APA 7)
            JSONArray penulis = o.optJSONArray("author");
            if (penulis != null) {
                for (int j = 0; j < penulis.length() && j < 20; j++) {
                    JSONObject p = penulis.getJSONObject(j);
                    String belakang = p.optString("family");
                    String depan = p.optString("given");
                    if (belakang.isEmpty()) belakang = p.optString("name");
                    if (!r.penulis.isEmpty()) r.penulis += "\n";
                    r.penulis += depan.isEmpty() ? belakang : belakang + ", " + depan;
                }
            }

            // Tahun terbit
            JSONObject terbit = o.optJSONObject("issued");
            if (terbit != null) {
                JSONArray bagian = terbit.optJSONArray("date-parts");
                if (bagian != null && bagian.length() > 0) {
                    JSONArray tanggal = bagian.optJSONArray(0);
                    if (tanggal != null && tanggal.length() > 0 && !tanggal.isNull(0)) {
                        r.tahun = String.valueOf(tanggal.getInt(0));
                    }
                }
            }

            // Nama jurnal (atau penerbit kalau tidak ada)
            JSONArray wadah = o.optJSONArray("container-title");
            if (wadah != null && wadah.length() > 0) {
                r.sumber = bersih(wadah.getString(0));
            } else {
                r.sumber = o.optString("publisher");
            }

            r.jenis = o.optString("type").startsWith("book") ? "Buku" : "Jurnal";
            hasil.add(r);
        }
        return hasil;
    }

    // Buku dari Open Library
    private ArrayList<Referensi> cariBuku(String kata) throws Exception {
        String alamat = "https://openlibrary.org/search.json?limit=20"
                + "&fields=key,title,author_name,first_publish_year,publisher"
                + "&q=" + URLEncoder.encode(kata, "UTF-8");

        JSONArray docs = new JSONObject(ambil(alamat)).getJSONArray("docs");
        ArrayList<Referensi> hasil = new ArrayList<>();

        for (int i = 0; i < docs.length(); i++) {
            JSONObject d = docs.getJSONObject(i);

            Referensi r = new Referensi();
            r.jenis = "Buku";
            r.judul = d.optString("title");
            if (r.judul.isEmpty()) continue;

            JSONArray penulis = d.optJSONArray("author_name");
            if (penulis != null) {
                for (int j = 0; j < penulis.length() && j < 20; j++) {
                    if (!r.penulis.isEmpty()) r.penulis += "\n";
                    r.penulis += penulis.getString(j);
                }
            }

            int tahun = d.optInt("first_publish_year", 0);
            if (tahun > 0) r.tahun = String.valueOf(tahun);

            JSONArray penerbit = d.optJSONArray("publisher");
            if (penerbit != null && penerbit.length() > 0) {
                r.sumber = penerbit.getString(0);
            }

            r.doi = "https://openlibrary.org" + d.optString("key");
            hasil.add(r);
        }
        return hasil;
    }

    private String ambil(String alamat) throws Exception {
        HttpURLConnection koneksi = (HttpURLConnection) new URL(alamat).openConnection();
        koneksi.setRequestProperty("User-Agent", "PustakaJurnal/1.0 (mailto:" + EMAIL + ")");
        koneksi.setConnectTimeout(15000);
        koneksi.setReadTimeout(20000);

        if (koneksi.getResponseCode() != 200) {
            throw new Exception("kode " + koneksi.getResponseCode());
        }

        BufferedReader baca = new BufferedReader(
                new InputStreamReader(koneksi.getInputStream(), "UTF-8"));
        StringBuilder isi = new StringBuilder();
        String baris;
        while ((baris = baca.readLine()) != null) {
            isi.append(baris);
        }
        baca.close();
        return isi.toString();
    }

    // Judul dari Crossref kadang berisi tag HTML seperti <i>
    private String bersih(String teks) {
        return Html.fromHtml(teks, Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }


    // ==========================================
    // KARTU HASIL
    // ==========================================

    private void buatKartu(Referensi r) {
        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);
        kartu.setPadding(dp(18), dp(16), dp(18), dp(16));
        kartu.setBackground(bentuk(Color.WHITE, 20, Color.rgb(230, 226, 216)));
        kartu.setLayoutParams(parameter(0, 0, 0, 14));

        TextView judul = teks(r.judul, 16, GELAP, true);
        judul.setMaxLines(4);
        judul.setEllipsize(TextUtils.TruncateAt.END);
        kartu.addView(judul);

        String tahun = r.tahun.isEmpty() ? "t.t." : r.tahun;
        kartu.addView(teks(r.penulisRingkas() + " · " + tahun, 14, ABU, false), parameter(0, 4, 0, 0));

        if (!r.sumber.isEmpty()) {
            TextView sumber = teks(r.sumber, 13, ABU, false);
            sumber.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
            sumber.setMaxLines(2);
            sumber.setEllipsize(TextUtils.TruncateAt.END);
            kartu.addView(sumber, parameter(0, 2, 0, 0));
        }

        LinearLayout baris = new LinearLayout(this);
        baris.setGravity(Gravity.CENTER_VERTICAL);
        kartu.addView(baris, parameter(0, 14, 0, 0));

        TextView simpan = tombol("Simpan", true);
        simpan.setOnClickListener(v -> dialogSimpan(r));
        baris.addView(simpan);

        // Unduh PDF hanya untuk jurnal yang punya DOI
        if (r.jenis.equals("Jurnal") && !r.doi.isEmpty()) {
            TextView unduh = tombol("Unduh PDF", false);
            unduh.setOnClickListener(v -> unduhPdf(r));
            baris.addView(unduh, kiriWrap(8));
        }

        if (!r.linkDoi().isEmpty()) {
            TextView buka = tombol("Buka", false);
            buka.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.linkDoi())));
                } catch (Exception e) {
                    Toast.makeText(this, "Tidak bisa membuka link", Toast.LENGTH_SHORT).show();
                }
            });
            baris.addView(buka, kiriWrap(8));
        }

        containerHasil.addView(kartu);
    }


    // ==========================================
    // SIMPAN KE KATEGORI
    // ==========================================

    private void dialogSimpan(Referensi r) {
        AutoCompleteTextView edtKategori = new AutoCompleteTextView(this);
        edtKategori.setHint("Contoh: Implementasi Sistem Pakar");
        edtKategori.setSingleLine(true);
        edtKategori.setThreshold(0);
        edtKategori.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, DataReferensi.daftarProjek()));
        edtKategori.setText(kategoriTerakhir);
        edtKategori.setOnFocusChangeListener((v, fokus) -> {
            if (fokus) edtKategori.showDropDown();
        });

        FrameLayout pembungkus = new FrameLayout(this);
        pembungkus.setPadding(dp(24), dp(8), dp(24), 0);
        pembungkus.addView(edtKategori);

        new AlertDialog.Builder(this)
                .setTitle("Simpan ke kategori")
                .setMessage("Pilih kategori yang sudah ada atau ketik yang baru.")
                .setView(pembungkus)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String kategori = edtKategori.getText().toString().trim();

                    if (kategori.isEmpty()) {
                        Toast.makeText(this, "Kategori harus diisi", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    for (Referensi ada : DataReferensi.getDaftar()) {
                        if (ada.judul.equalsIgnoreCase(r.judul)) {
                            Toast.makeText(this, "Referensi ini sudah ada di daftar", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }

                    r.projek = kategori;
                    kategoriTerakhir = kategori;
                    DataReferensi.tambah(r);
                    DataReferensi.simpanData(this);

                    Toast.makeText(this, "Tersimpan di kategori " + kategori, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Batal", null)
                .show();
    }


    // ==========================================
    // UNDUH PDF GRATIS (lewat Unpaywall)
    // ==========================================

    private void unduhPdf(Referensi r) {
        Toast.makeText(this, "Mencari PDF gratis...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                String alamat = "https://api.unpaywall.org/v2/"
                        + URLEncoder.encode(r.doi, "UTF-8").replace("%2F", "/")
                        + "?email=" + URLEncoder.encode(EMAIL, "UTF-8");

                JSONObject data = new JSONObject(ambil(alamat));
                String pdf = "";

                JSONObject terbaik = data.optJSONObject("best_oa_location");
                if (terbaik != null && !terbaik.isNull("url_for_pdf")) {
                    pdf = terbaik.optString("url_for_pdf");
                }

                if (pdf.isEmpty()) {
                    JSONArray lokasi = data.optJSONArray("oa_locations");
                    for (int i = 0; lokasi != null && i < lokasi.length(); i++) {
                        JSONObject l = lokasi.getJSONObject(i);
                        if (!l.isNull("url_for_pdf")) {
                            pdf = l.optString("url_for_pdf");
                            break;
                        }
                    }
                }

                String alamatPdf = pdf;
                runOnUiThread(() -> {
                    if (alamatPdf.isEmpty()) {
                        Toast.makeText(this,
                                "PDF gratis tidak tersedia. Tekan Buka untuk melihat di situs penerbit.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        mulaiUnduh(alamatPdf, r);
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "PDF gratis tidak ditemukan (" + e.getMessage() + ")",
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void mulaiUnduh(String alamatPdf, Referensi r) {
        String nama = r.judul.replaceAll("[^A-Za-z0-9]+", "_");
        if (nama.length() > 60) nama = nama.substring(0, 60);
        nama += ".pdf";

        DownloadManager.Request permintaan = new DownloadManager.Request(Uri.parse(alamatPdf));
        permintaan.setTitle(r.judul);
        permintaan.setMimeType("application/pdf");
        permintaan.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

        // Android 10 ke atas tidak butuh izin; di bawahnya simpan ke folder aplikasi
        boolean boleh = Build.VERSION.SDK_INT >= 29
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        if (boleh) {
            permintaan.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, "Pustaka/" + nama);
        } else {
            permintaan.setDestinationInExternalFilesDir(
                    this, Environment.DIRECTORY_DOWNLOADS, nama);
        }

        DownloadManager manajer = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        manajer.enqueue(permintaan);

        Toast.makeText(this, "Mengunduh ke folder Download/Pustaka", Toast.LENGTH_LONG).show();
    }


    // ==========================================
    // BANTUAN TAMPILAN
    // ==========================================

    private TextView teks(String isi, int ukuran, int warna, boolean tebal) {
        TextView t = new TextView(this);
        t.setText(isi);
        t.setTextSize(ukuran);
        t.setTextColor(warna);
        if (tebal) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private TextView tombol(String isi, boolean utama) {
        TextView t = teks(isi, 13, utama ? Color.WHITE : HIJAU, true);
        t.setBackground(bentuk(utama ? HIJAU : HIJAU_MUDA, 20, 0));
        t.setPadding(dp(16), dp(9), dp(16), dp(9));
        return t;
    }

    private GradientDrawable bentuk(int warna, int radius, int garis) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(warna);
        g.setCornerRadius(dp(radius));
        if (garis != 0) g.setStroke(dp(1), garis);
        return g;
    }

    private LinearLayout.LayoutParams parameter(int kiri, int atas, int kanan, int bawah) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(kiri), dp(atas), dp(kanan), dp(bawah));
        return p;
    }

    private LinearLayout.LayoutParams kiriWrap(int kiri) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(kiri), 0, 0, 0);
        return p;
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (value * density + 0.5f);
    }
}
