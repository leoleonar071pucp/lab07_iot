package pe.edu.pucp.bicipucp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONException;
import org.json.JSONObject;

import pe.edu.pucp.bicipucp.R;
import pe.edu.pucp.bicipucp.network.AppConfig;

public class MainActivity extends AppCompatActivity {

    private static final long TIEMPO_GRACIA_MS = 120_000L; // 120 segundos

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private RequestQueue requestQueue;
    private CountDownTimer countDownTimer;

    private TextView tvContador;
    private LinearLayout layoutActivo, layoutExpirado;
    private Button btnNuevoDesbloqueo;
    private ProgressBar progressReactivar;

    private String codigoAlumno, pinCandado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth        = FirebaseAuth.getInstance();
        db           = FirebaseFirestore.getInstance();
        requestQueue = Volley.newRequestQueue(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvContador          = findViewById(R.id.tvContador);
        layoutActivo        = findViewById(R.id.layoutEstadoActivo);
        layoutExpirado      = findViewById(R.id.layoutEstadoExpirado);
        btnNuevoDesbloqueo  = findViewById(R.id.btnNuevoDesbloqueo);
        progressReactivar   = findViewById(R.id.progressReactivar);

        btnNuevoDesbloqueo.setOnClickListener(v -> solicitarNuevoDesbloqueo());

        cargarDatosYIniciarContador();
    }

    /**
     * Lee el timestamp_aprobacion de Firestore y calcula
     * cuántos ms quedan para determinar el estado actual.
     */
    private void cargarDatosYIniciarContador() {
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(AppConfig.COLLECTION_USUARIOS)
            .document(uid)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    codigoAlumno = doc.getString("codigo");
                    pinCandado   = doc.getString("pin");
                    Long timestamp = doc.getLong("timestamp_aprobacion");

                    if (timestamp != null && timestamp > 0) {
                        long ahora    = System.currentTimeMillis();
                        long expirado = timestamp + TIEMPO_GRACIA_MS;
                        long restante = expirado - ahora;

                        if (restante > 0) {
                            mostrarEstadoActivo();
                            iniciarContador(restante);
                        } else {
                            mostrarEstadoExpirado();
                        }
                    } else {
                        mostrarEstadoExpirado();
                    }
                }
            })
            .addOnFailureListener(e ->
                Toast.makeText(this, "Error al leer datos: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
    }

    private void iniciarContador(long millisRestantes) {
        if (countDownTimer != null) countDownTimer.cancel();

        countDownTimer = new CountDownTimer(millisRestantes, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long segundos = millisUntilFinished / 1000;
                long min = segundos / 60;
                long seg = segundos % 60;
                tvContador.setText(String.format("%02d:%02d", min, seg));
            }

            @Override
            public void onFinish() {
                tvContador.setText("00:00");
                mostrarEstadoExpirado();
            }
        }.start();
    }

    /**
     * Solicita re-energización al orquestador-service (Spring Boot).
     * Si responde OK, actualiza el timestamp en Firestore y reinicia el contador.
     */
    private void solicitarNuevoDesbloqueo() {
        if (codigoAlumno == null || pinCandado == null) {
            Toast.makeText(this, "Error: datos del usuario no cargados", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoadingReactivar(true);

        JSONObject body = new JSONObject();
        try {
            body.put("codigo", codigoAlumno);
            body.put("pin", pinCandado);
        } catch (JSONException e) {
            setLoadingReactivar(false);
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.POST,
            AppConfig.ENDPOINT_DESBLOQUEO,
            body,
            response -> {
                long nuevoTimestamp = response.optLong("timestamp_aprobacion", 0);
                if (nuevoTimestamp > 0) {
                    actualizarTimestampFirestore(nuevoTimestamp);
                } else {
                    setLoadingReactivar(false);
                    Toast.makeText(this, "Respuesta inválida del servidor", Toast.LENGTH_SHORT).show();
                }
            },
            error -> {
                setLoadingReactivar(false);
                String errorMsg = "No se pudo conectar con el servidor";
                if (error.networkResponse != null) {
                    try {
                        String responseBody = new String(error.networkResponse.data, "UTF-8");
                        JSONObject errorJson = new JSONObject(responseBody);
                        errorMsg = errorJson.optString("error", errorMsg);
                    } catch (Exception ignored) {}
                }
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
            }
        );

        requestQueue.add(request);
    }

    private void actualizarTimestampFirestore(long nuevoTimestamp) {
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(AppConfig.COLLECTION_USUARIOS)
            .document(uid)
            .update("timestamp_aprobacion", nuevoTimestamp)
            .addOnSuccessListener(aVoid -> {
                setLoadingReactivar(false);
                Toast.makeText(this, "¡Candado re-energizado! Retire la unidad.", Toast.LENGTH_SHORT).show();
                mostrarEstadoActivo();
                iniciarContador(TIEMPO_GRACIA_MS);
            })
            .addOnFailureListener(e -> {
                setLoadingReactivar(false);
                Toast.makeText(this, "Error al actualizar: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
    }

    private void mostrarEstadoActivo() {
        layoutActivo.setVisibility(View.VISIBLE);
        layoutExpirado.setVisibility(View.GONE);
    }

    private void mostrarEstadoExpirado() {
        layoutActivo.setVisibility(View.GONE);
        layoutExpirado.setVisibility(View.VISIBLE);
    }

    private void setLoadingReactivar(boolean loading) {
        progressReactivar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnNuevoDesbloqueo.setEnabled(!loading);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_carne) {
            startActivity(new Intent(this, CarneActivity.class));
            return true;
        } else if (id == R.id.menu_logout) {
            mAuth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
