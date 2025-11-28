package com.example.lidoapps;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

import pub.devrel.easypermissions.AppSettingsDialog;
import pub.devrel.easypermissions.EasyPermissions;

public class MapPickerActivity extends AppCompatActivity 
        implements OnMapReadyCallback, EasyPermissions.PermissionCallbacks {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private final int LOCATION_PERMISSION_REQUEST_CODE = 100;
    
    // Konstanta untuk mengembalikan data
    public static final String EXTRA_LATITUDE = "extra_latitude";
    public static final String EXTRA_LONGITUDE = "extra_longitude";
    
    // Izin yang diperlukan
    private static final String[] LOCATION_PERMS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker); // Layout akan dibuat di bawah
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Inisialisasi Google Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        Button btnSelectLocation = findViewById(R.id.btn_select_location);
        btnSelectLocation.setOnClickListener(v -> {
            if (mMap != null) {
                // Ambil koordinat di tengah layar (target kamera)
                LatLng centerLatLng = mMap.getCameraPosition().target;
                
                // Kirim hasil kembali ke RegistrationActivity
                Intent resultIntent = new Intent();
                resultIntent.putExtra(EXTRA_LATITUDE, centerLatLng.latitude);
                resultIntent.putExtra(EXTRA_LONGITUDE, centerLatLng.longitude);
                setResult(RESULT_OK, resultIntent);
                finish();
            }
        });

        requestLocationPermissions();
    }
    
    // ================= MAP HANDLING ==================

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        // Marker statis di tengah, menandakan lokasi yang akan dipilih
        mMap.addMarker(new MarkerOptions()
                .position(new LatLng(0, 0)) // Posisi awal tidak penting
                .title("Lokasi Pendaftaran"));
        
        // Pindahkan marker ke pusat kamera setiap kali peta bergerak
        mMap.setOnCameraIdleListener(() -> {
            LatLng centerLatLng = mMap.getCameraPosition().target;
            mMap.clear();
            mMap.addMarker(new MarkerOptions()
                    .position(centerLatLng)
                    .title("Lokasi Anda")
                    .snippet("Lat: " + String.format("%.5f", centerLatLng.latitude)));
        });

        // Setel lokasi awal ke posisi pengguna saat ini jika diizinkan
        try {
            if (EasyPermissions.hasPermissions(this, LOCATION_PERMS)) {
                mMap.setMyLocationEnabled(true);
                getDeviceLocation();
            } else {
                // Lokasi default (Misalnya Jakarta) jika izin ditolak
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(-6.200000, 106.816666), 15f)); 
            }
        } catch (SecurityException e) {
            Log.e("MapPicker", "Security Exception: " + e.getMessage());
        }
    }
    
    private void getDeviceLocation() {
        try {
            fusedLocationClient.getLastLocation().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    android.location.Location lastKnownLocation = task.getResult();
                    LatLng currentLatLng = new LatLng(lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude());
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
                } else {
                    // Jika gagal, pindah ke lokasi default
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(-6.200000, 106.816666), 15f)); 
                }
            });
        } catch (SecurityException e) {
            Log.e("MapPicker", "Error getting location: " + e.getMessage());
        }
    }

    // ================= PERMISSION HANDLING (EasyPermissions) ==================

    private void requestLocationPermissions() {
        if (!EasyPermissions.hasPermissions(this, LOCATION_PERMS)) {
            EasyPermissions.requestPermissions(
                    this,
                    "Aplikasi ini memerlukan izin lokasi untuk menemukan lokasi Anda di peta.",
                    LOCATION_PERMISSION_REQUEST_CODE,
                    LOCATION_PERMS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this);
    }

    @Override
    public void onPermissionsGranted(int requestCode, @NonNull List<String> perms) {
        if (mMap != null) {
            try {
                mMap.setMyLocationEnabled(true);
                getDeviceLocation();
            } catch (SecurityException e) {
                Log.e("MapPicker", "Permission granted but error setting location: " + e.getMessage());
            }
        }
    }

    @Override
    public void onPermissionsDenied(int requestCode, @NonNull List<String> perms) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            new AppSettingsDialog.Builder(this).build().show();
        }
    }
}