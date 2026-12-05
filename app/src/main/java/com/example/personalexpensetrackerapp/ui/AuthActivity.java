package com.example.personalexpensetrackerapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalexpensetrackerapp.MainActivity;
import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.viewmodel.AuthViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class AuthActivity extends AppCompatActivity {

    private AuthViewModel authViewModel;

    private MaterialButtonToggleGroup toggleAuthMode;
    private LinearLayout layoutLogin;
    private LinearLayout layoutRegister;
    private FrameLayout loadingOverlay;

    // Login fields
    private TextInputLayout tilLoginEmail, tilLoginPassword;
    private TextInputEditText etLoginEmail, etLoginPassword;
    private MaterialButton btnLogin;

    // Register fields
    private TextInputLayout tilRegisterName, tilRegisterEmail, tilRegisterPassword, tilRegisterConfirmPassword;
    private TextInputEditText etRegisterName, etRegisterEmail, etRegisterPassword, etRegisterConfirmPassword;
    private MaterialButton btnRegister;

    // Guest button
    private MaterialButton btnGuest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_auth);

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        initViews();
        setupListeners();
        observeViewModel();
    }

    private void initViews() {
        toggleAuthMode = findViewById(R.id.toggleAuthMode);
        layoutLogin = findViewById(R.id.layoutLogin);
        layoutRegister = findViewById(R.id.layoutRegister);
        loadingOverlay = findViewById(R.id.loadingOverlay);

        // Login
        tilLoginEmail = findViewById(R.id.tilLoginEmail);
        tilLoginPassword = findViewById(R.id.tilLoginPassword);
        etLoginEmail = findViewById(R.id.etLoginEmail);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);

        // Register
        tilRegisterName = findViewById(R.id.tilRegisterName);
        tilRegisterEmail = findViewById(R.id.tilRegisterEmail);
        tilRegisterPassword = findViewById(R.id.tilRegisterPassword);
        tilRegisterConfirmPassword = findViewById(R.id.tilRegisterConfirmPassword);
        etRegisterName = findViewById(R.id.etRegisterName);
        etRegisterEmail = findViewById(R.id.etRegisterEmail);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        etRegisterConfirmPassword = findViewById(R.id.etRegisterConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);

        // Guest
        btnGuest = findViewById(R.id.btnGuest);
    }

    private void setupListeners() {
        toggleAuthMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                clearErrors();
                if (checkedId == R.id.btnTabLogin) {
                    layoutLogin.setVisibility(View.VISIBLE);
                    layoutRegister.setVisibility(View.GONE);
                } else if (checkedId == R.id.btnTabRegister) {
                    layoutLogin.setVisibility(View.GONE);
                    layoutRegister.setVisibility(View.VISIBLE);
                }
            }
        });

        btnLogin.setOnClickListener(v -> handleLogin());
        btnRegister.setOnClickListener(v -> handleRegister());
        btnGuest.setOnClickListener(v -> authViewModel.continueAsGuest());
    }

    private void handleLogin() {
        clearErrors();

        String email = etLoginEmail.getText() != null ? etLoginEmail.getText().toString().trim() : "";
        String password = etLoginPassword.getText() != null ? etLoginPassword.getText().toString() : "";

        boolean hasError = false;

        if (TextUtils.isEmpty(email)) {
            tilLoginEmail.setError("Email is required");
            hasError = true;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilLoginEmail.setError("Please enter a valid email address");
            hasError = true;
        }

        if (TextUtils.isEmpty(password)) {
            tilLoginPassword.setError("Password is required");
            hasError = true;
        }

        if (!hasError) {
            authViewModel.login(email, password);
        }
    }

    private void handleRegister() {
        clearErrors();

        String name = etRegisterName.getText() != null ? etRegisterName.getText().toString().trim() : "";
        String email = etRegisterEmail.getText() != null ? etRegisterEmail.getText().toString().trim() : "";
        String password = etRegisterPassword.getText() != null ? etRegisterPassword.getText().toString() : "";
        String confirmPassword = etRegisterConfirmPassword.getText() != null ? etRegisterConfirmPassword.getText().toString() : "";

        boolean hasError = false;

        if (TextUtils.isEmpty(name)) {
            tilRegisterName.setError("Name is required");
            hasError = true;
        }

        if (TextUtils.isEmpty(email)) {
            tilRegisterEmail.setError("Email is required");
            hasError = true;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilRegisterEmail.setError("Please enter a valid email address");
            hasError = true;
        }

        if (TextUtils.isEmpty(password)) {
            tilRegisterPassword.setError("Password is required");
            hasError = true;
        } else if (password.length() < 6) {
            tilRegisterPassword.setError("Password must be at least 6 characters");
            hasError = true;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            tilRegisterConfirmPassword.setError("Please confirm your password");
            hasError = true;
        } else if (!password.equals(confirmPassword)) {
            tilRegisterConfirmPassword.setError("Passwords do not match");
            hasError = true;
        }

        if (!hasError) {
            authViewModel.register(name, email, password);
        }
    }

    private void observeViewModel() {
        authViewModel.getAuthState().observe(this, state -> {
            if (state == null) return;
            switch (state) {
                case LOADING:
                    loadingOverlay.setVisibility(View.VISIBLE);
                    break;
                case SUCCESS_LOGIN:
                    loadingOverlay.setVisibility(View.GONE);
                    Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();
                    navigateToHome();
                    break;
                case SUCCESS_REGISTER:
                    loadingOverlay.setVisibility(View.GONE);
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                    navigateToHome();
                    break;
                case SUCCESS_GUEST:
                    loadingOverlay.setVisibility(View.GONE);
                    Toast.makeText(this, "Continuing as Guest", Toast.LENGTH_SHORT).show();
                    navigateToHome();
                    break;
                case ERROR:
                    loadingOverlay.setVisibility(View.GONE);
                    break;
                case IDLE:
                default:
                    loadingOverlay.setVisibility(View.GONE);
                    break;
            }
        });

        authViewModel.getErrorMessage().observe(this, error -> {
            if (!TextUtils.isEmpty(error)) {
                Snackbar.make(findViewById(android.R.id.content), error, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void clearErrors() {
        tilLoginEmail.setError(null);
        tilLoginPassword.setError(null);
        tilRegisterName.setError(null);
        tilRegisterEmail.setError(null);
        tilRegisterPassword.setError(null);
        tilRegisterConfirmPassword.setError(null);
    }

    private void navigateToHome() {
        Intent intent = new Intent(AuthActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
