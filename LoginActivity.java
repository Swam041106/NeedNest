
package com.example.neednest;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private TextInputEditText etPassword;

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;

    private Button btnLogin;
    private FirebaseAuth auth;

    private ActivityResultLauncher<Intent> registerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        // Prevent keyboard from covering input fields.
        SessionNavigator.enableKeyboardHandling(this);

        auth = FirebaseAuth.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);

        btnLogin = findViewById(R.id.btnLogin);

        TextView tvRegister =
                findViewById(R.id.tvRegister);

        // Receive details after successful registration.
        registerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() != RESULT_OK
                            || result.getData() == null) {
                        return;
                    }

                    Intent data = result.getData();

                    String email = data.getStringExtra(
                            RegisterActivity.EXTRA_NEW_EMAIL
                    );

                    String password = data.getStringExtra(
                            RegisterActivity.EXTRA_NEW_PASSWORD
                    );

                    etEmail.setText(
                            email == null ? "" : email
                    );

                    etPassword.setText(
                            password == null ? "" : password
                    );

                    tilEmail.setError(null);
                    tilPassword.setError(null);

                    // Remove password from result extras
                    // after placing it in the form.
                    data.removeExtra(
                            RegisterActivity.EXTRA_NEW_PASSWORD
                    );

                    Toast.makeText(
                            this,
                            "Account created! Tap Log In to continue.",
                            Toast.LENGTH_LONG
                    ).show();
                }
        );

        btnLogin.setOnClickListener(
                v -> loginUser()
        );

        // Open registration and wait for its result.
        tvRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    this,
                    RegisterActivity.class
            );

            registerLauncher.launch(intent);
        });
    }

    // =========================================
    // LOGIN VALIDATION
    // =========================================

    private void loginUser() {

        String email = etEmail.getText() == null
                ? ""
                : etEmail.getText().toString().trim();

        String password = etPassword.getText() == null
                ? ""
                : etPassword.getText().toString();

        tilEmail.setError(null);
        tilPassword.setError(null);

        if (email.isEmpty()
                || !Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            tilEmail.setError(
                    "Enter a valid email address"
            );
            return;
        }

        if (password.isEmpty()) {

            tilPassword.setError(
                    "Enter your password"
            );
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        // Firebase verifies the entered credentials.
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {

                    // Navigate using Donor / NGO role.
                    SessionNavigator.openDashboard(this);
                })
                .addOnFailureListener(e -> {

                    resetLoginButton();

                    Toast.makeText(
                            this,
                            "Login failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void resetLoginButton() {

        btnLogin.setEnabled(true);
        btnLogin.setText("Log In");
    }
}
