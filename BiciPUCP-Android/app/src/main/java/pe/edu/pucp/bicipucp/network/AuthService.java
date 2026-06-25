package pe.edu.pucp.bicipucp.network;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class AuthService {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private RequestQueue requestQueue;

    public interface AuthCallback {
        void onSuccess();
        void onError(String message);
    }

    public AuthService(Context context) {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        requestQueue = Volley.newRequestQueue(context.getApplicationContext());
    }

    public void validarYRegistrar(String email, String password, String codigo, String pin, AuthCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("codigo", codigo);
            body.put("pin", pin);
        } catch (JSONException e) {
            callback.onError("Error al construir la solicitud");
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.POST,
            AppConfig.ENDPOINT_DESBLOQUEO,
            body,
            response -> registrarEnFirebase(email, password, codigo, pin, response, callback),
            error -> {
                String errorMsg = "No se pudo conectar con el servidor";
                if (error.networkResponse != null) {
                    try {
                        String responseBody = new String(error.networkResponse.data, "UTF-8");
                        JSONObject errorJson = new JSONObject(responseBody);
                        errorMsg = errorJson.optString("error", errorMsg);
                    } catch (Exception ignored) {}
                }
                callback.onError(errorMsg);
            }
        );

        requestQueue.add(request);
    }

    private void registrarEnFirebase(String email, String password, String codigo,
                                     String pin, JSONObject backendResponse, AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                    String uid = mAuth.getCurrentUser().getUid();
                    guardarPerfilFirestore(uid, email, codigo, pin, backendResponse, callback);
                } else {
                    String error = task.getException() != null
                        ? task.getException().getMessage()
                        : "Error al crear la cuenta";
                    callback.onError("Error Firebase: " + error);
                }
            });
    }

    private void guardarPerfilFirestore(String uid, String email, String codigo,
                                        String pin, JSONObject backendResponse, AuthCallback callback) {
        Map<String, Object> usuario = new HashMap<>();
        usuario.put("uid", uid);
        usuario.put("email", email);
        usuario.put("codigo", codigo);
        usuario.put("pin", pin);
        usuario.put("foto_url", "");
        usuario.put("nombre", email.split("@")[0]);

        try {
            usuario.put("iot_auth_token", backendResponse.optString("iot_auth_token", ""));
            usuario.put("timestamp_aprobacion", backendResponse.optLong("timestamp_aprobacion", 0));
        } catch (Exception ignored) {}

        db.collection(AppConfig.COLLECTION_USUARIOS)
            .document(uid)
            .set(usuario)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onError("Error al guardar perfil: " + e.getMessage()));
    }
}
