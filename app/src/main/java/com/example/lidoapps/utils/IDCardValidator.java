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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class IDCardValidator {

    private static final String TAG = "IDCardValidator";

    // Hasil validasi custom
    public static class ValidationResult {
        public boolean isValid;
        public String errorMessage;

        public ValidationResult(boolean isValid, String errorMessage) {
            this.isValid = isValid;
            this.errorMessage = errorMessage;
        }
    }

    // Keyword untuk KTP (minimal 2 kata harus ada)
    private static final List<String> KTP_KEYWORDS = Arrays.asList(
            "NIK", "PROVINSI", "KABUPATEN", "KOTA", "GOL. DARAH", "TANGGAL LAHIR"
    );

    // Keyword untuk SIM (minimal 2 kata harus ada)
    private static final List<String> SIM_KEYWORDS = Arrays.asList(
            "SURAT IZIN", "MENGEMUDI", "DRIVING LICENSE", "POLRI", "METRO JAYA"
    );

    // Interface callback untuk hasil asinkron
    public interface ValidationCallback {
        void onValidationResult(ValidationResult result);
    }

    /**
     * Memulai proses validasi dokumen (KTP/SIM) secara asinkron.
     */
    public void validate(Context context, Uri imageUri, ValidationCallback callback) {
        InputImage image;
        try {
            image = InputImage.fromFilePath(context, imageUri);
        } catch (IOException e) {
            Log.e(TAG, "Gagal membuat InputImage dari Uri.", e);
            callback.onValidationResult(new ValidationResult(false, "Gagal memuat gambar."));
            return;
        }

        // 1. Inisialisasi Detektor
        TextRecognizer textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        
        // Opsi Face Detection: High accuracy, hanya mendeteksi wajah tanpa klasifikasi
        FaceDetectorOptions faceOptions = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build();
        FaceDetector faceDetector = FaceDetection.getClient(faceOptions);
        
        // 2. Jalankan Proses Paralel
        Task<Text> textTask = textRecognizer.process(image);
        Task<List<Face>> faceTask = faceDetector.process(image);

        // 3. Gabungkan Hasil dan Tentukan Keputusan
        textTask.continueWithTask(textResult -> faceTask)
                .addOnSuccessListener(faces -> {
                    // Semua Task Sukses, ambil hasil teks dari Task sebelumnya
                    Text recognizedText = textTask.getResult();
                    
                    // Lakukan Penilaian
                    ValidationResult result = performLogic(recognizedText, faces);
                    callback.onValidationResult(result);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "ML Kit processing failed.", e);
                    callback.onValidationResult(new ValidationResult(false, "Gagal memproses gambar oleh ML Kit."));
                });
    }

    /**
     * Logic inti untuk menilai apakah gambar adalah KTP/SIM yang sah.
     */
    private ValidationResult performLogic(Text recognizedText, List<Face> detectedFaces) {
        String fullText = recognizedText.getText().toUpperCase(Locale.US);

        // --- Process 1: Validasi Teks (OCR) ---
        int ktpMatchCount = 0;
        for (String keyword : KTP_KEYWORDS) {
            if (fullText.contains(keyword)) {
                ktpMatchCount++;
            }
        }

        int simMatchCount = 0;
        for (String keyword : SIM_KEYWORDS) {
            if (fullText.contains(keyword)) {
                simMatchCount++;
            }
        }
        
        // Tentukan jenis dokumen (memerlukan minimal 2 kata kunci)
        boolean isKtpValid = ktpMatchCount >= 2;
        boolean isSimValid = simMatchCount >= 2;
        boolean isTextValid = isKtpValid || isSimValid;

        // --- Process 2: Validasi Visual (Face Detect) ---
        boolean isFaceValid = detectedFaces != null && detectedFaces.size() >= 1;

        // --- Decision (Keputusan) ---
        if (isTextValid && isFaceValid) {
            String docType = isKtpValid ? (isSimValid ? "KTP/SIM" : "KTP") : "SIM";
            return new ValidationResult(true, "Verifikasi Sukses. Terdeteksi sebagai dokumen " + docType + ".");
        } else if (!isFaceValid) {
            return new ValidationResult(false, "Verifikasi Gagal: Tidak ada pas foto wajah yang terdeteksi pada dokumen.");
        } else { // !isTextValid
            return new ValidationResult(false, "Verifikasi Gagal: Teks kartu identitas tidak terdeteksi (Hanya terdeteksi " 
                                             + Math.max(ktpMatchCount, simMatchCount) + " kata kunci). Mohon upload foto KTP atau SIM yang jelas.");
        }
    }
}