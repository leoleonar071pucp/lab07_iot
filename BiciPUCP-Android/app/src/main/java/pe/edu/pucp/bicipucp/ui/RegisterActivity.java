package pe.edu.pucp.bicipucp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import pe.edu.pucp.bicipucp.R;
import pe.edu.pucp.bicipucp.network.AppConfig;
import pe.edu.pucp.bicipucp.network.AuthService;

public class RegisterActivity extends AppCompatActivity {

    private AuthService authService;

    private TextInputEditText etEmail, etPassword, etCodigo, etPin;
    private Button btnRegister, btnGoLogin;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        authService = new AuthService(this);

        etEmail    = findViewById(R.id.etRegEmail);
        etPassword = findViewById(R.id.etRegPassword);
        etCodigo   = findViewById(R.id.etRegCodigo);
        etPin      = findViewById(R.id.etRegPin);
        btnRegister= findViewById(R.id.btnRegister);
        btnGoLogin = findViewById(R.id.btnGoLogin);
        progressBar= findViewById(R.id.progressBarReg);

        btnRegister.setOnClickListener(v -> validarConBackend());
        btnGoLogin.setOnClickListener(v -> finish());
    }

    /**
     * PASO 1: Llamar al orquestador-service de Spring Boot para validar
     * el código PUCP y el PIN del candado antes de registrar en Firebase.
     */
    private void validarConBackend() {
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String codigo   = etCodigo.getText().toString().trim();
        String pin      = etPin.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty() || codigo.isEmpty() || pin.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        authService.validarYRegistrar(email, password, codigo, pin, new AuthService.AuthCallback() {
            @Override
            public void onSuccess() {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, "¡Cuenta creada exitosamente!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
        btnGoLogin.setEnabled(!loading);
    }
}
