package com.example.lidoapps;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.example.lidoapps.utils.IDCardValidator;
import com.example.lidoapps.utils.IDCardValidator.ValidationResult;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BulletSpan;

public class IDCardScanActivity extends AppCompatActivity {

    private static final String TAG = "IDCardScanActivity";

    private Button btnScan;
    private Button btnNext;
    private TextView tvStatus;

    private Uri cameraPhotoUri = null;
    private ValidationResult finalResult = null;

    public static final String EXTRA_VALIDATION_RESULT = "extra_validation_result";
    public static final String EXTRA_PHOTO_URI_STRING = "extra_photo_uri_string";

    // =======================
    // ACTIVITY RESULT LAUNCHERS
    // =======================

    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePhotoSelection);

    private final ActivityResultLauncher<Intent> customCameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String uriString = result.getData().getStringExtra(CustomCameraActivity.EXTRA_PHOTO_URI);
                    if (uriString != null) {
                        cameraPhotoUri = Uri.parse(uriString);
                        handlePhotoSelection(cameraPhotoUri);
                    }
                } else {
                    tvStatus.setText("Status: Pemotretan dibatalkan. Silakan coba lagi.");
                    resetUiForNewScan();
                }
            });

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Intent intent = new Intent(this, CustomCameraActivity.class);
                    customCameraLauncher.launch(intent);
                } else {
                    Toast.makeText(this, "Izin kamera diperlukan.", Toast.LENGTH_LONG).show();
                    tvStatus.setText("Status: Izin kamera ditolak.");
                }
            });


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_id_card_scan);

        // ======================
        // SETUP TOOLBAR
        // ======================
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // ======================
        // SETUP UI
        // ======================
        btnScan = findViewById(R.id.btn_start_scan);
        btnNext = findViewById(R.id.btn_next_to_reg);
        tvStatus = findViewById(R.id.tv_scan_status);

        btnNext.setVisibility(View.GONE);
        btnScan.setOnClickListener(v -> showImageSourceDialog());
        btnNext.setOnClickListener(v -> proceedToRegistration());

        tvStatus.setText("Silakan Scan atau Pilih Foto KTP.");

        setupBulletText();
        showImageSourceDialog();
    }


    // ======================
    // BULLET INFO TEXT
    // ======================
    private void setupBulletText() {
        TextView infoText = findViewById(R.id.text_info);

        String bulletText =
                "Pastikan foto KTP jelas\n" +
                        "Tidak blur\n" +
                        "Seluruh bagian dokumen terlihat\n" +
                        "Format: JPG, JPEG, PNG, maksimal 5MB";

        SpannableString spannable = new SpannableString(bulletText);
        String[] lines = bulletText.split("\n");

        int start = 0;
        int bulletRadius = 12;
        int bulletGap = 25;
        int lineSpacing = 60;

        for (String line : lines) {
            int end = start + line.length();

            spannable.setSpan(
                    new BulletSpan(bulletGap, Color.parseColor("#55B8A6"), bulletRadius),
                    start, end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );

            spannable.setSpan(
                    new android.text.style.LineHeightSpan.Standard(lineSpacing),
                    start, end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );

            start = end + 1;
        }

        infoText.setText(spannable);
    }


    // ======================
    // TOMBOL NEXT → REDIRECT KE REGISTRATION
    // ======================
    private void proceedToRegistration() {
        if (finalResult != null && finalResult.isValid && cameraPhotoUri != null) {

            Intent intent = new Intent(IDCardScanActivity.this, RegistrationActivity.class);

            intent.putExtra(EXTRA_VALIDATION_RESULT, finalResult);
            intent.putExtra(EXTRA_PHOTO_URI_STRING, cameraPhotoUri.toString());

            startActivity(intent);
            finish();

        } else {
            Toast.makeText(this, "Data verifikasi belum lengkap.", Toast.LENGTH_SHORT).show();
        }
    }


    @Override
    public void onBackPressed() {
        if (finalResult != null && finalResult.isValid) {
            proceedToRegistration();
        } else {
            setResult(RESULT_CANCELED);
            super.onBackPressed();
        }
    }


    // ======================
    // PILIH FOTO KTP
    // ======================
    private void showImageSourceDialog() {
        String[] options = {"Ambil dari Galeri", "Ambil dari Kamera"};

        new AlertDialog.Builder(this)
                .setTitle("Pilih Sumber Foto KTP")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        imagePickerLauncher.launch("image/*");
                    } else {
                        handleCameraSelection();
                    }
                })
                .setNegativeButton("Batal", (dialog, which) -> {
                    if (finalResult == null) {
                        finish();
                    }
                })
                .show();
    }


    private void handleCameraSelection() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {

            Intent intent = new Intent(this, CustomCameraActivity.class);
            customCameraLauncher.launch(intent);

        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }


    // ======================
    // PROSES VALIDASI FOTO KTP
    // ======================
    private void handlePhotoSelection(Uri uri) {
        if (uri == null) {
            tvStatus.setText("Status: Belum ada foto.");
            return;
        }

        cameraPhotoUri = uri;
        tvStatus.setText("Status: Memproses validasi...");
        finalResult = null;

        btnScan.setEnabled(false);

        new IDCardValidator().validate(this, uri, result -> {

            btnScan.setEnabled(true);

            if (result.isValid) {

                finalResult = result;

                tvStatus.setText("✅ Verifikasi Sukses! Tekan NEXT untuk lanjut.");
                btnScan.setVisibility(View.GONE);
                btnNext.setVisibility(View.VISIBLE);

                Toast.makeText(this, "Verifikasi foto berhasil!", Toast.LENGTH_SHORT).show();

            } else {
                tvStatus.setText("❌ Verifikasi gagal. Silakan coba lagi.");
                cameraPhotoUri = null;
                resetUiForNewScan();
            }
        });
    }

    private void resetUiForNewScan() {
        btnScan.setVisibility(View.VISIBLE);
        btnScan.setEnabled(true);
        btnNext.setVisibility(View.GONE);
        finalResult = null;
    }
}
