package com.example.pustaka;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TambahReferensiActivity extends AppCompatActivity {

    private EditText edtJudul, edtPenulis, edtTahun, edtSumber;
    private EditText edtVolume, edtNomor, edtHalaman, edtDoi, edtCatatan;
    private AutoCompleteTextView edtProjek;
    private RadioGroup radioJenis;
    private RadioButton radioJurnal, radioBuku;
    private TextView labelSumber, btnKembali;
    private LinearLayout rowJurnal;
    private Button btnSimpan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tambah_referensi);

        edtJudul = findViewById(R.id.edtJudul);
        edtPenulis = findViewById(R.id.edtPenulis);
        edtTahun = findViewById(R.id.edtTahun);
        edtSumber = findViewById(R.id.edtSumber);
        edtVolume = findViewById(R.id.edtVolume);
        edtNomor = findViewById(R.id.edtNomor);
        edtHalaman = findViewById(R.id.edtHalaman);
        edtDoi = findViewById(R.id.edtDoi);
        edtProjek = findViewById(R.id.edtProjek);
        edtCatatan = findViewById(R.id.edtCatatan);
        radioJenis = findViewById(R.id.radioJenis);
        radioJurnal = findViewById(R.id.radioJurnal);
        radioBuku = findViewById(R.id.radioBuku);
        labelSumber = findViewById(R.id.labelSumber);
        rowJurnal = findViewById(R.id.rowJurnal);
        btnSimpan = findViewById(R.id.btnSimpan);
        btnKembali = findViewById(R.id.btnKembali);

        radioJurnal.setChecked(true);

        // Saran nama kategori dari referensi yang sudah ada
        edtProjek.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                DataReferensi.daftarProjek()
        ));

        // Buku tidak punya volume / nomor / halaman
        radioJenis.setOnCheckedChangeListener((group, id) -> {
            boolean buku = (id == R.id.radioBuku);
            labelSumber.setText(buku ? "Penerbit" : "Nama Jurnal");
            edtSumber.setHint(buku ? "Contoh: Andi Offset" : "Nama jurnal");
            rowJurnal.setVisibility(buku ? View.GONE : View.VISIBLE);
        });

        btnSimpan.setOnClickListener(v -> simpanReferensi());
        btnKembali.setOnClickListener(v -> finish());
    }

    private String isi(EditText edt) {
        return edt.getText().toString().trim();
    }

    private void simpanReferensi() {

        if (isi(edtJudul).isEmpty()) {
            edtJudul.setError("Judul harus diisi");
            edtJudul.requestFocus();
            return;
        }

        if (isi(edtPenulis).isEmpty()) {
            edtPenulis.setError("Penulis harus diisi");
            edtPenulis.requestFocus();
            return;
        }

        if (isi(edtProjek).isEmpty()) {
            edtProjek.setError("Kategori harus diisi");
            edtProjek.requestFocus();
            return;
        }

        Referensi r = new Referensi();
        r.judul = isi(edtJudul);
        r.penulis = isi(edtPenulis);
        r.tahun = isi(edtTahun);
        r.jenis = radioBuku.isChecked() ? "Buku" : "Jurnal";
        r.sumber = isi(edtSumber);
        r.projek = isi(edtProjek);
        r.doi = isi(edtDoi);
        r.catatan = isi(edtCatatan);

        if (!radioBuku.isChecked()) {
            r.volume = isi(edtVolume);
            r.nomor = isi(edtNomor);
            r.halaman = isi(edtHalaman);
        }

        DataReferensi.tambah(r);
        DataReferensi.simpanData(this);

        Toast.makeText(this, "Referensi berhasil disimpan", Toast.LENGTH_SHORT).show();
        finish();
    }
}
