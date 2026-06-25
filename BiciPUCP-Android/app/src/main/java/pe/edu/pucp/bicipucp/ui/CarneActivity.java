package pe.edu.pucp.bicipucp.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import pe.edu.pucp.bicipucp.R;
import pe.edu.pucp.bicipucp.network.AppConfig;

public class CarneActivity extends AppCompatActivity {

    private static final String STORAGE_PATH = "credenciales_bicipucp/";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private ImageView ivFoto;
    private TextView tvNombre, tvCodigo, tvToken;
    private Button btnSubirFoto;
    private ProgressBar progressFoto;

    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carne);

        mAuth   = FirebaseAuth.getInstance();
        db      = FirebaseFirestore.getInstance();

        ivFoto      = findViewById(R.id.ivFotoCarne);
        tvNombre    = findViewById(R.id.tvNombreCarne);
        tvCodigo    = findViewById(R.id.tvCodigoCarne);
        tvToken     = findViewById(R.id.tvTokenCarne);
        btnSubirFoto= findViewById(R.id.btnSubirFoto);
        progressFoto= findViewById(R.id.progressFoto);

        // Registrar el launcher para abrir la galería
        pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    subirFotoAStorage(uri);
                }
            }
        );

        btnSubirFoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        cargarPerfil();
    }

    /**
     * Carga el perfil del usuario desde Firestore y muestra los datos en el carné.
     */
    private void cargarPerfil() {
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(AppConfig.COLLECTION_USUARIOS)
            .document(uid)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    tvNombre.setText(doc.getString("nombre") != null
                        ? doc.getString("nombre").toUpperCase()
                        : "Alumno PUCP");
                    tvCodigo.setText("Código: " + doc.getString("codigo"));
                    tvToken.setText(doc.getString("iot_auth_token") != null
                        ? doc.getString("iot_auth_token")
                        : "---");

                    // Cargar foto de perfil si existe
                    String fotoUrl = doc.getString("foto_url");
                    if (fotoUrl != null && !fotoUrl.isEmpty()) {
                        Glide.with(this)
                            .load(fotoUrl)
                            .diskCacheStrategy(DiskCacheStrategy.NONE)
                            .skipMemoryCache(true)
                            .circleCrop()
                            .placeholder(R.drawable.circle_photo_background)
                            .into(ivFoto);
                    }
                }
            })
            .addOnFailureListener(e ->
                Toast.makeText(this, "Error al cargar perfil: " + e.getMessage(), Toast.LENGTH_SHORT).show()
            );
    }

    /**
     * Sube la imagen seleccionada a Firebase Storage en la ruta
     * /credenciales_bicipucp/{UID}.jpg y luego actualiza el campo foto_url en Firestore.
     */
    private void subirFotoAStorage(Uri imageUri) {
        String uid = mAuth.getCurrentUser().getUid();
        String objectPath = uid + ".jpg";
        String uploadUrl = AppConfig.SUPABASE_URL + "/storage/v1/object/credenciales_bicipucp/" + objectPath;

        setLoadingFoto(true);

        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            try {
                Bitmap bmp = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.JPEG, 25, baos);
                byte[] data = baos.toByteArray();

                java.net.URL url = new java.net.URL(uploadUrl);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + AppConfig.SUPABASE_KEY);
                conn.setRequestProperty("apikey", AppConfig.SUPABASE_KEY);
                conn.setRequestProperty("Content-Type", "image/jpeg");
                conn.setDoOutput(true);

                java.io.OutputStream os = conn.getOutputStream();
                os.write(data);
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                if (responseCode == 200 || responseCode == 201) {
                    // Obtener URL pública
                    String publicUrl = AppConfig.SUPABASE_URL + "/storage/v1/object/public/credenciales_bicipucp/" + objectPath;
                    runOnUiThread(() -> actualizarFotoUrlFirestore(uid, publicUrl));
                } else {
                    runOnUiThread(() -> {
                        setLoadingFoto(false);
                        Toast.makeText(CarneActivity.this, "Error HTTP: " + responseCode, Toast.LENGTH_LONG).show();
                    });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoadingFoto(false);
                    Toast.makeText(CarneActivity.this, "Error al subir: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * Actualiza el campo foto_url en Firestore y recarga la imagen en el carné.
     */
    private void actualizarFotoUrlFirestore(String uid, String fotoUrl) {
        db.collection(AppConfig.COLLECTION_USUARIOS)
            .document(uid)
            .update("foto_url", fotoUrl)
            .addOnSuccessListener(aVoid -> {
                setLoadingFoto(false);
                Toast.makeText(this, "¡Foto actualizada exitosamente!", Toast.LENGTH_SHORT).show();

                // Mostrar la nueva foto en el ImageView usando Glide
                Glide.with(this)
                    .load(fotoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .circleCrop()
                    .into(ivFoto);
            })
            .addOnFailureListener(e -> {
                setLoadingFoto(false);
                Toast.makeText(this, "Error al guardar URL: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
    }

    private void setLoadingFoto(boolean loading) {
        progressFoto.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubirFoto.setEnabled(!loading);
    }
}
