package com.example.reporteincidenciasitq.utils;

import android.location.Location;

import com.google.firebase.firestore.GeoPoint;

public class CampusGeoUtils {

    // Coordenadas predeterminadas del Instituto Tecnológico de Querétaro (Campus Centro)
    public static final double DEFAULT_LATITUDE = 20.59415;
    public static final double DEFAULT_LONGITUDE = -100.40498;
    public static final float DEFAULT_RADIUS_METERS = 280.0f; // Perímetro de 280 metros alrededor del centro del ITQ

    public static final String DOMAIN_ALUMNO = "@queretaro.tecnm.mx";
    public static final String DOMAIN_PROFESOR = "@itq.edu.mx";
    public static final String DOMAIN_ADMIN = "@admin.tecnm.mx";

    private static double campusLatitude = DEFAULT_LATITUDE;
    private static double campusLongitude = DEFAULT_LONGITUDE;
    private static float campusRadiusMeters = DEFAULT_RADIUS_METERS;

    private CampusGeoUtils() {
        // Clase de utilidades
    }

    /**
     * Permite configurar las coordenadas y el radio del campus.
     *
     * @param latitude     Latitud del centro del campus
     * @param longitude    Longitud del centro del campus
     * @param radiusMeters Radio permitido en metros
     */
    public static void setCampusConfig(double latitude, double longitude, float radiusMeters) {
        campusLatitude = latitude;
        campusLongitude = longitude;
        campusRadiusMeters = radiusMeters;
    }

    public static double getCampusLatitude() {
        return campusLatitude;
    }

    public static double getCampusLongitude() {
        return campusLongitude;
    }

    public static float getCampusRadiusMeters() {
        return campusRadiusMeters;
    }

    /**
     * Calcula la distancia en metros desde una ubicación dada al centro del campus.
     */
    public static float distanceToCampusCenterMeters(double latitude, double longitude) {
        float[] results = new float[1];
        Location.distanceBetween(latitude, longitude, campusLatitude, campusLongitude, results);
        return results[0];
    }

    /**
     * Verifica si una latitud y longitud están dentro del perímetro del campus ITQ.
     */
    public static boolean isInsideCampus(double latitude, double longitude) {
        return distanceToCampusCenterMeters(latitude, longitude) <= campusRadiusMeters;
    }

    /**
     * Verifica si un objeto GeoPoint de Firestore está dentro del perímetro del campus ITQ.
     */
    public static boolean isInsideCampus(GeoPoint geoPoint) {
        if (geoPoint == null) {
            return false;
        }
        return isInsideCampus(geoPoint.getLatitude(), geoPoint.getLongitude());
    }

    /**
     * Valida que el correo electrónico pertenezca a cualquiera de los dominios institucionales válidos.
     */
    public static boolean isValidEmailDomain(String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim().toLowerCase();
        return trimmed.endsWith(DOMAIN_ALUMNO) || 
               trimmed.endsWith(DOMAIN_PROFESOR) || 
               trimmed.endsWith(DOMAIN_ADMIN);
    }

    /**
     * Valida si el correo corresponde al dominio específico del rol seleccionado.
     */
    public static boolean isValidEmailForRole(String email, String role) {
        if (email == null || role == null) {
            return false;
        }
        String trimmed = email.trim().toLowerCase();
        switch (role.toLowerCase()) {
            case "alumno":
                return trimmed.endsWith(DOMAIN_ALUMNO);
            case "profesor":
                return trimmed.endsWith(DOMAIN_PROFESOR);
            case "admin":
                return trimmed.endsWith(DOMAIN_ADMIN);
            default:
                return isValidEmailDomain(email);
        }
    }

    /**
     * Valida que el correo electrónico pertenezca al dominio institucional.
     */
    public static boolean isITQEmail(String email) {
        return isValidEmailDomain(email);
    }

    /**
     * Aplica el tema guardado (modo noche o modo día) según la preferencia del usuario.
     */
    public static void applySavedTheme(android.content.Context context) {
        if (context == null) return;
        android.content.SharedPreferences prefs = context.getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("is_dark_mode", false);
        if (isDarkMode) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    /**
     * Aplica el modo inmersivo para ocultar las barras de navegación y estado del sistema.
     */
    public static void applyImmersiveMode(android.app.Activity activity) {
        applySavedTheme(activity);
        if (activity != null && activity.getWindow() != null) {
            androidx.core.view.WindowInsetsControllerCompat windowInsetsController =
                    androidx.core.view.WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
            if (windowInsetsController != null) {
                windowInsetsController.hide(androidx.core.view.WindowInsetsCompat.Type.navigationBars());
                windowInsetsController.setSystemBarsBehavior(
                        androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }
}
