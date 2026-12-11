package com.example.reporteincidenciasitq;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.reporteincidenciasitq.adapters.PhotosAdapter;
import com.example.reporteincidenciasitq.databinding.ActivityDetalleIncidenciaBinding;
import com.example.reporteincidenciasitq.models.Incidencia;
import com.example.reporteincidenciasitq.models.Usuario;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DetalleIncidenciaActivity extends AppCompatActivity {

    private ActivityDetalleIncidenciaBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String incidenciaId;
    private Incidencia currentIncidencia;
    private boolean isAdminUser = false;

    private static final String[] ESTATUS_OPTIONS = {
            Incidencia.ESTATUS_PENDIENTE,
            Incidencia.ESTATUS_EN_PROCESO,
            Incidencia.ESTATUS_RESUELTO
    };

    private static final String[] PRIORIDAD_OPTIONS = {
            Incidencia.PRIORIDAD_BAJA,
            Incidencia.PRIORIDAD_MEDIA,
            Incidencia.PRIORIDAD_ALTA,
            Incidencia.PRIORIDAD_URGENTE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetalleIncidenciaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        CampusGeoUtils.applyImmersiveMode(this);

        incidenciaId = getIntent().getStringExtra("INCIDENCIA_ID");
        if (TextUtils.isEmpty(incidenciaId)) {
            Toast.makeText(this, "Error: Incidencia no especificada", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupDropdowns();
        checkUserRoleAndLoadData();

        binding.btnUpdateStatus.setOnClickListener(v -> updateIncidenciaStatus());
    }

    private void setupDropdowns() {
        ArrayAdapter<String> adapterEstatus = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, ESTATUS_OPTIONS);
        binding.actEstatus.setAdapter(adapterEstatus);

        ArrayAdapter<String> adapterPrioridad = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, PRIORIDAD_OPTIONS);
        binding.actPrioridad.setAdapter(adapterPrioridad);
    }

    private void checkUserRoleAndLoadData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            db.collection("usuarios").document(user.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            Usuario u = snapshot.toObject(Usuario.class);
                            if (u != null && u.isAdmin()) {
                                isAdminUser = true;
                                binding.cardAdminPanel.setVisibility(View.VISIBLE);
                            }
                        }
                        loadIncidenciaDetails();
                    })
                    .addOnFailureListener(e -> loadIncidenciaDetails());
        } else {
            loadIncidenciaDetails();
        }
    }

    private void loadIncidenciaDetails() {
        setLoading(true);
        db.collection("incidencias").document(incidenciaId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    setLoading(false);
                    if (documentSnapshot.exists()) {
                        currentIncidencia = documentSnapshot.toObject(Incidencia.class);
                        if (currentIncidencia != null) {
                            renderIncidencia(currentIncidencia);
                        }
                    } else {
                        Toast.makeText(DetalleIncidenciaActivity.this, "Incidencia no encontrada", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(DetalleIncidenciaActivity.this, "Error: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void renderIncidencia(Incidencia incidencia) {
        binding.tvTitulo.setText(incidencia.getTitulo() != null ? incidencia.getTitulo() : "Sin Título");
        binding.tvEdificio.setText("Edificio / Área: " + (incidencia.getEdificio() != null ? incidencia.getEdificio() : "N/A"));
        binding.tvDescripcion.setText(incidencia.getDescripcion() != null ? incidencia.getDescripcion() : "Sin descripción.");

        String reportero = incidencia.getUsuario_nombre() != null ? incidencia.getUsuario_nombre() : "Anónimo";
        String fechaStr = incidencia.getTimestamp() != null ?
                new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(incidencia.getTimestamp()) : "Reciente";
        binding.tvInfoMeta.setText("Reportado por: " + reportero + " | Fecha: " + fechaStr);

        String estatus = incidencia.getEstatus() != null ? incidencia.getEstatus() : Incidencia.ESTATUS_PENDIENTE;
        binding.tvEstatus.setText(estatus.toUpperCase());
        updateEstatusBadgeColor(estatus);

        String prioridad = incidencia.getPrioridad() != null ? incidencia.getPrioridad() : Incidencia.PRIORIDAD_MEDIA;
        binding.tvPrioridad.setText("Prioridad: " + prioridad);

        // Pre-llenar campos admin
        binding.actEstatus.setText(estatus, false);
        binding.actPrioridad.setText(prioridad, false);
        if (incidencia.getNotas_mantenimiento() != null) {
            binding.etNotasMantenimiento.setText(incidencia.getNotas_mantenimiento());
        }

        // Mostrar comentarios / avances del administrador a todos los usuarios (alumnos, profesores y admins)
        if (incidencia.getNotas_mantenimiento() != null && !incidencia.getNotas_mantenimiento().trim().isEmpty()) {
            binding.cardNotasMantenimiento.setVisibility(View.VISIBLE);
            binding.tvNotasMantenimiento.setText(incidencia.getNotas_mantenimiento().trim());
        } else {
            binding.cardNotasMantenimiento.setVisibility(View.GONE);
        }

        // Cargar fotos de evidencia
        if (incidencia.getFotos() != null && !incidencia.getFotos().isEmpty()) {
            binding.cardFotos.setVisibility(View.VISIBLE);
            List<Uri> uriList = new ArrayList<>();
            for (String url : incidencia.getFotos()) {
                uriList.add(Uri.parse(url));
            }
            PhotosAdapter adapter = new PhotosAdapter(uriList, null);
            adapter.setOnPhotoClickListener((uri, position) -> showFullImageDialog(uri));
            binding.rvFotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            binding.rvFotos.setAdapter(adapter);
        } else {
            binding.cardFotos.setVisibility(View.GONE);
        }
    }

    private void updateEstatusBadgeColor(String estatus) {
        switch (estatus) {
            case Incidencia.ESTATUS_EN_PROCESO:
                binding.tvEstatus.setBackgroundColor(Color.parseColor("#FFC107"));
                binding.tvEstatus.setTextColor(Color.parseColor("#000000"));
                break;
            case Incidencia.ESTATUS_RESUELTO:
                binding.tvEstatus.setBackgroundColor(Color.parseColor("#388E3C"));
                binding.tvEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
            case Incidencia.ESTATUS_PENDIENTE:
            default:
                binding.tvEstatus.setBackgroundColor(Color.parseColor("#D32F2F"));
                binding.tvEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
        }
    }

    private void updateIncidenciaStatus() {
        if (currentIncidencia == null) return;

        String nuevoEstatus = binding.actEstatus.getText().toString();
        String nuevaPrioridad = binding.actPrioridad.getText().toString();
        String notas = binding.etNotasMantenimiento.getText() != null ? binding.etNotasMantenimiento.getText().toString().trim() : "";

        setLoading(true);

        db.collection("incidencias").document(incidenciaId)
                .update(
                        "estatus", nuevoEstatus,
                        "prioridad", nuevaPrioridad,
                        "notas_mantenimiento", notas
                )
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(DetalleIncidenciaActivity.this, "¡Incidencia actualizada correctamente!", Toast.LENGTH_SHORT).show();
                    loadIncidenciaDetails();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(DetalleIncidenciaActivity.this, "Error al actualizar: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnUpdateStatus.setEnabled(!isLoading);
    }

    private void showFullImageDialog(Uri photoUri) {
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_full_image);

        ImageView imgFull = dialog.findViewById(R.id.imgFull);
        com.google.android.material.button.MaterialButton btnClose = dialog.findViewById(R.id.btnClose);

        Glide.with(this)
                .load(photoUri)
                .into(imgFull);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        imgFull.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
