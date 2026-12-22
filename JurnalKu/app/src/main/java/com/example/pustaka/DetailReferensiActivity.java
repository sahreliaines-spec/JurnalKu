package com.example.pustaka;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class DetailReferensiActivity extends AppCompatActivity {

    private TextView txtJudul, txtJenis, txtProjek, txtPenulis, txtSitasi, txtStatus, btnKembali;
    private Button btnSalin, btnBuka, btnDibaca, btnHapus;
    private int posisi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_referensi);

        txtJudul = findViewById(R.id.txtJudul);
        txtJenis = findViewById(R.id.txtJenis);
        txtProjek = findViewById(R.id.txtProjek);
        txtPenulis = findViewById(R.id.txtPenulis);
        txtSitasi = findViewById(R.id.txtSitasi);
        txtStatus = findViewById(R.id.txtStatus);
        btnSalin = findViewById(R.id.btnSalin);
        btnBuka = findViewById(R.id.btnBuka);
        btnDibaca = findViewById(R.id.btnDibaca);
        btnHapus = findViewById(R.id.btnHapus);
        btnKembali = findViewById(R.id.btnKembali);

        posisi = getIntent().getIntExtra("posisi", -1);

        if (posisi < 0 || posisi >= DataReferensi.getDaftar().size()) {
            finish();
            return;
        }

        tampilkanDetail();

        btnKembali.setOnClickListener(v -> finish());
        btnSalin.setOnClickListener(v -> salinSitasi());
        btnBuka.setOnClickListener(v -> bukaLink());
        btnDibaca.setOnClickListener(v -> ubahStatusBaca());
        btnHapus.setOnClickListener(v -> konfirmasiHapus());
    }

    private Referensi referensi() {
        return DataReferensi.getDaftar().get(posisi);
    }

    private void tampilkanDetail() {
        Referensi r = referensi();

        txtJudul.setText(r.judul);
        txtJenis.setText(r.jenis);
        txtProjek.setText(r.projek);

        String penulis = TextUtils.join("; ", r.daftarPenulis());
        txtPenulis.setText(penulis + " (" + (r.tahun.isEmpty() ? "t.t." : r.tahun) + ")");

        String html = r.sitasiHtml();
        if (!r.catatan.isEmpty()) {
            html += "<br><br><b>Catatan:</b> "
                    + TextUtils.htmlEncode(r.catatan).replace("\n", "<br>");
        }
        txtSitasi.setText(Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY));

        // Tombol buka hanya muncul kalau ada DOI / link
        btnBuka.setVisibility(r.linkDoi().isEmpty() ? View.GONE : View.VISIBLE);

        if (r.dibaca) {
            txtStatus.setText("SUDAH DIBACA");
            txtStatus.setTextColor(Color.rgb(62, 133, 102));
            btnDibaca.setText("✓   TANDAI BELUM DIBACA");
        } else {
            txtStatus.setText("BELUM DIBACA");
            txtStatus.setTextColor(Color.rgb(192, 121, 79));
            btnDibaca.setText("✓   TANDAI SUDAH DIBACA");
        }
    }

    private void salinSitasi() {
        Referensi r = referensi();

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);

        // HTML ikut disalin agar miring (italic) terbawa saat ditempel ke Word
        clipboard.setPrimaryClip(
                ClipData.newHtmlText("Sitasi APA", r.sitasiTeks(), r.sitasiHtml())
        );

        Toast.makeText(this, "Sitasi disalin", Toast.LENGTH_SHORT).show();
    }

    private void bukaLink() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(referensi().linkDoi())));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka link", Toast.LENGTH_SHORT).show();
        }
    }

    private void ubahStatusBaca() {
        Referensi r = referensi();
        r.dibaca = !r.dibaca;
        DataReferensi.simpanData(this);
        tampilkanDetail();
    }

    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus referensi?")
                .setMessage(referensi().judul)
                .setPositiveButton("Hapus", (dialog, which) -> {
                    DataReferensi.hapus(posisi);
                    DataReferensi.simpanData(this);
                    Toast.makeText(this, "Referensi dihapus", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}
