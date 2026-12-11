package com.example.reporteincidenciasitq;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.reporteincidenciasitq.adapters.IncidenciaAdapter;
import com.example.reporteincidenciasitq.databinding.ActivityMainBinding;
import com.example.reporteincidenciasitq.models.Incidencia;
import com.example.reporteincidenciasitq.models.Usuario;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private Usuario currentUserProfile;
    private ListenerRegistration incidenciasListener;

    private final List<Incidencia> incidenciaList = new ArrayList<>();
    private IncidenciaAdapter adapter;
    private String selectedEstatusFilter = "Todas";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Aplicar modo inmersivo
        CampusGeoUtils.applyImmersiveMode(this);

        setupListeners();
        setupRecyclerView();

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            redirectToLogin();
            return;
        }

        loadUserProfile(user.getUid());
    }

    private void setupListeners() {
        binding.btnLogout.setOnClickListener(v -> performLogout());
        setupThemeToggle();

        binding.fabNewIncidencia.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, NuevaIncidenciaActivity.class));
        });

        binding.btnOpenMap.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, MapaIncidenciasActivity.class));
        });

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);

            if (checkedId == R.id.chipAll) {
                selectedEstatusFilter = "Todas";
            } else if (checkedId == R.id.chipPendientes) {
                selectedEstatusFilter = Incidencia.ESTATUS_PENDIENTE;
            } else if (checkedId == R.id.chipEnProceso) {
                selectedEstatusFilter = Incidencia.ESTATUS_EN_PROCESO;
            } else if (checkedId == R.id.chipResueltas) {
                selectedEstatusFilter = Incidencia.ESTATUS_RESUELTO;
            }

            if (currentUserProfile != null) {
                listenToIncidencias();
            }
        });
    }

    private void setupRecyclerView() {
        adapter = new IncidenciaAdapter(incidenciaList, new IncidenciaAdapter.OnIncidenciaClickListener() {
            @Override
            public void onIncidenciaClick(Incidencia incidencia) {
                Intent intent = new Intent(MainActivity.this, DetalleIncidenciaActivity.class);
                intent.putExtra("INCIDENCIA_ID", incidencia.getId());
                startActivity(intent);
            }

            @Override
            public void onIncidenciaLongClick(Incidencia incidencia) {
                if (currentUserProfile != null && currentUserProfile.isAdmin()) {
                    new android.app.AlertDialog.Builder(MainActivity.this)
                            .setTitle("Eliminar Incidencia")
                            .setMessage("¿Estás seguro de que deseas eliminar la incidencia \"" + incidencia.getTitulo() + "\"?")
                            .setPositiveButton("Eliminar", (dialog, which) -> {
                                deleteIncidencia(incidencia.getId());
                            })
                            .setNegativeButton("Cancelar", null)
                            .show();
                } else {
                    Toast.makeText(MainActivity.this, "Solo los administradores pueden eliminar incidencias", Toast.LENGTH_SHORT).show();
                }
            }
        });
        binding.rvIncidencias.setAdapter(adapter);
    }

    private void deleteIncidencia(String incidenciaId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        db.collection("incidencias").document(incidenciaId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(MainActivity.this, "¡Incidencia eliminada correctamente!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(MainActivity.this, "Error al eliminar: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void loadUserProfile(String uid) {
        binding.progressBar.setVisibility(View.VISIBLE);
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        
        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        currentUserProfile = documentSnapshot.toObject(Usuario.class);
                        if (currentUserProfile != null) {
                            displayUserInfo(currentUserProfile);
                            listenToIncidencias();
                        } else {
                            createDefaultUserProfile(uid, firebaseUser);
                        }
                    } else {
                        createDefaultUserProfile(uid, firebaseUser);
                    }
                })
                .addOnFailureListener(e -> {
                    createDefaultUserProfile(uid, firebaseUser);
                });
    }

    private void createDefaultUserProfile(String uid, FirebaseUser firebaseUser) {
        String email = firebaseUser != null && firebaseUser.getEmail() != null ? firebaseUser.getEmail() : "correo@itq.edu.mx";
        String name = firebaseUser != null && firebaseUser.getDisplayName() != null ? firebaseUser.getDisplayName() : email.split("@")[0];
        
        currentUserProfile = new Usuario(uid, name, email, Usuario.ROL_ALUMNO, new Date());
        
        db.collection("usuarios").document(uid).set(currentUserProfile)
                .addOnCompleteListener(task -> {
                    displayUserInfo(currentUserProfile);
                    listenToIncidencias();
                });
    }

    private void displayUserInfo(Usuario usuario) {
        binding.tvUserName.setText(usuario.getNombre() != null ? usuario.getNombre() : "Usuario ITQ");
        binding.tvUserEmail.setText(usuario.getCorreo() != null ? usuario.getCorreo() : "");

        String rolText = "Rol: " + (usuario.getRol() != null ? usuario.getRol().toUpperCase() : "ALUMNO");
        binding.tvUserRole.setText(rolText);
    }

    private void listenToIncidencias() {
        if (incidenciasListener != null) {
            incidenciasListener.remove();
        }

        binding.progressBar.setVisibility(View.VISIBLE);

        // Consultar todas las incidencias de la comunidad ITQ para que sean visibles para todos los roles (alumnos, profesores y admins)
        Query query = db.collection("incidencias");

        incidenciasListener = query.addSnapshotListener((queryDocumentSnapshots, e) -> {
            binding.progressBar.setVisibility(View.GONE);
            if (e != null) {
                Toast.makeText(MainActivity.this, "Error al cargar incidencias: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                return;
            }

            incidenciaList.clear();
            if (queryDocumentSnapshots != null) {
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    Incidencia incidencia = doc.toObject(Incidencia.class);
                    if (incidencia != null) {
                        if (incidencia.getId() == null) {
                            incidencia.setId(doc.getId());
                        }

                        // Filtrado local de estatus
                        boolean matchesFilter = "Todas".equalsIgnoreCase(selectedEstatusFilter) ||
                                (incidencia.getEstatus() != null && incidencia.getEstatus().equalsIgnoreCase(selectedEstatusFilter));

                        if (matchesFilter) {
                            incidenciaList.add(incidencia);
                        }
                    }
                }
            }

            // Ordenar localmente por fecha (más reciente primero)
            incidenciaList.sort((i1, i2) -> {
                if (i1.getTimestamp() == null || i2.getTimestamp() == null) return 0;
                return i2.getTimestamp().compareTo(i1.getTimestamp());
            });

            adapter.notifyDataSetChanged();
            binding.tvEmptyState.setVisibility(incidenciaList.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void setupThemeToggle() {
        android.content.SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("is_dark_mode", false);

        if (binding.btnThemeToggle != null) {
            binding.btnThemeToggle.setIconResource(isDarkMode ? R.drawable.ic_day_mode : R.drawable.ic_night_mode);

            binding.btnThemeToggle.setOnClickListener(v -> {
                boolean currentMode = prefs.getBoolean("is_dark_mode", false);
                boolean newMode = !currentMode;
                prefs.edit().putBoolean("is_dark_mode", newMode).apply();

                if (newMode) {
                    androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
                } else {
                    androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
                }
            });
        }
    }

    private void performLogout() {
        if (incidenciasListener != null) {
            incidenciasListener.remove();
        }
        mAuth.signOut();
        Toast.makeText(this, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show();
        redirectToLogin();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (incidenciasListener != null) {
            incidenciasListener.remove();
        }
    }
}
