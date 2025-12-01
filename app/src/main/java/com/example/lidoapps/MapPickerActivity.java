package com.example.lidoapps;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.location.Geocoder; 
import android.location.Address;
import java.io.IOException;
import java.util.Locale;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;


import java.util.List;

import pub.devrel.easypermissions.AppSettingsDialog;
import pub.devrel.easypermissions.EasyPermissions;

public class MapPickerActivity extends AppCompatActivity
        implements EasyPermissions.PermissionCallbacks {

    private MapView mMap;
    private IMapController mapController;
    private Marker centerMarker;

    private FusedLocationProviderClient fusedLocationClient;
    private final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    private Button btnSyncLocation;

    public static final String EXTRA_LATITUDE = "extra_latitude";
    public static final String EXTRA_LONGITUDE = "extra_longitude";
    public static final String EXTRA_ADDRESS = "extra_address";

    private static final String[] LOCATION_PERMS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Context ctx = getApplicationContext();
        Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx));

        setContentView(R.layout.activity_map_picker);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        mMap = findViewById(R.id.map_osm);
        mMap.setTileSource(TileSourceFactory.MAPNIK);
        mMap.setBuiltInZoomControls(true);
        mMap.setMultiTouchControls(true);

        mapController = mMap.getController();
        mapController.setZoom(15.0);

        setupMapAndMarker();

        Button btnSelectLocation = findViewById(R.id.btn_select_location);
        btnSelectLocation.setOnClickListener(v -> {
            if (mMap != null) {
                GeoPoint centerGeoPoint = (GeoPoint) mMap.getMapCenter();

                // KUNCI PERBAIKAN: Dapatkan alamat yang sudah diformat penuh
                String fullAddress = getAddressFromLocation(centerGeoPoint.getLatitude(), centerGeoPoint.getLongitude());

                Intent resultIntent = new Intent();
                resultIntent.putExtra(EXTRA_LATITUDE, centerGeoPoint.getLatitude());
                resultIntent.putExtra(EXTRA_LONGITUDE, centerGeoPoint.getLongitude());

                // Kirim alamat yang sudah diformat penuh
                resultIntent.putExtra(EXTRA_ADDRESS, fullAddress);

                setResult(RESULT_OK, resultIntent);
                finish();
            }
        });

        btnSyncLocation = findViewById(R.id.btn_sync_location);
        btnSyncLocation.setOnClickListener(v -> {
            getDeviceLocation();
            Toast.makeText(this, "Sinkronisasi lokasi sekarang...", Toast.LENGTH_SHORT).show();
        });

        requestLocationPermissions();
    }

    // =========================================================================
    // BARU: FUNGSI REVERSE GEOCODING
    // =========================================================================

    /**
     * Mengkonversi Lat/Lon menjadi string alamat yang diformat
     * (e.g., pare,danupayan,bulu,temanggung,jawa tengah,indonesia (lat:x, lon:y))
     */
    private String getAddressFromLocation(double latitude, double longitude) {
        // Gunakan Locale Indonesia untuk hasil alamat yang lebih relevan
        Geocoder geocoder = new Geocoder(this, new Locale("id", "ID")); 
        
        // String format koordinat yang diminta
        String coordsFormat = String.format(Locale.getDefault(), 
                " (lat:%.5f, lon:%.5f)", latitude, longitude);

        try {
            // Ambil 1 hasil alamat terdekat
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                StringBuilder builder = new StringBuilder();

                // address.getAddressLine(0) biasanya sudah berisi alamat jalan lengkap
                String addressLine = address.getAddressLine(0);
                if (addressLine != null) {
                    builder.append(addressLine);
                } else {
                    // Fallback jika addressLine(0) null: gabungkan baris alamat penting
                    if (address.getFeatureName() != null) builder.append(address.getFeatureName()).append(", "); // Nama lokasi/jalan
                    if (address.getLocality() != null) builder.append(address.getLocality()).append(", "); // Kota/Kecamatan
                    if (address.getAdminArea() != null) builder.append(address.getAdminArea()).append(", "); // Provinsi
                    if (address.getCountryName() != null) builder.append(address.getCountryName()); // Negara
                }
                
                String finalAddress = builder.toString().replaceAll(",\\s*$", ""); // Hapus koma/spasi ekstra di akhir
                
                // Gabungkan alamat dan koordinat sesuai format yang diminta
                return finalAddress + coordsFormat; 
            }
        } catch (IOException e) {
            // Error: Geocoder service unavailable / no network
            Log.e("Geocoder", "Layanan Geocoding gagal: " + e.getMessage());
        }
        
        // Kembalikan hanya koordinat jika Geocoding gagal atau tidak menemukan alamat
        return "Alamat tidak ditemukan" + coordsFormat;
    }
    
    // =========================================================================
    // BARU: FUNGSI UPDATE SNIPPET MARKER
    // =========================================================================
    
    /**
     * Memperbarui snippet marker dengan alamat (tanpa koordinat)
     */
    private void updateMarkerSnippet(GeoPoint geoPoint) {
        // Ambil alamat lengkap yang sudah diformat
        String fullAddressWithCoords = getAddressFromLocation(geoPoint.getLatitude(), geoPoint.getLongitude());
        
        // Ekstrak hanya bagian alamatnya (sebelum tanda buka kurung koordinat)
        String addressOnly;
        int index = fullAddressWithCoords.indexOf(" (lat:");
        if (index != -1) {
            addressOnly = fullAddressWithCoords.substring(0, index);
        } else {
            // Jika format gagal, gunakan alamat penuh sebagai fallback snippet
            addressOnly = fullAddressWithCoords; 
        }
        
        centerMarker.setSnippet(addressOnly);
        mMap.invalidate();
    }
    
    // =========================================================================
    // REVISI: setupMapAndMarker
    // =========================================================================

    private void setupMapAndMarker() {
        GeoPoint defaultPoint = new GeoPoint(-6.200000, 106.816666); // Default Jakarta

        // 1. Tambahkan Marker ke tengah peta (visual)
        centerMarker = new Marker(mMap);
        centerMarker.setPosition(defaultPoint);
        centerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        centerMarker.setTitle("Lokasi Pendaftaran");
        centerMarker.setSnippet("Memuat alamat..."); // Set snippet awal
        mMap.getOverlays().add(centerMarker);
        
        // Panggil Geocoder untuk posisi default
        updateMarkerSnippet(defaultPoint);

        // 2. Listener untuk memperbarui posisi dan info Marker setiap kali peta bergerak
        mMap.setMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                GeoPoint center = (GeoPoint) mMap.getMapCenter();
                centerMarker.setPosition(center);
                // Panggil metode update Geocoding
                updateMarkerSnippet(center);
                mMap.invalidate();
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                return false;
            }
        }, 800L)); // Delayed 800ms agar tidak terlalu sering memanggil Geocoder

        // 3. Setel lokasi awal
        if (EasyPermissions.hasPermissions(this, LOCATION_PERMS)) {
            GpsMyLocationProvider locationProvider = new GpsMyLocationProvider(this);
            MyLocationNewOverlay myLocationOverlay = new MyLocationNewOverlay(locationProvider, mMap);
            myLocationOverlay.enableMyLocation();
            mMap.getOverlays().add(myLocationOverlay);
            getDeviceLocation();
        } else {
            mapController.setCenter(defaultPoint);
        }
        mMap.invalidate();
    }
    
    // ... (getDeviceLocation, onResume, onPause, Permission Handling tetap sama) ...
    // ... (Semua metode di bawah ini tetap sama seperti di kode Anda sebelumnya) ...

    private void getDeviceLocation() {
        try {
            fusedLocationClient.getLastLocation().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    android.location.Location lastKnownLocation = task.getResult();
                    GeoPoint currentGeoPoint = new GeoPoint(lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude());

                    mapController.animateTo(currentGeoPoint);
                    mapController.setZoom(15.0);
                } else {
                    GeoPoint defaultPoint = new GeoPoint(-6.200000, 106.816666);
                    mapController.setCenter(defaultPoint);
                    mapController.setZoom(15.0);
                    Toast.makeText(this, "Gagal mendapatkan lokasi GPS. Menampilkan lokasi default.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (SecurityException e) {
            Log.e("MapPicker", "Error getting location: " + e.getMessage());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mMap != null) {
            mMap.onResume();
            Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mMap != null) {
            mMap.onPause();
            Configuration.getInstance().save(this, PreferenceManager.getDefaultSharedPreferences(this));
        }
    }

    private void requestLocationPermissions() {
        if (!EasyPermissions.hasPermissions(this, LOCATION_PERMS)) {
            EasyPermissions.requestPermissions(
                    this,
                    "Aplikasi ini memerlukan izin lokasi dan penyimpanan (untuk cache peta) untuk menemukan lokasi Anda di peta.",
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
        setupMapAndMarker();
    }

    @Override
    public void onPermissionsDenied(int requestCode, @NonNull List<String> perms) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            new AppSettingsDialog.Builder(this).build().show();
        }
    }
}