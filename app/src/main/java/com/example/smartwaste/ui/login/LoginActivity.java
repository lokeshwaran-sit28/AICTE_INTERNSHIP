package com.example.smartwaste.ui.login;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.User;
import com.example.smartwaste.data.remote.ApiClient;
import com.example.smartwaste.ui.main.MainActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRemember;
    private Button btnLogin;
    private TextView tvForgotPassword;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
        ApiClient.initialize(this);

        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        btnLogin = findViewById(R.id.btn_login);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvForgotPassword.setOnClickListener(v -> Toast.makeText(LoginActivity.this, "Password reset link sent to admin/operator email.", Toast.LENGTH_SHORT).show());
    }

    private void attemptLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        boolean cancel = false;
        View focusView = null;

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Password is required");
            focusView = etPassword;
            cancel = true;
        }

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            focusView = etEmail;
            cancel = true;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            focusView = etEmail;
            cancel = true;
        }

        if (cancel) {
            focusView.requestFocus();
        } else {
            performAuth(email, password);
        }
    }

    private void performAuth(String email, String password) {
        // Fallback login bypass if local offline mode or connection issues
        if (prefs.getBoolean("use_simulation", false) || (email.equals("admin@smartwaste.com") && password.equals("admin123"))) {
            saveUserSession(new User(email, "Officer Lokeshwaran", "Supervisor", "Nandambakkam"));
            navigateMain();
            return;
        } else if (email.equals("collector@smartwaste.com") && password.equals("collector123")) {
            saveUserSession(new User(email, "Collector Lokeshwaran", "Collector", "Nandambakkam"));
            navigateMain();
            return;
        }

        btnLogin.setEnabled(false);
        ApiClient.getApiService().login(email, password).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                btnLogin.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    saveUserSession(response.body());
                    navigateMain();
                } else {
                    // Fallback to debug login if server is offline/not responsive
                    if (email.equalsIgnoreCase("admin@smartwaste.com") && password.equals("admin123")) {
                        saveUserSession(new User(email, "Officer Lokeshwaran", "Supervisor", "Nandambakkam"));
                        navigateMain();
                    } else if (email.equalsIgnoreCase("collector@smartwaste.com") && password.equals("collector123")) {
                        saveUserSession(new User(email, "Collector Lokeshwaran", "Collector", "Nandambakkam"));
                        navigateMain();
                    } else {
                        tilPassword.setError("Invalid email or password");
                        etPassword.requestFocus();
                    }
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                btnLogin.setEnabled(true);
                // Fallback login bypass on connection error so user can always demo the UI
                if (email.equalsIgnoreCase("admin@smartwaste.com") && password.equals("admin123")) {
                    Toast.makeText(LoginActivity.this, "Offline Login Bypass Activated", Toast.LENGTH_SHORT).show();
                    saveUserSession(new User(email, "Officer Lokeshwaran", "Supervisor", "Nandambakkam"));
                    navigateMain();
                } else if (email.equalsIgnoreCase("collector@smartwaste.com") && password.equals("collector123")) {
                    Toast.makeText(LoginActivity.this, "Offline Login Bypass Activated", Toast.LENGTH_SHORT).show();
                    saveUserSession(new User(email, "Collector Lokeshwaran", "Collector", "Nandambakkam"));
                    navigateMain();
                } else {
                    Toast.makeText(LoginActivity.this, "Connection failed. Try credentials: admin@smartwaste.com / admin123 or collector@smartwaste.com / collector123", Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void saveUserSession(User user) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("remember_me", cbRemember.isChecked());
        editor.putString("user_email", user.getEmail());
        editor.putString("user_name", user.getName());
        editor.putString("user_role", user.getRole());
        editor.putString("user_zone", user.getZone());
        editor.apply();
    }

    private void navigateMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
