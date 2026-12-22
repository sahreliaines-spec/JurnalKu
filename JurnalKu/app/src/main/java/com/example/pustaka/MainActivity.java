package com.example.pustaka;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;

public class MainActivity extends AppCompatActivity {

    private TextView txtTotal, txtJurnal, txtBuku, txtJumlah, btnSalin;
    private EditText edtCari;
    private LinearLayout containerReferensi, chipProjek;
    private Button btnTambah;

    // Projek yang sedang dipilih ("" = semua projek)
    private String projekAktif = "";

    private static final int HIJAU = Color.rgb(47, 107, 94);
    private static final int HIJAU_MUDA = Color.rgb(227, 238, 233);
    private static final int GELAP = Color.rgb(37, 51, 46);
    private static final int ABU = Color.rgb(122, 133, 127);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Belum login: kembali ke layar login
        if (Akun.aktif(this).isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        txtTotal = findViewById(R.id.txtTotal);
        txtJurnal = findViewById(R.id.txtJurnal);
        txtBuku = findViewById(R.id.txtBuku);
        txtJumlah = findViewById(R.id.txtJumlah);
        edtCari = findViewById(R.id.edtCari);
        containerReferensi = findViewById(R.id.containerReferensi);
        chipProjek = findViewById(R.id.chipProjek);
        btnSalin = findViewById(R.id.btnSalin);
        btnTambah = findViewById(R.id.btnTambah);

        btnTambah.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, TambahReferensiActivity.class)));

        findViewById(R.id.btnCariOnline).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, CariOnlineActivity.class)));

        btnSalin.setOnClickListener(v -> salinDaftarPustaka());

        TextView btnKeluar = findViewById(R.id.btnKeluar);
        btnKeluar.setText(Akun.aktif(this) + "  ·  Keluar");
        btnKeluar.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Keluar dari akun?")
                .setMessage("Data referensimu tetap tersimpan dan muncul lagi saat kamu masuk.")
                .setPositiveButton("Keluar", (dialog, which) -> {
                    Akun.keluar(this);
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show());

        DataReferensi.muatData(this);
        tampilkan();

        edtCari.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tampilkan();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (edtCari != null) {
            tampilkan();
        }
    }


    // ==========================================
    // FILTER: projek aktif + kata pencarian
    // ==========================================

    private ArrayList<Referensi> hasilFilter() {
        ArrayList<Referensi> hasil = new ArrayList<>();
        String kata = edtCari.getText().toString().toLowerCase().trim();

        for (Referensi r : DataReferensi.getDaftar()) {

            if (!projekAktif.isEmpty() && !r.projek.equals(projekAktif)) {
                continue;
            }

            String gabungan = (r.judul + " " + r.penulis + " " + r.projek
                    + " " + r.sumber + " " + r.tahun).toLowerCase();

            if (gabungan.contains(kata)) {
                hasil.add(r);
            }
        }
        return hasil;
    }


    // ==========================================
    // MENAMPILKAN DAFTAR
    // ==========================================

    private void tampilkan() {
        containerReferensi.removeAllViews();

        ArrayList<Referensi> semua = DataReferensi.getDaftar();
        int jurnal = 0;
        int buku = 0;

        for (Referensi r : semua) {
            if (r.jenis.equals("Buku")) {
                buku++;
            } else {
                jurnal++;
            }
        }

        txtTotal.setText(String.valueOf(semua.size()));
        txtJurnal.setText(String.valueOf(jurnal));
        txtBuku.setText(String.valueOf(buku));

        buatChipProjek();

        ArrayList<Referensi> tampil = hasilFilter();
        txtJumlah.setText(tampil.size() + " referensi");

        for (Referensi r : tampil) {
            buatKartu(r, semua.indexOf(r));
        }

        if (tampil.isEmpty()) {
            TextView kosong = teks("Belum ada referensi. Tekan tombol Tambah Referensi.", 14, ABU, false);
            kosong.setGravity(Gravity.CENTER);
            kosong.setPadding(0, dp(30), 0, dp(30));
            containerReferensi.addView(kosong);
        }
    }

    private void buatChipProjek() {
        chipProjek.removeAllViews();

        ArrayList<String> nama = new ArrayList<>();
        nama.add("");
        nama.addAll(DataReferensi.daftarProjek());

        // Kalau projek yang dipilih sudah tidak ada, kembali ke semua
        if (!nama.contains(projekAktif)) {
            projekAktif = "";
        }

        for (String p : nama) {
            boolean aktif = p.equals(projekAktif);

            TextView chip = teks(p.isEmpty() ? "Semua" : p, 13,
                    aktif ? Color.WHITE : HIJAU, true);
            chip.setBackground(bentuk(aktif ? HIJAU : HIJAU_MUDA, 20, 0));
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));

            chip.setOnClickListener(v -> {
                projekAktif = p;
                tampilkan();
            });

            chipProjek.addView(chip, parameter(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        }
    }

    private void buatKartu(Referensi r, int posisi) {

        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);
        kartu.setPadding(dp(18), dp(17), dp(18), dp(17));
        kartu.setBackground(bentuk(Color.WHITE, 20, Color.rgb(230, 226, 216)));
        kartu.setLayoutParams(parameter(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        // ----- baris atas: ikon + judul + penulis -----
        LinearLayout barisAtas = new LinearLayout(this);
        barisAtas.setGravity(Gravity.CENTER_VERTICAL);
        kartu.addView(barisAtas);

        TextView ikon = teks(r.jenis.equals("Buku") ? "▣" : "▤", 18, HIJAU, true);
        ikon.setGravity(Gravity.CENTER);
        GradientDrawable bgIkon = bentuk(HIJAU_MUDA, 0, 0);
        bgIkon.setShape(GradientDrawable.OVAL);
        ikon.setBackground(bgIkon);
        barisAtas.addView(ikon, new LinearLayout.LayoutParams(dp(45), dp(45)));

        LinearLayout bagianJudul = new LinearLayout(this);
        bagianJudul.setOrientation(LinearLayout.VERTICAL);
        barisAtas.addView(bagianJudul, parameter(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 13, 0, 0, 0, 1));

        TextView txtJudul = teks(r.judul, 17, GELAP, true);
        txtJudul.setMaxLines(3);
        txtJudul.setEllipsize(TextUtils.TruncateAt.END);
        bagianJudul.addView(txtJudul);

        String tahun = r.tahun.isEmpty() ? "t.t." : r.tahun;
        bagianJudul.addView(teks(r.penulisRingkas() + " · " + tahun, 14, ABU, false),
                parameter(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));

        // ----- garis -----
        View garis = new View(this);
        garis.setBackgroundColor(Color.rgb(236, 233, 224));
        kartu.addView(garis, parameter(LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1), 0, 15, 0, 13));

        // ----- baris bawah: jenis, projek, status -----
        LinearLayout barisBawah = new LinearLayout(this);
        barisBawah.setGravity(Gravity.CENTER_VERTICAL);
        kartu.addView(barisBawah);

        barisBawah.addView(lencana(r.jenis));

        TextView lencanaProjek = lencana(r.projek);
        lencanaProjek.setMaxWidth(dp(150));
        lencanaProjek.setMaxLines(1);
        lencanaProjek.setEllipsize(TextUtils.TruncateAt.END);
        barisBawah.addView(lencanaProjek, parameter(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));

        TextView txtStatus = teks(r.dibaca ? "✓ Dibaca" : "Belum dibaca", 12,
                r.dibaca ? Color.rgb(62, 133, 102) : Color.rgb(192, 121, 79), true);
        barisBawah.addView(txtStatus, parameter(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 10, 0, 0, 0));

        kartu.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, DetailReferensiActivity.class);
            intent.putExtra("posisi", posisi);
            startActivity(intent);
        });

        containerReferensi.addView(kartu);
    }


    // ==========================================
    // SALIN DAFTAR PUSTAKA (APA 7, urut abjad)
    // ==========================================

    private void salinDaftarPustaka() {
        ArrayList<Referensi> daftar = hasilFilter();

        if (daftar.isEmpty()) {
            Toast.makeText(this, "Belum ada referensi untuk disalin", Toast.LENGTH_SHORT).show();
            return;
        }

        Collections.sort(daftar, (a, b) -> a.kunciUrut().compareTo(b.kunciUrut()));

        StringBuilder html = new StringBuilder();
        StringBuilder teks = new StringBuilder();

        for (Referensi r : daftar) {
            html.append("<p>").append(r.sitasiHtml()).append("</p>");
            teks.append(r.sitasiTeks()).append("\n\n");
        }

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(
                ClipData.newHtmlText("Daftar pustaka", teks.toString().trim(), html.toString()));

        Toast.makeText(this, daftar.size() + " referensi disalin", Toast.LENGTH_SHORT).show();
    }


    // ==========================================
    // BANTUAN TAMPILAN
    // ==========================================

    private TextView teks(String isi, int ukuran, int warna, boolean tebal) {
        TextView t = new TextView(this);
        t.setText(isi);
        t.setTextSize(ukuran);
        t.setTextColor(warna);
        if (tebal) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private TextView lencana(String isi) {
        TextView t = teks(isi, 12, HIJAU, true);
        t.setBackground(bentuk(HIJAU_MUDA, 20, 0));
        t.setPadding(dp(12), dp(7), dp(12), dp(7));
        return t;
    }

    private GradientDrawable bentuk(int warna, int radius, int garis) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(warna);
        g.setCornerRadius(dp(radius));
        if (garis != 0) {
            g.setStroke(dp(1), garis);
        }
        return g;
    }

    private LinearLayout.LayoutParams parameter(int lebar, int tinggi,
                                                int kiri, int atas, int kanan, int bawah) {
        return parameter(lebar, tinggi, kiri, atas, kanan, bawah, 0);
    }

    private LinearLayout.LayoutParams parameter(int lebar, int tinggi,
                                                int kiri, int atas, int kanan, int bawah,
                                                float bobot) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(lebar, tinggi, bobot);
        p.setMargins(dp(kiri), dp(atas), dp(kanan), dp(bawah));
        return p;
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (value * density + 0.5f);
    }
}
