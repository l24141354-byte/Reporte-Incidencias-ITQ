package com.example.reporteincidenciasitq;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.example.reporteincidenciasitq.databinding.ActivityMapaIncidenciasBinding;
import com.example.reporteincidenciasitq.models.Incidencia;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.Locale;

public class MapaIncidenciasActivity extends AppCompatActivity {

    private ActivityMapaIncidenciasBinding binding;
    private FirebaseFirestore db;
    private Marker selectionMarker;
    private boolean isPickerMode = false;

    // Fuente de mapa Satelital en alta resolución (Esri World Imagery)
    public static final OnlineTileSourceBase ESRI_SATELLITE = new OnlineTileSourceBase(
            "EsriWorldImagery",
            0, 19, 256, ".jpg",
            new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"}
    ) {
        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl() +
                    MapTileIndex.getZoom(pMapTileIndex) + "/" +
                    MapTileIndex.getY(pMapTileIndex) + "/" +
                    MapTileIndex.getX(pMapTileIndex);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configurar User-Agent personalizado para evitar bloqueos
        Configuration.getInstance().setUserAgentValue("Mozilla/5.0 (Android 14; Mobile) FixITQCampusApp/1.0");
        Configuration.getInstance().load(getApplicationContext(), PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));

        binding = ActivityMapaIncidenciasBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();

        isPickerMode = getIntent().getBooleanExtra("PICKER_MODE", false);

        CampusGeoUtils.applyImmersiveMode(this);

        setupOsmMap();
        setupUIListeners();

        loadIncidenciasOnMap();
    }

    private void setupOsmMap() {
        binding.osmMapView.setTileSource(ESRI_SATELLITE);
        binding.osmMapView.setMultiTouchControls(true);

        // Limitar zoom para mantener el enfoque exclusivo en la zona del ITQ
        binding.osmMapView.setMinZoomLevel(15.0);
        binding.osmMapView.setMaxZoomLevel(19.0);

        IMapController mapController = binding.osmMapView.getController();
        GeoPoint campusCenter = new GeoPoint(CampusGeoUtils.DEFAULT_LATITUDE, CampusGeoUtils.DEFAULT_LONGITUDE);
        mapController.setZoom(17.5);
        mapController.setCenter(campusCenter);

        // Dibujar el perímetro del campus ITQ
        Polygon campusCircle = new Polygon();
        campusCircle.setPoints(Polygon.pointsAsCircle(campusCenter, CampusGeoUtils.getCampusRadiusMeters()));
        campusCircle.getFillPaint().setColor(Color.parseColor("#15003366"));
        campusCircle.getOutlinePaint().setColor(Color.parseColor("#40003366"));
        campusCircle.getOutlinePaint().setStrokeWidth(3f);
        binding.osmMapView.getOverlays().add(campusCircle);

        // Permitir tocar en cualquier punto del mapa para seleccionar/confirmar coordenadas GPS
        MapEventsOverlay mapEventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                updateSelectionMarker(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                updateSelectionMarker(p);
                return true;
            }
        });
        binding.osmMapView.getOverlays().add(mapEventsOverlay);
    }

    private void updateSelectionMarker(GeoPoint point) {
        if (selectionMarker == null) {
            selectionMarker = new Marker(binding.osmMapView);
            selectionMarker.setTitle("Ubicación Seleccionada");
            selectionMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            binding.osmMapView.getOverlays().add(selectionMarker);
        }

        selectionMarker.setPosition(point);
        binding.osmMapView.invalidate();

        double lat = point.getLatitude();
        double lng = point.getLongitude();
        float distance = CampusGeoUtils.distanceToCampusCenterMeters(lat, lng);
        boolean isInside = CampusGeoUtils.isInsideCampus(lat, lng);

        binding.tvPreviewTitulo.setText(isPickerMode ? "Confirmar Ubicación GPS" : "Punto Seleccionado");
        binding.tvPreviewEdificio.setText(String.format(Locale.getDefault(), "Lat: %.5f, Lng: %.5f (%.0fm de ITQ)", lat, lng, distance));
        binding.tvPreviewEstatus.setText(isInside ? "DENTRO ITQ" : "FUERA ITQ");
        binding.tvPreviewEstatus.setBackgroundColor(isInside ? Color.parseColor("#388E3C") : Color.parseColor("#D32F2F"));

        binding.btnVerDetalle.setVisibility(View.GONE);
        binding.btnConfirmSelection.setVisibility(View.VISIBLE);
        binding.btnClearSelection.setVisibility(View.VISIBLE);

        binding.btnConfirmSelection.setOnClickListener(v -> {
            Intent resultIntent = new Intent();
            resultIntent.putExtra("EXTRA_LATITUDE", lat);
            resultIntent.putExtra("EXTRA_LONGITUDE", lng);
            setResult(RESULT_OK, resultIntent);
            Toast.makeText(this, "Ubicación confirmada", Toast.LENGTH_SHORT).show();
            finish();
        });

        binding.btnClearSelection.setOnClickListener(v -> {
            if (selectionMarker != null) {
                binding.osmMapView.getOverlays().remove(selectionMarker);
                selectionMarker = null;
                binding.osmMapView.invalidate();
            }
            binding.cardIncidenciaPreview.setVisibility(View.GONE);
            Toast.makeText(this, "Punto desmarcado", Toast.LENGTH_SHORT).show();
        });

        binding.cardIncidenciaPreview.setVisibility(View.VISIBLE);
    }

    private void setupUIListeners() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.fabRecenter.setOnClickListener(v -> {
            IMapController mapController = binding.osmMapView.getController();
            GeoPoint campusCenter = new GeoPoint(CampusGeoUtils.DEFAULT_LATITUDE, CampusGeoUtils.DEFAULT_LONGITUDE);
            mapController.animateTo(campusCenter, 17.5, 800L);
        });
    }

    private void loadIncidenciasOnMap() {
        db.collection("incidencias").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int totalIncidencias = 0;

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Incidencia incidencia = doc.toObject(Incidencia.class);
                        if (incidencia != null && incidencia.getUbicacion() != null) {
                            if (incidencia.getId() == null) {
                                incidencia.setId(doc.getId());
                            }

                            com.google.firebase.firestore.GeoPoint geoPoint = incidencia.getUbicacion();
                            GeoPoint osmPoint = new GeoPoint(geoPoint.getLatitude(), geoPoint.getLongitude());

                            Marker marker = new Marker(binding.osmMapView);
                            marker.setPosition(osmPoint);
                            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                            marker.setTitle(incidencia.getTitulo());
                            marker.setSnippet(incidencia.getEdificio());

                            String estatus = incidencia.getEstatus() != null ? incidencia.getEstatus() : Incidencia.ESTATUS_PENDIENTE;
                            int markerColor;
                            int iconResId;

                            if (Incidencia.ESTATUS_EN_PROCESO.equalsIgnoreCase(estatus)) {
                                markerColor = Color.parseColor("#FFC107"); // Amarillo para en proceso
                                iconResId = R.drawable.ic_status_in_progress; // Reloj / Proceso ⏳
                            } else if (Incidencia.ESTATUS_RESUELTO.equalsIgnoreCase(estatus)) {
                                markerColor = Color.parseColor("#388E3C"); // Verde para terminada / realizada
                                iconResId = R.drawable.ic_status_resolved; // Manita Like 👍
                            } else {
                                markerColor = Color.parseColor("#D32F2F"); // Rojo para pendiente
                                iconResId = R.drawable.ic_status_pending; // Manita Dislike 👎
                            }

                            try {
                                Drawable customPinIcon = createCustomStatusIcon(markerColor, iconResId);
                                marker.setIcon(customPinIcon);
                            } catch (Exception ignored) {
                            }

                            marker.setOnMarkerClickListener((m, mapView) -> {
                                showPreviewCardForIncidencia(incidencia);
                                return true;
                            });

                            binding.osmMapView.getOverlays().add(marker);
                            totalIncidencias++;
                        }
                    }

                    binding.osmMapView.invalidate();
                    String countText = totalIncidencias + " incidencias geolocalizadas";
                    binding.tvMapCount.setText(countText);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MapaIncidenciasActivity.this, "Error al cargar mapa: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                    binding.tvMapCount.setText("Error al cargar datos");
                });
    }

    private Drawable createCustomStatusIcon(int statusColor, int iconResId) {
        int width = 72;
        int height = 96;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint pinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pinPaint.setColor(statusColor);
        pinPaint.setStyle(Paint.Style.FILL);

        float centerX = width / 2f;
        float radius = width / 2f - 4f;

        Path pinPath = new Path();
        pinPath.addCircle(centerX, radius + 4f, radius, Path.Direction.CW);
        pinPath.moveTo(centerX - radius + 8f, radius + 10f);
        pinPath.lineTo(centerX, height - 2f);
        pinPath.lineTo(centerX + radius - 8f, radius + 10f);
        pinPath.close();

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(4f);

        canvas.drawPath(pinPath, pinPaint);
        canvas.drawPath(pinPath, strokePaint);

        Drawable innerIcon = ContextCompat.getDrawable(this, iconResId);
        if (innerIcon != null) {
            Drawable mutableIcon = innerIcon.mutate();
            DrawableCompat.setTint(mutableIcon, Color.WHITE);
            int iconPadding = 16;
            mutableIcon.setBounds(iconPadding, iconPadding + 4, width - iconPadding, width - iconPadding + 4);
            mutableIcon.draw(canvas);
        }

        return new BitmapDrawable(getResources(), bitmap);
    }

    private void showPreviewCardForIncidencia(Incidencia incidencia) {
        binding.tvPreviewTitulo.setText(incidencia.getTitulo() != null ? incidencia.getTitulo() : "Sin Título");
        binding.tvPreviewEdificio.setText("Edificio/Área: " + (incidencia.getEdificio() != null ? incidencia.getEdificio() : "General"));

        String estatus = incidencia.getEstatus() != null ? incidencia.getEstatus() : Incidencia.ESTATUS_PENDIENTE;
        binding.tvPreviewEstatus.setText(estatus.toUpperCase());

        switch (estatus) {
            case Incidencia.ESTATUS_EN_PROCESO:
                binding.tvPreviewEstatus.setBackgroundColor(Color.parseColor("#FFC107"));
                binding.tvPreviewEstatus.setTextColor(Color.parseColor("#000000"));
                break;
            case Incidencia.ESTATUS_RESUELTO:
                binding.tvPreviewEstatus.setBackgroundColor(Color.parseColor("#388E3C"));
                binding.tvPreviewEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
            case Incidencia.ESTATUS_PENDIENTE:
            default:
                binding.tvPreviewEstatus.setBackgroundColor(Color.parseColor("#D32F2F"));
                binding.tvPreviewEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
        }

        binding.btnConfirmSelection.setVisibility(View.GONE);
        binding.btnClearSelection.setVisibility(View.GONE);
        binding.btnVerDetalle.setVisibility(View.VISIBLE);

        binding.btnVerDetalle.setOnClickListener(v -> {
            Intent intent = new Intent(MapaIncidenciasActivity.this, DetalleIncidenciaActivity.class);
            intent.putExtra("INCIDENCIA_ID", incidencia.getId());
            startActivity(intent);
        });

        binding.cardIncidenciaPreview.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null && binding.osmMapView != null) {
            binding.osmMapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (binding != null && binding.osmMapView != null) {
            binding.osmMapView.onPause();
        }
    }
}
