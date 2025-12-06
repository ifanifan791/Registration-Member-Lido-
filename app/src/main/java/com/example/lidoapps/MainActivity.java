package com.example.lidoapps;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.lidoapps.api.ApiClient;
import com.example.lidoapps.api.ApiService;
import com.example.lidoapps.models.LoginRequest;
import com.example.lidoapps.models.LoginResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private Button btnLogin, btnRegister, btnForgotPassword; // 1. Variabel Baru

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnRegister = findViewById(R.id.btn_register_redirect);
        btnForgotPassword = findViewById(R.id.btn_forgot_password); // 2. Inisialisasi

        // Alur Pendaftaran: Redirect ke RegistrationActivity
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, IDCardScanActivity.class);
            startActivity(intent);
        });

        // 3. Alur Lupa Password
        btnForgotPassword.setOnClickListener(v -> {
            Toast.makeText(MainActivity.this, "Mengarah ke halaman Lupa Password...", Toast.LENGTH_SHORT).show();
            // Ganti baris di bawah ini dengan Intent ke ForgotPasswordActivity.class
            // Intent intent = new Intent(MainActivity.this, ForgotPasswordActivity.class);
            // startActivity(intent);
        });

        // Alur Login
        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Username dan Password harus diisi.", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Sedang Login...");
        progressDialog.show();

        // Buat Payload
        LoginRequest request = new LoginRequest(username, password);

        // Panggil API
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.login(request).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                progressDialog.dismiss();
                if (response.isSuccessful() && response.body() != null) {
                    handleLoginResponse(response.body());
                } else {
                    // Jika return 400/500 atau gagal parse (misal: user tidak ditemukan)
                    Toast.makeText(MainActivity.this, "Login Gagal. Cek Username/Password.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                progressDialog.dismiss();
                Log.e("API_ERROR", "Login Error: " + t.getMessage());
                Toast.makeText(MainActivity.this, "Kesalahan koneksi saat login.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleLoginResponse(LoginResponse response) {
        String status = response.getUserStatus();
        String message = response.getMessage();

        if (status != null) {
            switch (status.toLowerCase()) {
                case "active":
                    // Status APPROVED
                    Toast.makeText(this, "Login Berhasil! Selamat datang.", Toast.LENGTH_SHORT).show();
                    // Lanjut ke Dashboard Utama (misal DashboardActivity)
                    // startActivity(new Intent(this, DashboardActivity.class));
                    // finish();
                    break;
                case "pending":
                    // Status PENDING
                    Toast.makeText(this, message != null ? message : "Akun sedang diverifikasi Admin.", Toast.LENGTH_LONG).show();
                    break;
                case "rejected":
                    // Status REJECTED
                    Toast.makeText(this, "Pendaftaran ditolak. Hubungi CS.", Toast.LENGTH_LONG).show();
                    break;
                default:
                    Toast.makeText(this, "Status tidak dikenal.", Toast.LENGTH_LONG).show();
                    break;
            }
        } else {
            // Jika sukses tapi tidak ada status (Asumsi sukses = active)
            Toast.makeText(this, "Login Berhasil! Selamat datang.", Toast.LENGTH_SHORT).show();
        }
    }
}