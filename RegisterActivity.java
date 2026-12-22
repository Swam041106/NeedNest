
package com.example.neednest;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class RegisterActivity extends AppCompatActivity {

    // One-time data returned to LoginActivity.
    public static final String EXTRA_NEW_EMAIL =
            "com.example.neednest.NEW_EMAIL";

    public static final String EXTRA_NEW_PASSWORD =
            "com.example.neednest.NEW_PASSWORD";

    private TextInputLayout tilName;
    private TextInputLayout tilPhone;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirm;

    private TextInputEditText etName;
    private TextInputEditText etPhone;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;

    private RadioGroup rgRole;
    private Button btnRegister;
    private TextView tvLogin;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_register);

        // Keep the selected input visible above keyboard.
        SessionNavigator.enableKeyboardHandling(this);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tilName = findViewById(R.id.tilName);
        tilPhone = findViewById(R.id.tilPhone);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirm = findViewById(R.id.tilConfirm);

        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);

        rgRole = findViewById(R.id.rgRole);

        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(
                v -> attemptRegister()
        );

        // Return to the existing login form.
        tvLogin.setOnClickListener(v -> finish());
    }

    // =========================================
    // GET FIELD TEXT
    // =========================================

    private String text(TextInputEditText editText) {

        return editText.getText() == null
                ? ""
                : editText.getText().toString().trim();
    }

    // Do not trim passwords.
    private String passwordText(TextInputEditText editText) {

        return editText.getText() == null
                ? ""
                : editText.getText().toString();
    }

    private String selectedRole() {

        if (rgRole.getCheckedRadioButtonId()
                == R.id.rbNgo) {

            return "NGO";
        }

        return "DONOR";
    }

    private void setLoading(boolean loading) {

        btnRegister.setEnabled(!loading);

        btnRegister.setText(
                loading
                        ? "Creating account..."
                        : "Create Account"
        );
    }

    // =========================================
    // VALIDATE REGISTRATION
    // =========================================

    private void attemptRegister() {

        String name = text(etName);
        String phone = text(etPhone);
        String email = text(etEmail);

        String password = passwordText(etPassword);
        String confirm = passwordText(etConfirm);

        tilName.setError(null);
        tilPhone.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirm.setError(null);

        if (name.isEmpty()) {

            tilName.setError("Name is required");
            return;
        }

        if (phone.length() < 10) {

            tilPhone.setError(
                    "Enter a valid phone number"
            );
            return;
        }

        if (email.isEmpty()
                || !Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            tilEmail.setError(
                    "Enter a valid email address"
            );
            return;
        }

        if (password.length() < 6) {

            tilPassword.setError(
                    "Password must be at least 6 characters"
            );
            return;
        }

        if (!password.equals(confirm)) {

            tilConfirm.setError(
                    "Passwords do not match"
            );
            return;
        }

        setLoading(true);

        String role = selectedRole();

        // =====================================
        // CREATE FIREBASE AUTH ACCOUNT
        // =====================================

        auth.createUserWithEmailAndPassword(
                email,
                password
        ).addOnSuccessListener(result -> {

            FirebaseUser user = result.getUser();

            if (user == null) {

                setLoading(false);

                Toast.makeText(
                        this,
                        "Unable to create account",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            saveProfile(
                    user,
                    name,
                    phone,
                    email,
                    password,
                    role
            );

        }).addOnFailureListener(e -> {

            setLoading(false);

            if (e instanceof
                    FirebaseAuthUserCollisionException) {

                tilEmail.setError(
                        "This email is already registered"
                );

            } else {

                Toast.makeText(
                        this,
                        "Registration failed: "
                                + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // =========================================
    // SAVE USER PROFILE
    // =========================================

    private void saveProfile(
            FirebaseUser user,
            String name,
            String phone,
            String email,
            String password,
            String role) {

        // Existing project UserModel.
        UserModel model = new UserModel(
                user.getUid(),
                name,
                phone,
                email,
                role
        );

        db.collection("users")
                .document(user.getUid())
                .set(model)
                .addOnSuccessListener(unused -> {

                    // Firebase automatically signs in
                    // newly registered users.
                    // Sign out so they can use Login.
                    auth.signOut();

                    // Return email and password only
                    // to the LoginActivity that opened
                    // this registration screen.
                    Intent resultData = new Intent();

                    resultData.putExtra(
                            EXTRA_NEW_EMAIL,
                            email
                    );

                    resultData.putExtra(
                            EXTRA_NEW_PASSWORD,
                            password
                    );

                    setResult(RESULT_OK, resultData);

                    // Clear registration password fields.
                    etPassword.setText("");
                    etConfirm.setText("");

                    // Return to LoginActivity.
                    finish();
                })
                .addOnFailureListener(e -> {

                    setLoading(false);

                    // Preserve original rollback behavior.
                    user.delete();

                    Toast.makeText(
                            this,
                            "Could not save user profile: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
