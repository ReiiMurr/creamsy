package com.example.creamsy;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.creamsy.config.SupabaseConfig;
import com.example.creamsy.util.SessionManager;

import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText inputEmail, inputPassword;
    private Button btnLogin;
    private ProgressBar progressBar;
    private SessionManager sessionManager;

    private final OkHttpClient client = new OkHttpClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static final String PREFS = "creamsy_prefs";
    public static final String KEY_ACCESS_TOKEN = "access_token";
    public static final String KEY_REFRESH_TOKEN = "refresh_token";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Initialize session manager
        sessionManager = new SessionManager(this);
        
        // Check if user is already logged in
        if (sessionManager.isLoggedIn()) {
            goToMain();
            return;
        }

        // Handle Material TextInputEditText components
        com.google.android.material.textfield.TextInputLayout emailLayout = findViewById(R.id.inputEmailLayout);
        com.google.android.material.textfield.TextInputLayout passwordLayout = findViewById(R.id.inputPasswordLayout);
        
        if (emailLayout != null && emailLayout.getEditText() != null) {
            inputEmail = emailLayout.getEditText();
        } else {
            inputEmail = findViewById(R.id.inputEmail);
        }
        
        if (passwordLayout != null && passwordLayout.getEditText() != null) {
            inputPassword = passwordLayout.getEditText();
        } else {
            inputPassword = findViewById(R.id.inputPassword);
        }
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> doLogin());
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void doLogin() {
        final String email = inputEmail.getText().toString().trim();
        final String password = inputPassword.getText().toString();
        if (TextUtils.isEmpty(email)) {
            inputEmail.setError("Email wajib diisi");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            inputPassword.setError("Password wajib diisi");
            return;
        }

        setLoading(true);
        executor.execute(() -> {
            try {
                String url = SupabaseConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password";
                JSONObject json = new JSONObject();
                json.put("email", email);
                json.put("password", password);
                MediaType JSON = MediaType.parse("application/json; charset=utf-8");
                RequestBody body = RequestBody.create(json.toString().getBytes(StandardCharsets.UTF_8), JSON);

                Request request = new Request.Builder()
                        .url(url)
                        .post(body)
                        .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
                        .addHeader("Content-Type", "application/json")
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    String respStr = response.body() != null ? response.body().string() : "";
                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> {
                            setLoading(false);
                            Toast.makeText(this, "Login gagal: " + response.code(), Toast.LENGTH_LONG).show();
                        });
                        return;
                    }

                    JSONObject resp = new JSONObject(respStr);
                    final String accessToken = resp.optString("access_token", null);
                    final String refreshToken = resp.optString("refresh_token", null);

                    if (TextUtils.isEmpty(accessToken)) {
                        runOnUiThread(() -> {
                            setLoading(false);
                            Toast.makeText(this, "Login gagal: token kosong", Toast.LENGTH_LONG).show();
                        });
                        return;
                    }

                    runOnUiThread(() -> {
                        setLoading(false);
                        // Save login session
                        sessionManager.createLoginSession(email);
                        Toast.makeText(this, "Login berhasil", Toast.LENGTH_SHORT).show();
                        goToMain();
                    });
                }
            } catch (IOException ie) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Jaringan error: " + ie.getMessage(), Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Kesalahan: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void goToMain() {
        Intent i = new Intent(this, MainActivitySupabase.class);
        startActivity(i);
        finish();
    }
}
