package com.example.reporteincidenciasitq;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.reporteincidenciasitq.databinding.ActivityRegisterBinding;
import com.example.reporteincidenciasitq.models.Usuario;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Date;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        CampusGeoUtils.applyImmersiveMode(this);

        binding.btnRegister.setOnClickListener(v -> performRegister());
        binding.btnGoToLogin.setOnClickListener(v -> finish());
    }

    private void performRegister() {
        String nombre = binding.etNombre.getText() != null ? binding.etNombre.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString().trim() : "";
        clearErrors();

        if (TextUtils.isEmpty(nombre)) {
            binding.tilNombre.setError("Ingresa tu nombre completo");
            binding.etNombre.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Ingresa tu correo institucional");
            binding.etEmail.requestFocus();
            return;
        }

        final String rol;
        String trimmedEmail = email.trim().toLowerCase();
        if (trimmedEmail.endsWith(CampusGeoUtils.DOMAIN_ALUMNO)) {
            rol = Usuario.ROL_ALUMNO;
        } else if (trimmedEmail.endsWith(CampusGeoUtils.DOMAIN_PROFESOR)) {
            rol = Usuario.ROL_PROFESOR;
        } else if (trimmedEmail.endsWith(CampusGeoUtils.DOMAIN_ADMIN)) {
            rol = Usuario.ROL_ADMIN;
        } else {
            binding.tilEmail.setError("El correo debe ser institucional (@queretaro.tecnm.mx o @itq.edu.mx)");
            binding.etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError("Ingresa una contraseña");
            binding.etPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            binding.tilPassword.setError("La contraseña debe tener al menos 6 caracteres");
            binding.etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Las contraseñas no coinciden");
            binding.etConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        saveUserDataInFirestore(firebaseUser.getUid(), nombre, email, rol);
                    } else {
                        setLoading(false);
                        Exception exception = task.getException();
                        android.util.Log.e("RegisterActivity", "Error en registro de Firebase Auth", exception);

                        String userFriendlyMessage;
                        if (exception instanceof com.google.firebase.FirebaseNetworkException) {
                            userFriendlyMessage = "🔴 Error de Red (Network Error): Sin conexión a los servidores de Firebase. Revisa el Wi-Fi / Internet de tu dispositivo o emulador.";
                        } else if (exception instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                            userFriendlyMessage = "El correo '" + email + "' ya está registrado. Intenta iniciar sesión.";
                            binding.tilEmail.setError("Correo ya registrado");
                            binding.etEmail.requestFocus();
                        } else if (exception instanceof com.google.firebase.auth.FirebaseAuthWeakPasswordException) {
                            userFriendlyMessage = "La contraseña es muy débil. Debe tener al menos 6 caracteres.";
                            binding.tilPassword.setError("Contraseña muy débil");
                            binding.etPassword.requestFocus();
                        } else if (exception != null && exception.getMessage() != null && exception.getMessage().contains("CONFIGURATION_NOT_FOUND")) {
                            userFriendlyMessage = "Configuración de Firebase Auth pendiente. Revisa la consola de Firebase.";
                        } else {
                            userFriendlyMessage = exception != null ? exception.getLocalizedMessage() : "Error al registrar cuenta en Firebase.";
                        }

                        Toast.makeText(RegisterActivity.this, userFriendlyMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserDataInFirestore(String uid, String nombre, String email, String rol) {
        Usuario usuario = new Usuario(uid, nombre, email, rol, new Date());

        db.collection("usuarios").document(uid)
                .set(usuario)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RegisterActivity.this, "¡Cuenta creada exitosamente!", Toast.LENGTH_SHORT).show();
                    updateFcmTokenInBackground(uid);
                    navigateToMain();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(RegisterActivity.this, "Error al guardar perfil en Firestore: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void updateFcmTokenInBackground(String uid) {
        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    db.collection("usuarios").document(uid).update("fcmToken", task.getResult());
                }
            });
        } catch (Exception ignored) {
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void clearErrors() {
        binding.tilNombre.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!isLoading);
        binding.btnGoToLogin.setEnabled(!isLoading);
        binding.etNombre.setEnabled(!isLoading);
        binding.etEmail.setEnabled(!isLoading);
        binding.etPassword.setEnabled(!isLoading);
        binding.etConfirmPassword.setEnabled(!isLoading);
    }
}
