package com.example.pustaka;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText edtUsername, edtPassword, edtUlangi;
    private TextView txtJudulForm, txtGanti;
    private Button btnMasuk;

    // false = form Masuk, true = form Daftar
    private boolean modeDaftar = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sudah login sebelumnya: langsung ke halaman utama
        if (!Akun.aktif(this).isEmpty()) {
            bukaUtama();
            return;
        }

        setContentView(R.layout.activity_login);

        edtUsername = findViewById(R.id.edtUsername);
        edtPassword = findViewById(R.id.edtPassword);
        edtUlangi = findViewById(R.id.edtUlangi);
        txtJudulForm = findViewById(R.id.txtJudulForm);
        txtGanti = findViewById(R.id.txtGanti);
        btnMasuk = findViewById(R.id.btnMasuk);

        btnMasuk.setOnClickListener(v -> proses());
        txtGanti.setOnClickListener(v -> {
            modeDaftar = !modeDaftar;
            tampilkanMode();
        });
    }

    private void tampilkanMode() {
        txtJudulForm.setText(modeDaftar ? "Buat akun baru" : "Masuk ke akunmu");
        btnMasuk.setText(modeDaftar ? "Daftar" : "Masuk");
        txtGanti.setText(modeDaftar ? "Sudah punya akun? Masuk" : "Belum punya akun? Daftar");
        edtUlangi.setVisibility(modeDaftar ? View.VISIBLE : View.GONE);
        edtPassword.setError(null);
        edtUsername.setError(null);
    }

    private void proses() {
        String username = edtUsername.getText().toString().trim();
        String password = edtPassword.getText().toString();

        if (modeDaftar) {
            if (username.length() < 3 || username.contains(" ")) {
                edtUsername.setError("Minimal 3 karakter, tanpa spasi");
                return;
            }
            if (password.length() < 6) {
                edtPassword.setError("Password minimal 6 karakter");
                return;
            }
            if (!password.equals(edtUlangi.getText().toString())) {
                edtUlangi.setError("Password tidak sama");
                return;
            }

            String kesalahan = Akun.daftar(this, username, password);
            if (kesalahan != null) {
                edtUsername.setError(kesalahan);
                return;
            }

            Toast.makeText(this, "Akun berhasil dibuat", Toast.LENGTH_SHORT).show();

        } else {
            if (!Akun.cocok(this, username, password)) {
                edtPassword.setError("Username atau password salah");
                return;
            }
        }

        Akun.masuk(this, username);
        bukaUtama();
    }

    private void bukaUtama() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
