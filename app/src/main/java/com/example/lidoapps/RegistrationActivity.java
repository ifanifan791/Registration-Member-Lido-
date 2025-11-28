package com.example.lidoapps;

import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.lidoapps.api.ApiClient;
import com.example.lidoapps.api.ApiService;
import com.example.lidoapps.models.Location;
import com.example.lidoapps.models.RegisterRequest;
import com.example.lidoapps.models.RegisterResponse;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import android.webkit.MimeTypeMap;

public class RegistrationActivity extends AppCompatActivity {

    private static final String TAG = "RegistrationActivity";

    private EditText etName, etPhone, etIdNumber, etAddressDate;
    private TextView tvBirthDate, tvAddressText, tvLidoLocation;
    private Spinner spinnerIdType;
    private Button btnPickLocation, btnRegister;

    private Button btnPickIdPhoto;
    private TextView tvIdPhotoStatus;
    private Uri selectedIdPhotoUri = null;

    private Double selectedLatitude = null;
    private Double selectedLongitude = null;

    private List<Location> allLidoLocations = new ArrayList<>();
    private final List<Integer> selectedLidoIds = new ArrayList<>();
    private String selectedBirthDateApiFormat = null;

    // NOTE: jika ini ANON key, bucket harus PUBLIC. Jangan commit service_role ke
    // repo publik.
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZtcnlzZmdwemt0aW1xYmdkc2h4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQxMzY0NjEsImV4cCI6MjA3OTcxMjQ2MX0.ooK6hihR8YAU8H7xApmHZolvXjvXaKERP2pD2NpphSE";
    // private static final String SUPABASE_ANON_KEY =
    // "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZtcnlzZmdwemt0aW1xYmdkc2h4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQxMzY0NjEsImV4cCI6MjA3OTcxMjQ2MX0.ooK6hihR8YAU8H7xApmHZolvXjvXaKERP2pD2NpphSE";

    // Activity result launchers
    private final ActivityResultLauncher<Intent> mapPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    selectedLatitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LATITUDE, 0.0);
                    selectedLongitude = data.getDoubleExtra(MapPickerActivity.EXTRA_LONGITUDE, 0.0);
                    String addressDisplay = String.format(Locale.getDefault(),
                            "Lat: %.5f, Long: %.5f", selectedLatitude, selectedLongitude);
                    tvAddressText.setText(addressDisplay);
                }
            });

    private final ActivityResultLauncher<String> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedIdPhotoUri = uri;
                    tvIdPhotoStatus.setText("Foto ID Dipilih. Siap diunggah.");
                } else {
                    selectedIdPhotoUri = null;
                    tvIdPhotoStatus.setText("Status: Belum ada foto yang dipilih");
                }
            });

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
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.id_type_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIdType.setAdapter(adapter);
    }

    private void setupListeners() {
        tvBirthDate.setOnClickListener(v -> showDatePicker());
        btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(RegistrationActivity.this, MapPickerActivity.class);
            mapPickerLauncher.launch(intent);
        });
        tvLidoLocation.setOnClickListener(v -> showLidoMultiSelectDialog());
        btnPickIdPhoto.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        btnRegister.setOnClickListener(v -> attemptRegistration());
    }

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
            Toast.makeText(this, "Mohon lengkapi semua data wajib, termasuk foto ID.", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Mengunggah foto dan mendaftarkan member...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        uploadIdPhoto(progressDialog);
    }

    private byte[] getFileBytesFromUri(Uri uri) throws IOException {
        // Membaca konten file dari Uri secara langsung menggunakan ContentResolver
        InputStream inputStream = getContentResolver().openInputStream(uri);
        if (inputStream == null) {
            return null;
        }

        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len;

        // Baca file dalam potongan
        while ((len = inputStream.read(buffer)) != -1) {
            byteBuffer.write(buffer, 0, len);
        }

        inputStream.close();
        return byteBuffer.toByteArray();
    }

    // Ganti method uploadIdPhoto() yang lama
    /**
     * Upload file sebagai RAW RequestBody (bukan multipart) ke:
     * PUT /storage/v1/object/{bucket}/{path}
     */
    private void uploadIdPhoto(ProgressDialog progressDialog) {
        if (selectedIdPhotoUri == null) {
            progressDialog.dismiss();
            Toast.makeText(this, "Foto ID belum dipilih.", Toast.LENGTH_SHORT).show();
            return;
        }

        byte[] fileBytes;
        try {
            // Menggunakan method getFileBytesFromUri yang sudah ada di kelas ini
            fileBytes = getFileBytesFromUri(selectedIdPhotoUri);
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

        // MIME type
        String mime = getContentResolver().getType(selectedIdPhotoUri);
        if (mime == null)
            mime = "image/jpeg";

        // ekstensi
        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if (ext == null)
            ext = "jpg";

        // --- Start: PERBAIKAN PENTING ---
        final String BUCKET_NAME = "id_card"; // Nama bucket Anda di Supabase

        // Path/nama file di dalam bucket: [id_number]_[timestamp].[ext]
        String filePathInBucket = etIdNumber.getText().toString().trim()
                + "_" + System.currentTimeMillis() + "." + ext;

        RequestBody fileBody = RequestBody.create(
                fileBytes,
                MediaType.parse(mime));

        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        // Memanggil overload yang benar dengan 4 parameter: x-upsert, bucket, path, fileBody
        // Ini akan memetakan ke: PUT /storage/v1/object/{bucket}/{path}
        Call<ResponseBody> call = apiService.uploadImageRaw(
                "true", // Header "x-upsert": true (untuk menimpa jika nama file sama)
                BUCKET_NAME,
                filePathInBucket,
                fileBody);
        // --- End: PERBAIKAN PENTING ---

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    // Konfigurasi Public URL menggunakan BASE_URL dari ApiClient
                    String publicUrl = ApiClient.BASE_URL + "storage/v1/object/public/" + BUCKET_NAME + "/"
                            + filePathInBucket;

                    Log.d(TAG, "Upload berhasil: " + publicUrl);

                    registerMemberWithPhotoUrl(progressDialog, publicUrl);

                } else {
                    progressDialog.dismiss();
                    // Error 404 kemungkinan besar karena RLS (Policy) atau Bucket Name salah
                    Log.e(TAG, "Upload gagal: " + response.code());

                    try {
                        // Coba ambil pesan error body
                        Log.e(TAG, "Error body: " + response.errorBody().string());
                    } catch (Exception ignored) {
                    }

                    Toast.makeText(RegistrationActivity.this,
                            "Upload gagal. Cek RLS Storage & Code: " + response.code(),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                progressDialog.dismiss();
                Log.e(TAG, "Upload error: " + t.getMessage());
                Toast.makeText(RegistrationActivity.this,
                        "Upload gagal (Koneksi): " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
    private void registerMemberWithPhotoUrl(ProgressDialog progressDialog, String photoUrl) {
        RegisterRequest request = new RegisterRequest(
                etName.getText().toString(),
                spinnerIdType.getSelectedItem().toString(),
                etIdNumber.getText().toString(),
                etAddressDate.getText().toString(),
                selectedBirthDateApiFormat,
                etPhone.getText().toString(),
                tvAddressText.getText().toString(),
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
        return !(etName.getText().toString().trim().isEmpty() ||
                etPhone.getText().toString().trim().isEmpty() ||
                etIdNumber.getText().toString().trim().isEmpty() ||
                etAddressDate.getText().toString().trim().isEmpty() ||
                selectedBirthDateApiFormat == null ||
                selectedLatitude == null || selectedLongitude == null ||
                selectedLidoIds.isEmpty() ||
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