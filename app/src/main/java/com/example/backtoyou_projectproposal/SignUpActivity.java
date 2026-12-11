package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignUpActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private static final String HCDC_DOMAIN = "@hcdc.edu.ph";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        mAuth = FirebaseAuth.getInstance();

        EditText etName = findViewById(R.id.etFullName);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        AppCompatButton btnCreate = findViewById(R.id.btnCreateAccountSubmit);
        TextView tvSignIn = findViewById(R.id.tvSignInPrompt);

        btnCreate.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim().toLowerCase();
            String password = etPassword.getText().toString().trim();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidHcdcEmail(email)) {
                etEmail.setError("Only official @hcdc.edu.ph accounts are allowed");
                etEmail.requestFocus();
                Toast.makeText(this, "Registration requires an official @hcdc.edu.ph email. Personal accounts are not allowed.", Toast.LENGTH_LONG).show();
                return;
            }

            if (password.length() < 6) {
                etPassword.setError("Minimum 6 characters");
                Toast.makeText(this, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show();
                return;
            }

            btnCreate.setEnabled(false);

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        btnCreate.setEnabled(true);
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build();
                                user.updateProfile(profileUpdates);
                            }

                            getSharedPreferences("BTY_PREFS", MODE_PRIVATE).edit()
                                    .putString("USER_UID", user != null ? user.getUid() : "")
                                    .putString("USER_NAME", name)
                                    .putString("USER_EMAIL", email)
                                    .apply();

                            Toast.makeText(this, "Account created! Welcome, " + name, Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(this, HomeActivity.class));
                            finishAffinity();
                        } else {
                            String errorMsg = task.getException() != null ? task.getException().getMessage() : "Authentication failed.";
                            Toast.makeText(this, "Sign Up Failed: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        tvSignIn.setOnClickListener(v -> finish());
    }

    private boolean isValidHcdcEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
                && email.endsWith(HCDC_DOMAIN)
                && email.indexOf("@") > 0;
    }
}