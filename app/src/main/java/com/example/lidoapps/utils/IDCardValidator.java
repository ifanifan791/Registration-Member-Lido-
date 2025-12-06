// File: com.example.lidoapps.utils.IDCardValidator.java (REVISI LENGKAP)

package com.example.lidoapps.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class IDCardValidator {

    private static final String TAG = "IDCardValidator";

    // Asumsi: getDetectorOptions() dan getClientOptions() didefinisikan
    private FaceDetectorOptions getDetectorOptions() {
        return new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build();
    }

    // Hasil validasi custom - Serializable
    public static class ValidationResult implements Serializable {

        public boolean isValid;
        public String errorMessage;
        public String detectedName;
        public String detectedIdNumber; // NIK
        public String detectedPlaceOfBirth; // Tempat Lahir
        public String detectedBirthDateUiFormat; // Tanggal Lahir (dd MMM yyyy)
        public String detectedBirthDateApiFormat; // Tanggal Lahir (yyyy-MM-dd)

        // Constructor untuk GAGAL
        public ValidationResult(boolean isValid, String errorMessage) {
            this.isValid = isValid;
            this.errorMessage = errorMessage;
        }

        // Constructor lengkap untuk hasil SUKSES
        public ValidationResult(boolean isValid, String errorMessage,
                                String name, String nik, String placeOfBirth,
                                String birthDateUi, String birthDateApi,
                                Uri photoUri) {
            this.isValid = isValid;
            this.errorMessage = errorMessage;
            this.detectedName = name;
            this.detectedIdNumber = nik;
            this.detectedPlaceOfBirth = placeOfBirth;
            this.detectedBirthDateUiFormat = birthDateUi;
            this.detectedBirthDateApiFormat = birthDateApi;
        }
    }

    private static final List<String> KTP_KEYWORDS = Arrays.asList(
            "REPUBLIK INDONESIA", "PROVINSI", "KABUPATEN", "KOTA", "NIK",
            "BERLAKU HINGGA", "AGAMA", "STATUS PERKAWINAN", "PEKERJAAN", "KEWARGANEGARAAN");

    public interface ValidationCallback {
        void onValidationResult(ValidationResult result);
    }

    public void validate(Context context, Uri imageUri, ValidationCallback callback) {

        InputImage image;
        try {
            // Inisialisasi InputImage
            image = InputImage.fromFilePath(context, imageUri);
        } catch (IOException e) {
            Log.e(TAG, "Failed to load image from URI.", e);
            callback.onValidationResult(new ValidationResult(false, "Gagal memuat gambar KTP."));
            return;
        }

        // 1. Text Recognition Task
        TextRecognizer textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        Task<Text> textTask = textRecognizer.process(image); // VARIABEL textTask DIDEFINISIKAN DISINI

        // 2. Face Detection Task
        FaceDetector faceDetector = FaceDetection.getClient(getDetectorOptions());
        Task<List<Face>> faceTask = faceDetector.process(image); // VARIABEL faceTask DIDEFINISIKAN DISINI

        // 3. Gabungkan Hasil dan Tentukan Keputusan
        textTask.continueWithTask(textResult -> faceTask)
                .addOnSuccessListener(faces -> {
                    Text recognizedText = textTask.getResult();

                    // Lakukan Penilaian, TERUSKAN imageUri
                    ValidationResult result = performLogic(recognizedText, faces, imageUri);
                    callback.onValidationResult(result);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "OCR atau Face Detection Gagal: " + e.getMessage());
                    callback.onValidationResult(new ValidationResult(false, "Error saat memproses gambar. Coba lagi."));
                });
    }

    /**
     * Logic inti untuk menilai apakah gambar adalah KTP yang sah.
     */
    private ValidationResult performLogic(Text recognizedText, List<Face> detectedFaces, Uri imageUri) {
        String fullText = recognizedText.getText().toUpperCase(Locale.US);

        // --- Process 1: Validasi Teks (OCR) ---
        int ktpMatchCount = 0;
        for (String keyword : KTP_KEYWORDS) {
            if (fullText.contains(keyword)) {
                ktpMatchCount++;
            }
        }

        // Tentukan jenis dokumen: Hanya KTP
        boolean isTextValid = ktpMatchCount >= 2;

        // --- Process 2: Validasi Visual (Face Detect) ---
        boolean isFaceValid = detectedFaces != null && detectedFaces.size() >= 1;

        // --- Decision (Keputusan) ---
        if (isTextValid && isFaceValid) {

            // --- SIMULASI EKSTRAKSI DATA KTP ---
            String name = "NAMA LENGKAP TEREKSTRAK";
            String nik = "3273000000000000";
            String placeOfBirth = "BANDUNG";
            String birthDateUi = "01 Jan 1990";
            String birthDateApi = "1990-01-01";

            return new ValidationResult(true,
                    "Verifikasi Sukses. Data KTP terdeteksi.",
                    name, nik, placeOfBirth, birthDateUi, birthDateApi,
                    imageUri); // Sertakan URI foto

        } else if (!isFaceValid) {
            return new ValidationResult(false, "Verifikasi Gagal: Tidak ada pas foto wajah yang terdeteksi pada dokumen KTP.");
        } else { // !isTextValid
            return new ValidationResult(false, "Verifikasi Gagal: Teks dokumen KTP tidak terdeteksi (Hanya terdeteksi "
                    + ktpMatchCount + " kata kunci). Mohon upload foto KTP yang jelas.");
        }
    }
}