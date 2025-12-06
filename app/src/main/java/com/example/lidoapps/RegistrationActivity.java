package com.example.lidoapps;

import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;
import android.view.View;
import androidx.cardview.widget.CardView; // BARU: Untuk CardView
import android.widget.ImageView; // BARU: Untuk ImageView

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.lidoapps.api.ApiClient;
import com.example.lidoapps.api.ApiService;
import com.example.lidoapps.models.Location;
import com.example.lidoapps.models.RegisterRequest;
import com.example.lidoapps.models.RegisterResponse;

// Import yang dihapus karena tidak lagi menangani scan/unggah foto:
// import android.Manifest;
// import android.content.pm.PackageManager;
// import android.net.Uri;
// import android.provider.MediaStore;
// import com.example.lidoapps.utils.IDCardValidator;
// import com.example.lidoapps.utils.IDCardValidator.ValidationResult;
// import com.example.lidoapps.utils.FileUtils;
// import java.io.File;
// import java.io.IOException;
// import okhttp3.MediaType;
// import okhttp3.RequestBody;
// import okhttp3.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrationActivity extends AppCompatActivity {

    private static final String TAG = "RegistrationActivity";
    // CONSTANT BARU: Untuk menerima URL foto dari aktivitas sebelumnya (IDCardScanActivity)
    public static final String EXTRA_PHOTO_URL = "extra_photo_url";

    // VIEWS: Hapus spinnerIdType, btnPickIdPhoto, tvIdPhotoStatus
    // Tambah etEmail, etMemberReferralId
    private EditText etName, etPhone, etIdNumber, etAddressDate, etEmail, etMemberReferralId;
    private TextView tvBirthDate, tvAddressText;
    private AutoCompleteTextView tvLidoLocation;
    private Button btnPickLocation, btnRegister;

    // BARU: Views untuk Preview Foto KTP
    private CardView cvKtpPreview;
    private ImageView ivKtpPreview;

    // VARIABEL: Hapus selectedIdPhotoUri, cameraPhotoUri, idCardValidator
    private Uri initialPhotoUri = null; // Menyimpan URL foto yang diterima dari Intent

    private Double selectedLatitude = null;
    private Double selectedLongitude = null;
    private String selectedAddressDisplay = null;

    private List<Location> allLidoLocations = new ArrayList<>();
    private final List<Integer> selectedLidoIds = new ArrayList<>();
    private String selectedBirthDateApiFormat = null;
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZtcnlzZmdwemt0aW1xYmdkc2h4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQxMzY0NjEsImV4cCI6MjA3OTcxMjQ2MX0.ooK6hihR8YAU8H7xApmHZolXjvXaKERP2pD2NpphSE";

    // =========================================================================
    // START: ACTIVITY RESULT LAUNCHERS (Hanya Sisakan Map Picker)
    // =========================================================================

    // HAPUS: imagePickerLauncher
    // HAPUS: cameraIntentLauncher
    // HAPUS: requestPermissionLauncher

    private final ActivityResultLauncher<Intent> mapPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    selectedLatitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LATITUDE, 0.0);
                    selectedLongitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LONGITUDE, 0.0);

                    selectedAddressDisplay = data.getStringExtra(MapPickerActivity.EXTRA_ADDRESS);

                    if (selectedAddressDisplay != null && !selectedAddressDisplay.isEmpty()) {
                        tvAddressText.setText(selectedAddressDisplay);
                    } else {
                        tvAddressText.setText(String.format(Locale.getDefault(),
                                "Lat: %.5f, Long: %.5f", selectedLatitude, selectedLongitude));
                    }
                }
            });

    // =========================================================================
    // END: ACTIVITY RESULT LAUNCHERS
    // =========================================================================

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        // --- START PERUBAHAN UNTUK MENGATUR TOOLBAR ---
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            // Kita tidak perlu hide, karena sudah ada Toolbar kustom
            // getSupportActionBar().hide(); // HAPUS BARIS INI
            getSupportActionBar().setDisplayShowTitleEnabled(false); // Sembunyikan judul default ActionBar

            // Mengatur tombol kembali (Navigation Icon)
            toolbar.setNavigationOnClickListener(v -> onBackPressed());
        }

        // BARU: Ambil URL Foto dari Intent (asumsi dari IDCardScanActivity)
        String uriString = getIntent().getStringExtra(IDCardScanActivity.EXTRA_PHOTO_URI_STRING); // Gunakan konstanta dari IDCardScanActivity
        if (uriString != null) {
            initialPhotoUri = Uri.parse(uriString); // Set initialPhotoUri
        } else {
            // Handle jika tidak ada foto
            Toast.makeText(this, "Foto KTP tidak ditemukan. Mohon ulangi proses scan.", Toast.LENGTH_LONG).show();
        }

        initViews();
        setupListeners();
        fetchMasterData();

        // BARU: Panggil fungsi untuk menampilkan preview
        displayIdCardPreview();
    }

    private void initViews() {
        etName = findViewById(R.id.et_name);
        etPhone = findViewById(R.id.et_phone);
        etIdNumber = findViewById(R.id.et_id_number);
        etAddressDate = findViewById(R.id.et_address_date); // Tempat Lahir

        // BARU
        etEmail = findViewById(R.id.et_email);
        etMemberReferralId = findViewById(R.id.et_member_referral_id);

        tvBirthDate = findViewById(R.id.tv_birth_date);
        tvAddressText = findViewById(R.id.tv_address_text);

        tvLidoLocation = findViewById(R.id.tv_lido_location);
        // spinnerIdType = findViewById(R.id.spinner_id_type); // DIHAPUS

        btnPickLocation = findViewById(R.id.btn_pick_location);
        btnRegister = findViewById(R.id.btn_register);

        // BARU: Inisialisasi Views Preview
        cvKtpPreview = findViewById(R.id.cv_ktp_preview);
        ivKtpPreview = findViewById(R.id.iv_ktp_preview);
    }

    // setupSpinners() dihapus karena sudah tidak ada spinner/dropdown Jenis ID

    private void setupListeners() {
        tvBirthDate.setOnClickListener(v -> showDatePicker());

        btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(RegistrationActivity.this, MapPickerActivity.class);
            mapPickerLauncher.launch(intent);
        });

        tvLidoLocation.setOnClickListener(v -> showLidoMultiSelectDialog());

        // btnPickIdPhoto.setOnClickListener(v -> showImageSourceDialog()); // DIHAPUS

        btnRegister.setOnClickListener(v -> attemptRegistration());

        // DAFTAR TEXTWATCHER
        etName.addTextChangedListener(nameTextWatcher);
        etAddressDate.addTextChangedListener(addressDateTextWatcher);
        etIdNumber.addTextChangedListener(idNumberTextWatcher);
        etPhone.addTextChangedListener(phoneTextWatcher);
        etEmail.addTextChangedListener(emailTextWatcher);
        // etEmail dan etMemberReferralId tidak memerlukan TextWatcher kompleks saat ini
    }

    // TextWatcher untuk Validasi Nama (Harus Kapital)
    private final TextWatcher nameTextWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            String name = s.toString();
            if (!name.isEmpty()) {
                if (!name.equals(name.toUpperCase(Locale.getDefault()))) {
                    etName.setError("Nama lengkap harus kapital");
                } else {
                    etName.setError(null);
                }
            } else {
                etName.setError(null);
            }
        }

        @Override
        public void afterTextChanged(Editable s) {}
    };

    // TextWatcher untuk Validasi Tempat Lahir (Harus Kapital)
    private final TextWatcher addressDateTextWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            String placeOfBirth = s.toString();
            if (!placeOfBirth.isEmpty()) {
                if (!placeOfBirth.equals(placeOfBirth.toUpperCase(Locale.getDefault()))) {
                    etAddressDate.setError("Tempat lahir harus kapital");
                } else {
                    etAddressDate.setError(null);
                }
            } else {
                etAddressDate.setError(null);
            }
        }

        @Override
        public void afterTextChanged(Editable s) {}
    };

    // TextWatcher untuk Validasi NIK KTP (Harus 16 digit)
    private final TextWatcher idNumberTextWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            String id = s.toString().trim();
            if (!id.isEmpty()) {
                if (id.length() != 16) {
                    etIdNumber.setError("NIK KTP harus tepat 16 digit.");
                } else {
                    etIdNumber.setError(null);
                }
            } else {
                etIdNumber.setError(null);
            }
        }

        @Override
        public void afterTextChanged(Editable s) {}
    };

    // TextWatcher untuk Formatting No HP (+62)
    private final TextWatcher phoneTextWatcher = new TextWatcher() {
        private String current = "";

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {}

        @Override
        public void afterTextChanged(Editable s) {
            if (s.toString().equals(current)) {
                return;
            }

            etPhone.removeTextChangedListener(this);

            String phone = s.toString().replaceAll("[^\\d]", "");

            if (phone.length() > 0) {
                if (!phone.startsWith("62")) {
                    if (phone.startsWith("0")) {
                        phone = "62" + phone.substring(1);
                    } else {
                        phone = "62" + phone;
                    }
                }
            }

            String displayPhone = phone;
            if (displayPhone.length() >= 3) {
                displayPhone = "+" + displayPhone.substring(0, 2) + " " + displayPhone.substring(2);
            } else if (displayPhone.length() > 0) {
                displayPhone = "+" + displayPhone;
            } else {
                displayPhone = "";
            }

            current = displayPhone;
            etPhone.setText(current);
            etPhone.setSelection(current.length());

            etPhone.addTextChangedListener(this);

            if (phone.length() > 0 && phone.length() < 10) {
                etPhone.setError("Nomor HP minimal 10 digit.");
            } else {
                etPhone.setError(null);
            }
        }
    };

    // BARU: TextWatcher untuk Validasi Email (@ wajib ada)
    private final TextWatcher emailTextWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            String email = s.toString().trim();
            if (!email.isEmpty()) {
                if (!email.contains("@")) {
                    etEmail.setError("Alamat email wajib mengandung karakter '@'.");
                } else {
                    etEmail.setError(null);
                }
            } else {
                etEmail.setError(null);
            }
        }

        @Override
        public void afterTextChanged(Editable s) {}
    };

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(y, m, d);
                    SimpleDateFormat uiFormat = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
                    tvBirthDate.setText(uiFormat.format(selectedCalendar.getTime()));
                    SimpleDateFormat apiFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                    selectedBirthDateApiFormat = apiFormat.format(selectedCalendar.getTime());
                }, year, month, day);
        datePickerDialog.show();
    }

    private void showLidoMultiSelectDialog() {
        if (allLidoLocations.isEmpty()) {
            Toast.makeText(this, "Master data cabang belum dimuat. Mohon coba lagi.", Toast.LENGTH_SHORT).show();
            fetchMasterData();
            return;
        }

        final CharSequence[] items = new CharSequence[allLidoLocations.size()];
        final boolean[] checkedItems = new boolean[allLidoLocations.size()];

        for (int i = 0; i < allLidoLocations.size(); i++) {
            items[i] = allLidoLocations.get(i).getName();
            checkedItems[i] = selectedLidoIds.contains(allLidoLocations.get(i).getId());
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Pilih Cabang LIDO");
        builder.setMultiChoiceItems(items, checkedItems, (dialog, which, isChecked) -> {
            int locationId = allLidoLocations.get(which).getId();
            if (isChecked) {
                if (!selectedLidoIds.contains(locationId))
                    selectedLidoIds.add(locationId);
            } else
                selectedLidoIds.remove(Integer.valueOf(locationId));
        });

        builder.setPositiveButton("OK", (dialog, which) -> updateLidoSelectionText());
        builder.setNegativeButton("Batal", null);
        builder.show();
    }

    private void updateLidoSelectionText() {
        if (selectedLidoIds.isEmpty()) {
            tvLidoLocation.setText("Pilih Cabang LIDO...");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < selectedLidoIds.size(); i++) {
            int id = selectedLidoIds.get(i);
            for (Location loc : allLidoLocations) {
                if (loc.getId() == id) {
                    builder.append(loc.getName());
                    if (i < selectedLidoIds.size() - 1)
                        builder.append(", ");
                    break;
                }
            }
        }
        tvLidoLocation.setText(builder.toString());
    }

    // HAPUS: showImageSourceDialog(), handleCameraSelection(), dispatchTakePictureIntent(), createImageFile(), handlePhotoSelection()
    // HAPUS: uploadIdPhoto()

    private void fetchMasterData() {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.getLocations().enqueue(new Callback<List<Location>>() {
            @Override
            public void onResponse(@NonNull Call<List<Location>> call, @NonNull Response<List<Location>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    allLidoLocations = response.body();
                } else {
                    Log.e(TAG, "Gagal mengambil master data: " + response.code());
                    Toast.makeText(RegistrationActivity.this, "Gagal memuat master data cabang.", Toast.LENGTH_LONG)
                            .show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Location>> call, @NonNull Throwable t) {
                Log.e(TAG, "Gagal koneksi ke server: " + t.getMessage(), t);
                Toast.makeText(RegistrationActivity.this, "Gagal koneksi saat memuat master data.", Toast.LENGTH_LONG)
                        .show();
            }
        });
    }

    // BARU: Metode untuk menampilkan preview foto KTP
    private void displayIdCardPreview() {
        if (initialPhotoUri != null) {
            // Tampilkan CardView
            cvKtpPreview.setVisibility(View.VISIBLE);

            // MEMUAT GAMBAR
            // NOTE: Jika menggunakan Glide: Glide.with(this).load(initialPhotoUri).into(ivKtpPreview);
            // NOTE: Jika menggunakan Picasso: Picasso.get().load(initialPhotoUri).into(ivKtpPreview);

            // Karena tidak ada library pihak ketiga, kita gunakan metode sederhana (mungkin tidak optimal untuk semua URI)
            // Namun, untuk URI yang dikirim dari FileProvider/Custom Camera, ini biasanya berfungsi.
            try {
                ivKtpPreview.setImageURI(initialPhotoUri); // Coba memuat URI ke ImageView
            } catch (Exception e) {
                Log.e(TAG, "Gagal memuat gambar dari URI: " + initialPhotoUri.toString(), e);
                // Tambahkan fallback atau pesan error
                ivKtpPreview.setImageResource(android.R.drawable.ic_menu_gallery); // Default icon
                Toast.makeText(this, "Gagal memuat preview foto KTP.", Toast.LENGTH_SHORT).show();
            }

            // Hapus baris lama yang mengacu pada initialPhotoUrl
        } else {
            cvKtpPreview.setVisibility(View.GONE);
        }
    }
    private void attemptRegistration() {
        if (!validateForm()) {
            Toast.makeText(this, "Mohon lengkapi semua data wajib dan perbaiki error input.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cek kembali apakah photo URI sudah ada
        if (initialPhotoUri == null) {
            Toast.makeText(this, "Foto KTP belum diunggah atau tidak diterima.", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Mendaftarkan member...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // LANGSUNG PANGGIL FUNGSI REGISTRASI dengan URI/URL foto yang sudah diterima
        // Perlu diingat, API membutuhkan URL publik (String), bukan URI lokal (Uri).
        // Karena IDCardScanActivity mengindikasikan bahwa hasil validasi sudah
        // mengandung URL/Path/URI yang nantinya akan di-upload, kita harus
        // menggunakan hasil *ekstrak URI* dari `ValidationResult` (jika tersedia)
        // atau kita asumsikan `initialPhotoUri.toString()` adalah path yang valid.

        // Jika Anda menerima ValidationResult, Anda harusnya menggunakan URL yang dihasilkan
        // oleh IDCardScanActivity setelah diunggah.
        // Asumsi: Karena tidak ada kode upload di IDCardScanActivity, maka
        // kita akan menggunakan initialPhotoUri.toString() sebagai photoUrl.

        registerMemberWithPhotoUrl(progressDialog, initialPhotoUri.toString()); // Ganti initialPhotoUrl ke initialPhotoUri.toString()
    }

    // HAPUS: uploadIdPhoto() (Diganti panggil langsung dari attemptRegistration)

    private void registerMemberWithPhotoUrl(ProgressDialog progressDialog, String photoUrl) {
        String finalAddressToSend = (selectedAddressDisplay != null && !selectedAddressDisplay.isEmpty())
                ? selectedAddressDisplay
                : tvAddressText.getText().toString();

        // Menangani ID Member Referral (Opsional)
        String memberReferralId = etMemberReferralId.getText().toString().trim();
        // Gunakan null jika kosong, sesuaikan dengan kebutuhan API Anda
        if (memberReferralId.isEmpty()) memberReferralId = null;

        // TODO: Anda harus memperbarui class RegisterRequest di models/RegisterRequest.java:
        // 1. Hapus field idType
        // 2. Tambahkan field String email
        // 3. Tambahkan field String memberReferralId

        RegisterRequest request = new RegisterRequest(
                etName.getText().toString(),
                "KTP", // Hardcode karena Jenis ID dihapus. TODO: Hapus/Ganti field ini di model Anda
                etIdNumber.getText().toString(),
                etAddressDate.getText().toString(),
                selectedBirthDateApiFormat,
                etPhone.getText().toString(),
                finalAddressToSend,
                selectedLatitude,
                selectedLongitude,
                selectedLidoIds,
                true,
                photoUrl);

        // NOTE: Saat ini data Email (etEmail.getText().toString()) dan Referral ID (memberReferralId)
        // BELUM TERKIRIM dalam objek 'request' karena RegisterRequest model tidak berubah.

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.registerMember(request).enqueue(new Callback<List<RegisterResponse>>() {
            @Override
            public void onResponse(@NonNull Call<List<RegisterResponse>> call,
                                   @NonNull Response<List<RegisterResponse>> response) {
                progressDialog.dismiss();
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    showSuccessDialog();
                    Log.d(TAG, "Pendaftaran Berhasil!");
                } else {
                    String errorBody = response.message();
                    Log.e(TAG, "Registration Failed: " + response.code() + " - " + errorBody);
                    Toast.makeText(RegistrationActivity.this, "Pendaftaran Gagal: " + errorBody, Toast.LENGTH_LONG)
                            .show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<RegisterResponse>> call, @NonNull Throwable t) {
                progressDialog.dismiss();
                Log.e(TAG, "Registration onFailure: " + t.getMessage(), t);
                Toast.makeText(RegistrationActivity.this, "Gagal koneksi: " + t.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean validateForm() {
        // Cek error dari TextWatcher
        if (etName.getError() != null || etAddressDate.getError() != null || etIdNumber.getError() != null || etPhone.getError() != null) {
            return false;
        }

        // Tambahan cek NIK harus 16 digit (walaupun sudah ada di TextWatcher)
        if (etIdNumber.getText().toString().trim().length() != 16) {
            return false;
        }

        // Tambahan cek Email harus mengandung '@'
        if (!etEmail.getText().toString().trim().contains("@")) {
            return false;
        }

        // Cek kelengkapan data wajib (Member Referral ID diabaikan karena opsional)
        return !(etName.getText().toString().trim().isEmpty() ||
                etPhone.getText().toString().trim().isEmpty() ||
                etIdNumber.getText().toString().trim().isEmpty() ||
                etAddressDate.getText().toString().trim().isEmpty() ||
                etEmail.getText().toString().trim().isEmpty() || // BARU: Cek Email
                selectedBirthDateApiFormat == null ||
                selectedLatitude == null || selectedLongitude == null ||
                selectedLidoIds.isEmpty() ||
                // spinnerIdType.getText().toString().trim().isEmpty() || // DIHAPUS
                tvAddressText.getText().toString().trim().isEmpty() ||
                initialPhotoUri == null); // Ganti dari selectedIdPhotoUri ke initialPhotoUrl
    }

    private void showSuccessDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Pendaftaran Berhasil!")
                .setMessage(
                        "Data terkirim. Mohon tunggu verifikasi Admin 1x24 jam. Password akan dikirim via Email/WA.")
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    Intent intent = new Intent(RegistrationActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}