package com.example.reporteincidenciasitq;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.reporteincidenciasitq.adapters.PhotosAdapter;
import com.example.reporteincidenciasitq.databinding.ActivityNuevaIncidenciaBinding;
import com.example.reporteincidenciasitq.models.Incidencia;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class NuevaIncidenciaActivity extends AppCompatActivity {

    private ActivityNuevaIncidenciaBinding binding;
    private FusedLocationProviderClient fusedLocationClient;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private final List<Uri> photoUris = new ArrayList<>();
    private PhotosAdapter photosAdapter;
    private Uri currentCameraPhotoUri;

    private Location currentLocation;
    private boolean isInsideCampus = false;

    // ActivityResult Launchers
    private ActivityResultLauncher<Intent> takePictureResultLauncher;
    private ActivityResultLauncher<String> getContentLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<Intent> mapPickerLauncher;
    private File currentPhotoFile;

    private static final String[] EDIFICIOS = {
            "Edificio A",
            "Edificio B",
            "Edificio C",
            "Edificio D",
            "Edificio E",
            "Edificio F",
            "Edificio G",
            "Edificio H",
            "Edificio I",
            "Edificio J",
            "Edificio K",
            "Edificio X",
            "Lab. Cómputo",
            "Lab. Electrónica",
            "Lab. Industrial",
            "Lab. Eléctrica",
            "Lab. Mecánica",
            "Lab. Redes",
            "Lab. Química",
            "Lab. Física",
            "Biblioteca",
            "Cubículos profesores",
            "Servicios escolares",
            "Dirección",
            "Alberca",
            "Cafetería",
            "Entrada tecnológico",
            "Entrada escobedo",
            "Entrada universidad",
            "Estacionamiento docentes universidad",
            "Estacionamiento docentes tecnológico",
            "Estacionamiento docente Escobedo",
            "Estacionamiento alumnos tecnológico",
            "Estacionamiento alumnos universidad"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNuevaIncidenciaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        CampusGeoUtils.applyImmersiveMode(this);

        setupDropdown();
        setupRecyclerView();
        setupLaunchers();

        binding.btnCamera.setOnClickListener(v -> openCamera());
        binding.btnGallery.setOnClickListener(v -> openGallery());
        binding.btnGetLocation.setOnClickListener(v -> checkLocationPermissionsAndFetch());
        binding.btnSelectOnMap.setOnClickListener(v -> {
            Intent intent = new Intent(NuevaIncidenciaActivity.this, MapaIncidenciasActivity.class);
            intent.putExtra("PICKER_MODE", true);
            mapPickerLauncher.launch(intent);
        });
        binding.btnSave.setOnClickListener(v -> performSaveIncidencia());

        // Solicitar ubicación al abrir la pantalla
        checkLocationPermissionsAndFetch();
    }

    private void setupDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, EDIFICIOS);
        binding.actEdificio.setAdapter(adapter);
    }

    private void setupRecyclerView() {
        photosAdapter = new PhotosAdapter(photoUris, position -> {
            photoUris.remove(position);
            photosAdapter.notifyItemRemoved(position);
            photosAdapter.notifyItemRangeChanged(position, photoUris.size());
        });
        binding.rvPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvPhotos.setAdapter(photosAdapter);
    }

    private void setupLaunchers() {
        // Tomar Foto con Cámara (StartActivityForResult con ACTION_IMAGE_CAPTURE)
        takePictureResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        if (currentPhotoFile != null && currentPhotoFile.exists() && currentPhotoFile.length() > 0) {
                            if (currentCameraPhotoUri != null) {
                                photoUris.add(currentCameraPhotoUri);
                                photosAdapter.notifyItemInserted(photoUris.size() - 1);
                                Toast.makeText(this, "¡Fotografía agregada con éxito!", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(this, "No se pudo guardar la fotografía en el dispositivo", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        // Elegir de Galería (GetContent contract)
        getContentLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        photoUris.add(uri);
                        photosAdapter.notifyItemInserted(photoUris.size() - 1);
                    }
                }
        );

        // Permisos de ubicación
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                        fetchCurrentLocation();
                    } else {
                        binding.tvLocationStatus.setText("❌ Permiso de ubicación denegado");
                        binding.tvLocationStatus.setTextColor(getColor(android.R.color.holo_red_dark));
                    }
                }
        );

        // Permiso de cámara
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        launchCamera();
                    } else {
                        Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Picker de mapa OSMDroid
        mapPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        double lat = result.getData().getDoubleExtra("EXTRA_LATITUDE", 0.0);
                        double lng = result.getData().getDoubleExtra("EXTRA_LONGITUDE", 0.0);
                        if (lat != 0.0 && lng != 0.0) {
                            Location location = new Location("OSMDroidMapPicker");
                            location.setLatitude(lat);
                            location.setLongitude(lng);
                            updateLocationUI(location);
                        }
                    }
                }
        );
    }

    private void openCamera() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            currentPhotoFile = createImageFile();
            currentCameraPhotoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    currentPhotoFile
            );

            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, currentCameraPhotoUri);

            // Conceder permisos de escritura temporal a la app de cámara del sistema
            List<android.content.pm.ResolveInfo> resolvedIntentActivities = getPackageManager().queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            for (android.content.pm.ResolveInfo resolvedIntentInfo : resolvedIntentActivities) {
                String packageName = resolvedIntentInfo.activityInfo.packageName;
                grantUriPermission(packageName, currentCameraPhotoUri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);

            takePictureResultLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Error al iniciar cámara: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void openGallery() {
        getContentLauncher.launch("image/*");
    }

    private void checkLocationPermissionsAndFetch() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchCurrentLocation() {
        binding.tvLocationStatus.setText("Obteniendo ubicación GPS...");
        binding.tvLocationStatus.setTextColor(getColor(android.R.color.tab_indicator_text));

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        updateLocationUI(location);
                    } else {
                        // Fallback a última ubicación conocida
                        fusedLocationClient.getLastLocation().addOnSuccessListener(this, lastLoc -> {
                            if (lastLoc != null) {
                                updateLocationUI(lastLoc);
                            } else {
                                binding.tvLocationStatus.setText("⚠️ No se pudo obtener la posición GPS");
                                binding.tvLocationStatus.setTextColor(getColor(android.R.color.holo_orange_dark));
                            }
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    binding.tvLocationStatus.setText("Error GPS: " + e.getLocalizedMessage());
                });
    }

    private void updateLocationUI(@NonNull Location location) {
        this.currentLocation = location;
        double lat = location.getLatitude();
        double lng = location.getLongitude();

        isInsideCampus = CampusGeoUtils.isInsideCampus(lat, lng);
        float distance = CampusGeoUtils.distanceToCampusCenterMeters(lat, lng);

        binding.tvCoordinates.setText(String.format(Locale.getDefault(), "Lat: %.5f, Lng: %.5f (%.0fm del centro ITQ)", lat, lng, distance));

        if (isInsideCampus) {
            binding.tvLocationStatus.setText("🟢 Ubicación validada: Dentro del Campus ITQ");
            binding.tvLocationStatus.setTextColor(getColor(android.R.color.holo_green_dark));
        } else {
            binding.tvLocationStatus.setText("🔴 Ubicación fuera del perímetro del Campus ITQ");
            binding.tvLocationStatus.setTextColor(getColor(android.R.color.holo_red_dark));
        }
    }

    private void performSaveIncidencia() {
        String titulo = binding.etTitulo.getText() != null ? binding.etTitulo.getText().toString().trim() : "";
        String edificio = binding.actEdificio.getText() != null ? binding.actEdificio.getText().toString().trim() : "";
        String descripcion = binding.etDescripcion.getText() != null ? binding.etDescripcion.getText().toString().trim() : "";

        binding.tilTitulo.setError(null);
        binding.tilEdificio.setError(null);
        binding.tilDescripcion.setError(null);

        if (TextUtils.isEmpty(titulo)) {
            binding.tilTitulo.setError("Ingresa un título para la incidencia");
            binding.etTitulo.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(edificio)) {
            binding.tilEdificio.setError("Selecciona un edificio o área");
            binding.actEdificio.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(descripcion)) {
            binding.tilDescripcion.setError("Ingresa una descripción detallada");
            binding.etDescripcion.requestFocus();
            return;
        }

        if (currentLocation == null) {
            Toast.makeText(this, "Se requiere obtener la ubicación GPS antes de guardar", Toast.LENGTH_LONG).show();
            checkLocationPermissionsAndFetch();
            return;
        }

        if (!isInsideCampus) {
            Toast.makeText(this, "Debes estar dentro del campus ITQ para registrar una incidencia", Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Usuario no autenticado", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setLoading(true);

        String incidenciaId = UUID.randomUUID().toString();
        String userId = user.getUid();
        String userDisplayName = user.getDisplayName() != null && !user.getDisplayName().isEmpty() ?
                user.getDisplayName() : user.getEmail();

        if (photoUris.isEmpty()) {
            saveDocumentToFirestore(incidenciaId, titulo, edificio, descripcion, new ArrayList<>(), userId, userDisplayName);
        } else {
            uploadPhotosToCloudinary(incidenciaId, titulo, edificio, descripcion, userId, userDisplayName);
        }
    }

    private void uploadPhotosToCloudinary(String incidenciaId, String titulo, String edificio,
                                          String descripcion, String userId, String userDisplayName) {
        List<String> uploadedUrls = new ArrayList<>();
        AtomicInteger count = new AtomicInteger(0);
        int totalPhotos = photoUris.size();
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();

        for (int i = 0; i < totalPhotos; i++) {
            Uri uri = photoUris.get(i);
            int index = i;

            executor.execute(() -> {
                try {
                    byte[] data = uriToBytes(uri);
                    if (data == null) {
                        runOnUiThread(() -> {
                            setLoading(false);
                            Toast.makeText(NuevaIncidenciaActivity.this, "Error leyendo foto #" + (index + 1), Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }

                    String base64Image = "data:image/jpeg;base64," + android.util.Base64.encodeToString(data, android.util.Base64.NO_WRAP);

                    java.net.URL url = new java.net.URL("https://api.cloudinary.com/v1_1/q04nghvm/image/upload");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                    String postData = "upload_preset=fixitq_fotos&file=" + java.net.URLEncoder.encode(base64Image, "UTF-8");
                    try (java.io.OutputStream os = conn.getOutputStream()) {
                        os.write(postData.getBytes("UTF-8"));
                        os.flush();
                    }

                    int responseCode = conn.getResponseCode();
                    if (responseCode == java.net.HttpURLConnection.HTTP_OK) {
                        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getInputStream(), "utf-8"))) {
                            StringBuilder response = new StringBuilder();
                            String responseLine;
                            while ((responseLine = br.readLine()) != null) {
                                response.append(responseLine.trim());
                            }

                            String jsonStr = response.toString();
                            String secureUrl = extractSecureUrl(jsonStr);

                            if (secureUrl != null) {
                                uploadedUrls.add(secureUrl);
                            }

                            if (count.incrementAndGet() == totalPhotos) {
                                runOnUiThread(() -> saveDocumentToFirestore(incidenciaId, titulo, edificio, descripcion, uploadedUrls, userId, userDisplayName));
                            }
                        }
                    } else {
                        runOnUiThread(() -> {
                            setLoading(false);
                            Toast.makeText(NuevaIncidenciaActivity.this, "Error subiendo a Cloudinary (Código " + responseCode + ")", Toast.LENGTH_LONG).show();
                        });
                    }
                } catch (Exception e) {
                    android.util.Log.e("Cloudinary", "Exception uploading photo", e);
                    runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(NuevaIncidenciaActivity.this, "Error Cloudinary: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                    });
                }
            });
        }
    }

    private String extractSecureUrl(String json) {
        try {
            String key = "\"secure_url\":\"";
            int startIndex = json.indexOf(key);
            if (startIndex != -1) {
                startIndex += key.length();
                int endIndex = json.indexOf("\"", startIndex);
                if (endIndex != -1) {
                    return json.substring(startIndex, endIndex).replace("\\/", "/");
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private byte[] uriToBytes(Uri uri) {
        try (java.io.InputStream inputStream = getContentResolver().openInputStream(uri);
             java.io.ByteArrayOutputStream byteBuffer = new java.io.ByteArrayOutputStream()) {
            if (inputStream == null) return null;
            int bufferSize = 1024;
            byte[] buffer = new byte[bufferSize];
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                byteBuffer.write(buffer, 0, len);
            }
            return byteBuffer.toByteArray();
        } catch (Exception e) {
            android.util.Log.e("NuevaIncidenciaActivity", "Error convirtiendo URI a bytes", e);
            return null;
        }
    }

    private void saveDocumentToFirestore(String incidenciaId, String titulo, String edificio,
                                        String descripcion, List<String> fotosUrls,
                                        String userId, String userDisplayName) {
        GeoPoint geoPoint = new GeoPoint(currentLocation.getLatitude(), currentLocation.getLongitude());

        Incidencia incidencia = new Incidencia(
                incidenciaId,
                titulo,
                descripcion,
                edificio,
                geoPoint,
                fotosUrls,
                userId,
                userDisplayName
        );
        incidencia.setTimestamp(new Date());

        db.collection("incidencias").document(incidenciaId)
                .set(incidencia)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(NuevaIncidenciaActivity.this, "¡Incidencia reportada con éxito!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(NuevaIncidenciaActivity.this, "Error al guardar incidencia: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!isLoading);
        binding.btnCamera.setEnabled(!isLoading);
        binding.btnGallery.setEnabled(!isLoading);
        binding.btnGetLocation.setEnabled(!isLoading);
        binding.etTitulo.setEnabled(!isLoading);
        binding.actEdificio.setEnabled(!isLoading);
        binding.etDescripcion.setEnabled(!isLoading);
    }
}
