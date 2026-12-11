package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignInActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private static final String HCDC_DOMAIN = "@hcdc.edu.ph";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        mAuth = FirebaseAuth.getInstance();

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        AppCompatButton btnSignIn = findViewById(R.id.btnSignInSubmit);
        TextView tvSignUp = findViewById(R.id.tvSignUpPrompt);
        TextView tvForgot = findViewById(R.id.tvForgotPassword);

        setupTermsAndPrivacy();

        btnSignIn.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim().toLowerCase();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter your HCDC email and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // Enforce Holy Cross of Davao College email only
            if (!isValidHcdcEmail(email)) {
                etEmail.setError("Only official @hcdc.edu.ph accounts are allowed");
                etEmail.requestFocus();
                Toast.makeText(this, "Please use your @hcdc.edu.ph school email. Personal accounts are not allowed.", Toast.LENGTH_LONG).show();
                return;
            }

            btnSignIn.setEnabled(false);

            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        btnSignIn.setEnabled(true);
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);

                            String name = (user != null && user.getDisplayName() != null && !user.getDisplayName().isEmpty())
                                    ? user.getDisplayName()
                                    : "";

                            if (name.isEmpty()) {
                                if (email != null && email.contains("@")) {
                                    String prefix = email.substring(0, email.indexOf("@"));
                                    String[] parts = prefix.split("\\.");
                                    StringBuilder formattedName = new StringBuilder();
                                    for (String part : parts) {
                                        if (!part.isEmpty()) {
                                            formattedName.append(part.substring(0, 1).toUpperCase())
                                                    .append(part.substring(1))
                                                    .append(" ");
                                        }
                                    }
                                    name = formattedName.toString().trim();
                                } else {
                                    name = "Student";
                                }
                            }
                            prefs.edit()
                                    .putString("USER_UID", user != null ? user.getUid() : "")
                                    .putString("USER_NAME", name)
                                    .putString("USER_EMAIL", email)
                                    .apply();

                            Toast.makeText(this, "Sign In Successful!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(this, HomeActivity.class));
                            finish();
                        } else {
                            String errorMsg = task.getException() != null ? task.getException().getMessage() : "Authentication failed.";
                            Toast.makeText(this, "Sign In Failed: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        tvSignUp.setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class))
        );

        tvForgot.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim().toLowerCase();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your HCDC email above to reset password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidHcdcEmail(email)) {
                etEmail.setError("Only @hcdc.edu.ph accounts are allowed");
                etEmail.requestFocus();
                return;
            }

            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Password reset email sent to " + email, Toast.LENGTH_LONG).show();
                        } else {
                            String errorMsg = task.getException() != null ? task.getException().getMessage() : "Failed to send email.";
                            Toast.makeText(this, "Reset Failed: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    private void setupTermsAndPrivacy() {
        TextView tvTerms = findViewById(R.id.tvTerms);
        if (tvTerms == null) return;

        String fullText = "By continuing you agree to the Back to you!\nTerms of Service and Privacy Policy.";
        SpannableString spannable = new SpannableString(fullText);

        ClickableSpan termsSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showTermsDialog();
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(Color.parseColor("#3B82F6"));
                ds.setUnderlineText(true);
            }
        };

        ClickableSpan privacySpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showPrivacyDialog();
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(Color.parseColor("#3B82F6"));
                ds.setUnderlineText(true);
            }
        };

        int termsStart = fullText.indexOf("Terms of Service");
        if (termsStart >= 0) {
            int termsEnd = termsStart + "Terms of Service".length();
            spannable.setSpan(termsSpan, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        int privacyStart = fullText.indexOf("Privacy Policy");
        if (privacyStart >= 0) {
            int privacyEnd = privacyStart + "Privacy Policy".length();
            spannable.setSpan(privacySpan, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        tvTerms.setText(spannable);
        tvTerms.setMovementMethod(LinkMovementMethod.getInstance());
        tvTerms.setHighlightColor(Color.TRANSPARENT);
    }

    private void showTermsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Back To You! — Terms of Service")
                .setMessage("1. Campus Use Only\n" +
                        "Back To You! is exclusively for Holy Cross of Davao College (HCDC) students, faculty, and staff to report and recover lost or found items on campus.\n\n" +
                        "2. Accurate Reporting\n" +
                        "Users agree to submit truthful descriptions, locations, and photos. False claims, spam, or prank posts may result in account suspension.\n\n" +
                        "3. Safe Handover & Verification\n" +
                        "All high-value items (IDs, phones, wallets, laptops) must be verified with proof of ownership or turned over to the HCDC Student Affairs Office / Security Desk.")
                .setPositiveButton("I Understand", null)
                .show();
    }

    private void showPrivacyDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Back To You! — Privacy Policy")
                .setMessage("1. Information We Collect\n" +
                        "We collect your HCDC email address, display name, and report details (item photos, campus locations, and optional contact info) to help reunite owners with their belongings.\n\n" +
                        "2. How Your Data Is Used\n" +
                        "Your report details are visible to verified HCDC app users so finders and owners can coordinate returns. We never sell or share your personal data outside HCDC.\n\n" +
                        "3. Managing Your Reports\n" +
                        "You may edit, mark as resolved, or delete your submitted reports at any time directly inside the app.")
                .setPositiveButton("Close", null)
                .show();
    }

    private boolean isValidHcdcEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
                && email.endsWith(HCDC_DOMAIN)
                && email.indexOf("@") > 0;
    }
}