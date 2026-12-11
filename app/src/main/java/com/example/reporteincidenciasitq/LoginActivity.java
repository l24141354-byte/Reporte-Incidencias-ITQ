package com.example.reporteincidenciasitq;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.reporteincidenciasitq.databinding.ActivityLoginBinding;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        CampusGeoUtils.applyImmersiveMode(this);

        binding.btnLogin.setOnClickListener(v -> performLogin());
        binding.btnGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            navigateToMain();
        }
    }

    private void performLogin() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Ingresa tu correo institucional");
            binding.etEmail.requestFocus();
            return;
        }

        if (!CampusGeoUtils.isValidEmailDomain(email)) {
            binding.tilEmail.setError("El correo debe ser institucional (@queretaro.tecnm.mx, @itq.edu.mx o @admin.tecnm.mx)");
            binding.etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError("Ingresa tu contraseña");
            binding.etPassword.requestFocus();
            return;
        }

        setLoading(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        updateFcmTokenAndNavigate(mAuth.getCurrentUser().getUid());
                    } else {
                        setLoading(false);
                        Exception exception = task.getException();
                        android.util.Log.e("LoginActivity", "Error al iniciar sesión con Firebase Auth", exception);

                        String userFriendlyMessage;
                        if (exception instanceof com.google.firebase.auth.FirebaseAuthInvalidUserException) {
                            userFriendlyMessage = "No existe una cuenta con el correo '" + email + "'. Regístrate primero.";
                            binding.tilEmail.setError("Usuario no encontrado");
                        } else if (exception instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
                            userFriendlyMessage = "Contraseña incorrecta o datos no válidos.";
                            binding.tilPassword.setError("Contraseña incorrecta");
                        } else {
                            userFriendlyMessage = exception != null ? exception.getLocalizedMessage() : "Error al iniciar sesión";
                        }

                        Toast.makeText(LoginActivity.this, userFriendlyMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void updateFcmTokenAndNavigate(String uid) {
        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    db.collection("usuarios").document(uid).update("fcmToken", task.getResult());
                }
            });
        } catch (Exception ignored) {
        }
        navigateToMain();
    }

    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!isLoading);
        binding.btnGoToRegister.setEnabled(!isLoading);
        binding.etEmail.setEnabled(!isLoading);
        binding.etPassword.setEnabled(!isLoading);
    }
}
