package com.example.reporteincidenciasitq;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.reporteincidenciasitq.databinding.ActivitySplashBinding;
import com.example.reporteincidenciasitq.utils.CampusGeoUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private ActivitySplashBinding binding;
    private static final long TOTAL_DURATION_MS = 1500L; // 60 segundos = 1 minuto real
    private static final long INTERVAL_MS = 100L; // Actualización cada 100ms

    private Handler timerHandler;
    private Runnable timerRunnable;
    private long startTimeMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        CampusGeoUtils.applyImmersiveMode(this);

        startRealTimeLoading();
    }

    private void startRealTimeLoading() {
        startTimeMs = System.currentTimeMillis();
        timerHandler = new Handler(Looper.getMainLooper());

        timerRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsedMs = System.currentTimeMillis() - startTimeMs;
                int progress = (int) Math.min(100, (elapsedMs * 100) / TOTAL_DURATION_MS);

                binding.progressLoading.setProgress(progress);
                String progressText = "Cargando " + progress + "%";
                binding.tvProgressPercent.setText(progressText);

                if (elapsedMs < TOTAL_DURATION_MS) {
                    timerHandler.postDelayed(this, INTERVAL_MS);
                } else {
                    navigateToNextScreen();
                }
            }
        };

        timerHandler.post(timerRunnable);
    }

    private void navigateToNextScreen() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        Intent intent = new Intent(SplashActivity.this, currentUser != null ? MainActivity.class : LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerHandler != null && timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }
}
