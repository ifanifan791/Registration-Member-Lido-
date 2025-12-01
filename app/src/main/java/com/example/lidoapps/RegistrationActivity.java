package com.example.lidoapps;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.webkit.MimeTypeMap;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.lidoapps.api.ApiClient;
import com.example.lidoapps.api.ApiService;
import com.example.lidoapps.models.Location;
import com.example.lidoapps.models.RegisterRequest;
import com.example.lidoapps.models.RegisterResponse;
import com.example.lidoapps.utils.IDCardValidator;
import com.example.lidoapps.utils.IDCardValidator.ValidationResult;
import com.example.lidoapps.utils.FileUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrationActivity extends AppCompatActivity {

    private static final String TAG = "RegistrationActivity";

    private EditText etName, etPhone, etIdNumber, etAddressDate;
    private TextView tvBirthDate, tvAddressText;
    private AutoCompleteTextView tvLidoLocation;
    private AutoCompleteTextView spinnerIdType;
    private Button btnPickLocation, btnRegister;
    private Button btnPickIdPhoto;
    private TextView tvIdPhotoStatus;

    private Uri selectedIdPhotoUri = null;
    private Uri cameraPhotoUri = null;

    private Double selectedLatitude = null;
    private Double selectedLongitude = null;
    private String selectedAddressDisplay = null; 

    private List<Location> allLidoLocations = new ArrayList<>();
    private final List<Integer> selectedLidoIds = new ArrayList<>();
    private String selectedBirthDateApiFormat = null;

    private final IDCardValidator idCardValidator = new IDCardValidator();

    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZtcnlzZmdwemt0aW1xYmdkc2h4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQxMzY0NjEsImV4cCI6MjA3OTcxMjQ2MX0.ooK6hihR8YAU8H7xApmHZolXjvXaKERP2pD2NpphSE";

    // =========================================================================
    // START: ACTIVITY RESULT LAUNCHERS
    // =========================================================================

    private final ActivityResultLauncher<String> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            this::handlePhotoSelection);

    private final ActivityResultLauncher<Intent> mapPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    selectedLatitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LATITUDE, 0.0);
                    selectedLongitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LONGITUDE, 0.0);

                    // Ambil alamat lengkap yang sudah diformat (Alamat (lat:x, lon:y))
                    selectedAddressDisplay = data.getStringExtra(MapPickerActivity.EXTRA_ADDRESS);

                    // KUNCI: Tampilkan string alamat lengkap secara langsung
                    if (selectedAddressDisplay != null && !selectedAddressDisplay.isEmpty()) {
                        tvAddressText.setText(selectedAddressDisplay);
                    } else {
                        // Fallback jika MapPickerActivity gagal mengembalikan string alamat
                        tvAddressText.setText(String.format(Locale.getDefault(),
                                "Lat: %.5f, Long: %.5f", selectedLatitude, selectedLongitude));
                    }
                }
            });

    private final ActivityResultLauncher<Intent> cameraIntentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && cameraPhotoUri != null) {
                    handlePhotoSelection(cameraPhotoUri);
                } else {
                    cameraPhotoUri = null;
                    tvIdPhotoStatus.setText("Status: Belum ada foto yang dipilih");
                }
            });

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    dispatchTakePictureIntent();
                } else {
                    Toast.makeText(this, "Izin kamera diperlukan untuk mengambil foto ID.", Toast.LENGTH_LONG).show();
                }
            });

    // =========================================================================
    // END: ACTIVITY RESULT LAUNCHERS
    // =========================================================================

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        initViews();
        setupSpinners();
        setupListeners();
        fetchMasterData();
    }

    private void initViews() {
        etName = findViewById(R.id.et_name);
        etPhone = findViewById(R.id.et_phone);
        etIdNumber = findViewById(R.id.et_id_number);
        etAddressDate = findViewById(R.id.et_address_date);

        tvBirthDate = findViewById(R.id.tv_birth_date);
        tvAddressText = findViewById(R.id.tv_address_text);

        tvLidoLocation = findViewById(R.id.tv_lido_location);
        spinnerIdType = findViewById(R.id.spinner_id_type);

        btnPickLocation = findViewById(R.id.btn_pick_location);
        btnRegister = findViewById(R.id.btn_register);

        btnPickIdPhoto = findViewById(R.id.btn_pick_id_photo);
        tvIdPhotoStatus = findViewById(R.id.tv_id_photo_status);
    }

    private void setupSpinners() {
        String[] idTypes = getResources().getStringArray(R.array.id_type_array);

        ArrayAdapter<String> idTypeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                idTypes
        );

        spinnerIdType.setAdapter(idTypeAdapter);
    }

    private void setupListeners() {
        tvBirthDate.setOnClickListener(v -> showDatePicker());
        btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(RegistrationActivity.this, MapPickerActivity.class);
            mapPickerLauncher.launch(intent);
        });

        tvLidoLocation.setOnClickListener(v -> showLidoMultiSelectDialog());

        btnPickIdPhoto.setOnClickListener(v -> showImageSourceDialog());

        btnRegister.setOnClickListener(v -> attemptRegistration());

        etIdNumber.addTextChangedListener(idNumberTextWatcher);
        etPhone.addTextChangedListener(phoneTextWatcher);
    }

    // TextWatcher untuk Validasi No ID (KTP = 16 digit)
    private final TextWatcher idNumberTextWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            String id = s.toString().trim();
            if (!id.isEmpty()) {
                if (id.length() != 16) {
                    etIdNumber.setError("Nomor ID harus tepat 16 digit (NIK/KTP).");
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
        builder.setTitle("Pilih Cabang LIDO (Bisa Lebih dari Satu)");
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

    private void showImageSourceDialog() {
        String[] options = { "Ambil dari Galeri", "Ambil dari Kamera" };
        new AlertDialog.Builder(this)
                .setTitle("Pilih Sumber Foto")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        imagePickerLauncher.launch("image/*");
                    } else if (which == 1) {
                        handleCameraSelection();
                    }
                })
                .show();
    }

    private void handleCameraSelection() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            dispatchTakePictureIntent();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void dispatchTakePictureIntent() {
        try {
            File photoFile = createImageFile();
            if (photoFile != null) {
                cameraPhotoUri = FileProvider.getUriForFile(
                        this,
                        getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);

                Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);

                takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
                    cameraIntentLauncher.launch(takePictureIntent);
                } else {
                    Toast.makeText(this, "Aplikasi kamera tidak ditemukan di perangkat ini.", Toast.LENGTH_LONG).show();
                    cameraPhotoUri = null;
                }
            }
        } catch (IOException ex) {
            Log.e(TAG, "Gagal membuat file foto: " + ex.getMessage());
            Toast.makeText(this, "Gagal memulai kamera.", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Calendar.getInstance().getTime());
        String imageFileName = "JPEG_" + timeStamp + "_";

        File storageDir = getExternalCacheDir();

        File image = File.createTempFile(
                imageFileName, /* prefix */
                ".jpg", /* suffix */
                storageDir /* directory */
        );
        return image;
    }

    private void handlePhotoSelection(Uri uri) {
        if (uri == null) {
            selectedIdPhotoUri = null;
            tvIdPhotoStatus.setText("Status: Belum ada foto yang dipilih");
            return;
        }

        tvIdPhotoStatus.setText("Status: Memproses validasi dokumen (ML Kit)...");

        idCardValidator.validate(this, uri, new IDCardValidator.ValidationCallback() {
            @Override
            public void onValidationResult(ValidationResult result) {
                if (result.isValid) {
                    selectedIdPhotoUri = uri;
                    tvIdPhotoStatus.setText(result.errorMessage + " (Siap diunggah)");
                    Toast.makeText(RegistrationActivity.this, "Verifikasi Foto Sukses!", Toast.LENGTH_SHORT).show();
                } else {
                    selectedIdPhotoUri = null;
                    cameraPhotoUri = null;
                    tvIdPhotoStatus.setText("Status: Belum ada foto yang dipilih");

                    new AlertDialog.Builder(RegistrationActivity.this)
                            .setTitle("Verifikasi Foto Gagal ❌")
                            .setMessage(result.errorMessage)
                            .setPositiveButton("OK", null)
                            .show();
                }
            }
        });
    }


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

    private void attemptRegistration() {
        if (!validateForm()) {
            Toast.makeText(this, "Mohon lengkapi semua data wajib, perbaiki error input, dan pastikan foto ID sudah tervalidasi.", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Mengunggah foto dan mendaftarkan member...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        uploadIdPhoto(progressDialog);
    }

    private void uploadIdPhoto(ProgressDialog progressDialog) {
        if (selectedIdPhotoUri == null) {
            progressDialog.dismiss();
            Toast.makeText(this, "Foto ID belum dipilih.", Toast.LENGTH_SHORT).show();
            return;
        }

        byte[] fileBytes;
        try {
            fileBytes = FileUtils.getFileBytesFromUri(this, selectedIdPhotoUri);
        } catch (IOException e) {
            progressDialog.dismiss();
            Log.e(TAG, "Gagal membaca file dari Uri", e);
            Toast.makeText(this, "Gagal membaca foto.", Toast.LENGTH_LONG).show();
            return;
        }

        if (fileBytes == null || fileBytes.length == 0) {
            progressDialog.dismiss();
            Log.e(TAG, "File kosong.");
            Toast.makeText(this, "File foto kosong.", Toast.LENGTH_LONG).show();
            return;
        }

        String mime = getContentResolver().getType(selectedIdPhotoUri);
        if (mime == null)
            mime = "image/jpeg";

        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if (ext == null)
            ext = "jpg";

        final String BUCKET_NAME = "id_card";

        String filePathInBucket = etIdNumber.getText().toString().trim()
                + "_" + System.currentTimeMillis() + "." + ext;

        RequestBody fileBody = RequestBody.create(
                fileBytes,
                MediaType.parse(mime));

        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        Call<ResponseBody> call = apiService.uploadImageRaw(
                "true",
                BUCKET_NAME,
                filePathInBucket,
                fileBody);

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    String publicUrl = ApiClient.BASE_URL + "storage/v1/object/public/" + BUCKET_NAME + "/"
                            + filePathInBucket;

                    Log.d(TAG, "Upload berhasil: " + publicUrl);

                    registerMemberWithPhotoUrl(progressDialog, publicUrl);

                } else {
                    progressDialog.dismiss();
                    Log.e(TAG, "Upload gagal: " + response.code());
                    try {
                        Log.e(TAG, "Error body: " + response.errorBody().string());
                    } catch (Exception ignored) {
                    }
                    Toast.makeText(RegistrationActivity.this,
                            "Upload gagal. Cek RLS Storage & Code: " + response.code(),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                progressDialog.dismiss();
                Log.e(TAG, "Upload error: " + t.getMessage());
                Toast.makeText(RegistrationActivity.this,
                        "Upload gagal (Koneksi): " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void registerMemberWithPhotoUrl(ProgressDialog progressDialog, String photoUrl) {
        // Gunakan selectedAddressDisplay yang sudah diformat dari MapPickerActivity
        String finalAddressToSend = (selectedAddressDisplay != null && !selectedAddressDisplay.isEmpty())
                ? selectedAddressDisplay
                : tvAddressText.getText().toString(); 

        RegisterRequest request = new RegisterRequest(
                etName.getText().toString(),
                spinnerIdType.getText().toString(),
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
        if (etIdNumber.getError() != null || etPhone.getError() != null) {
            return false;
        }

        return !(etName.getText().toString().trim().isEmpty() ||
                etPhone.getText().toString().trim().isEmpty() ||
                etIdNumber.getText().toString().trim().isEmpty() ||
                etAddressDate.getText().toString().trim().isEmpty() ||
                selectedBirthDateApiFormat == null ||
                selectedLatitude == null || selectedLongitude == null ||
                selectedLidoIds.isEmpty() ||
                spinnerIdType.getText().toString().trim().isEmpty() ||
                tvAddressText.getText().toString().trim().isEmpty() ||
                selectedIdPhotoUri == null); 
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