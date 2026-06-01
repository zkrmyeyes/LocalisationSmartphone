package com.example.localisation;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * MainActivity — TP 11 : Localisation d'un smartphone
 *
 * Cette activité :
 *   1. Demande les permissions GPS et téléphonie au démarrage.
 *   2. Écoute les mises à jour de position GPS via LocationManager.
 *   3. Affiche les coordonnées à l'écran.
 *   4. Envoie latitude, longitude, date et IMEI au serveur PHP via Volley (POST).
 *
 * ⚠️ Avant de lancer : remplacer SERVER_IP par l'adresse IP de votre serveur local.
 */
public class MainActivity extends AppCompatActivity {

    // ── À MODIFIER : adresse IP de votre serveur XAMPP/WAMP ────────────────
    private static final String SERVER_IP  = "192.168.1.XX";
    private static final String INSERT_URL =
            "http://" + SERVER_IP + "/localisation/createPosition.php";
    // ────────────────────────────────────────────────────────────────────────

    private static final int PERMISSION_REQUEST_CODE = 1;

    private double    latitude;
    private double    longitude;
    private double    altitude;
    private float     accuracy;

    private TextView     tvInfo;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvInfo       = findViewById(R.id.tvInfo);
        requestQueue = Volley.newRequestQueue(getApplicationContext());

        // Vérifier et demander les permissions au démarrage
        if (!hasPermissions()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.READ_PHONE_STATE
                    },
                    PERMISSION_REQUEST_CODE
            );
        } else {
            startLocationUpdates();
        }
    }

    /**
     * Vérifie si toutes les permissions nécessaires sont accordées.
     */
    private boolean hasPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
            && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Active l'écoute des mises à jour GPS via LocationManager.
     *
     * Paramètres :
     *   - GPS_PROVIDER : utilise le GPS satellite
     *   - 60 000 ms    : intervalle minimum entre deux mises à jour (1 minute)
     *   - 150 m        : déplacement minimum pour déclencher une mise à jour
     */
    @SuppressWarnings("MissingPermission")
    private void startLocationUpdates() {
        LocationManager locationManager =
                (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                60000,
                150,
                new LocationListener() {

                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        // Récupération des coordonnées GPS
                        latitude  = location.getLatitude();
                        longitude = location.getLongitude();
                        altitude  = location.getAltitude();
                        accuracy  = location.getAccuracy();

                        // Affichage à l'écran
                        String msg = getString(R.string.new_location,
                                String.valueOf(latitude),
                                String.valueOf(longitude),
                                String.valueOf(altitude),
                                String.valueOf(accuracy));

                        tvInfo.setText(msg);
                        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();

                        // Envoi au serveur PHP
                        sendPositionToServer(latitude, longitude);
                    }

                    @Override
                    public void onStatusChanged(String provider, int status, Bundle extras) {
                        String newStatus;
                        switch (status) {
                            case LocationProvider.OUT_OF_SERVICE:
                                newStatus = "OUT_OF_SERVICE";
                                break;
                            case LocationProvider.TEMPORARILY_UNAVAILABLE:
                                newStatus = "TEMPORARILY_UNAVAILABLE";
                                break;
                            case LocationProvider.AVAILABLE:
                                newStatus = "AVAILABLE";
                                break;
                            default:
                                newStatus = "INCONNU";
                        }
                        Toast.makeText(getApplicationContext(),
                                getString(R.string.provider_new_status, provider, newStatus),
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onProviderEnabled(@NonNull String provider) {
                        Toast.makeText(getApplicationContext(),
                                getString(R.string.provider_enabled, provider),
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onProviderDisabled(@NonNull String provider) {
                        Toast.makeText(getApplicationContext(),
                                getString(R.string.provider_disabled, provider),
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    /**
     * Envoie une requête HTTP POST au serveur PHP via Volley.
     * Paramètres envoyés : latitude, longitude, date_position, imei
     *
     * @param lat - latitude GPS
     * @param lon - longitude GPS
     */
    private void sendPositionToServer(final double lat, final double lon) {

        StringRequest request = new StringRequest(
                Request.Method.POST,
                INSERT_URL,

                // Succès : le serveur a répondu
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Toast.makeText(getApplicationContext(),
                                "Serveur : " + response,
                                Toast.LENGTH_SHORT).show();
                    }
                },

                // Erreur réseau ou serveur
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(getApplicationContext(),
                                "Erreur d'envoi : " + error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }

        ) {
            /**
             * Construit les paramètres POST envoyés au serveur.
             */
            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                HashMap<String, String> params = new HashMap<>();

                // Formatage de la date
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                String datePosition  = sdf.format(new Date());

                params.put("latitude",      String.valueOf(lat));
                params.put("longitude",     String.valueOf(lon));
                params.put("date_position", datePosition);
                params.put("imei",          getImei());

                return params;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Récupère un identifiant unique du téléphone.
     * - Android 10+ : utilise ANDROID_ID (getDeviceId est bloqué)
     * - Android < 10 : tente getImei() avec permission READ_PHONE_STATE
     * Retourne "unknown" si aucun identifiant n'est disponible.
     */
    private String getImei() {
        // Android 10+ (API 29+) : getDeviceId/getImei nécessite READ_PRIVILEGED_PHONE_STATE
        // non accordé aux apps tierces → on utilise ANDROID_ID à la place
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            String androidId = Settings.Secure.getString(
                    getContentResolver(),
                    Settings.Secure.ANDROID_ID
            );
            return (androidId != null) ? androidId : "unknown";
        }

        // Android < 10 : on peut utiliser getDeviceId avec READ_PHONE_STATE
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            return "unknown";
        }
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            if (tm == null) return "unknown";
            String imei = tm.getDeviceId();
            return (imei != null) ? imei : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * Callback appelé après la réponse de l'utilisateur aux permissions.
     */
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean locationGranted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;

            if (locationGranted) {
                startLocationUpdates();
            } else {
                tvInfo.setText("⚠️ Permission GPS refusée. L'application ne peut pas fonctionner.");
                Toast.makeText(this,
                        "Veuillez autoriser la localisation dans les paramètres.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
