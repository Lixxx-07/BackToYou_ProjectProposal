package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import java.util.List;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvName, tvEmail, tvStatReported, tvStatFound, tvStatReturned;
    private ImageView ivAvatar;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<String> pickAvatarLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    ivAvatar.setPadding(0, 0, 0, 0);
                    ivAvatar.setImageTintList(null);
                    ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    ivAvatar.setImageURI(uri);
                    prefs.edit().putString("USER_AVATAR", uri.toString()).apply();
                    Toast.makeText(this, "Profile photo updated!", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        NavHelper.setupBottomNav(this, "PROFILE");

        prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);

        ivAvatar = findViewById(R.id.ivProfileAvatar);
        tvName = findViewById(R.id.tvProfileName);
        tvEmail = findViewById(R.id.tvProfileEmail);
        tvStatReported = findViewById(R.id.tvStatReported);
        tvStatFound = findViewById(R.id.tvStatFound);
        tvStatReturned = findViewById(R.id.tvStatReturned);

        LinearLayout rowEditProfile = findViewById(R.id.rowEditProfile);
        LinearLayout rowNotifications = findViewById(R.id.rowNotifications);
        LinearLayout rowTerms = findViewById(R.id.rowTerms);
        AppCompatButton btnSignOut = findViewById(R.id.btnSignOut);

        loadUserProfile();

        ivAvatar.setOnClickListener(v -> pickAvatarLauncher.launch("image/*"));

        rowEditProfile.setOnClickListener(v -> showEditProfileDialog());

        rowNotifications.setOnClickListener(v -> showNotificationsDialog());

        rowTerms.setOnClickListener(v -> showTermsDialog());

        btnSignOut.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out of Back To You!?")
                .setPositiveButton("Sign Out", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    prefs.edit().clear().apply();
                    Intent intent = new Intent(this, SignInActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLiveStats();
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String name = prefs.getString("USER_NAME", "Student");
        String email = prefs.getString("USER_EMAIL", "student@hcdc.edu.ph");

        if (currentUser != null) {
            if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                name = currentUser.getDisplayName();
            }
            if (currentUser.getEmail() != null && !currentUser.getEmail().isEmpty()) {
                email = currentUser.getEmail();
            }
        }

        tvName.setText(name);
        tvEmail.setText(email);

        String avatarUri = prefs.getString("USER_AVATAR", "");
        if (!avatarUri.isEmpty()) {
            try {
                ivAvatar.setPadding(0, 0, 0, 0);
                ivAvatar.setImageTintList(null);
                ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ivAvatar.setImageURI(Uri.parse(avatarUri));
            } catch (Exception ignored) {}
        }
    }

    private void updateLiveStats() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String currentOwnerId = (currentUser != null)
                ? currentUser.getUid()
                : prefs.getString("USER_EMAIL", "");

        List<ReportStorage.ReportItem> reports = ReportStorage.getAllReports(this);
        int totalReported = 0;
        int totalFound = 0;
        int totalReturned = 0;

        for (ReportStorage.ReportItem item : reports) {
            if (currentOwnerId != null && !currentOwnerId.isEmpty() && currentOwnerId.equals(item.ownerId)) {
                totalReported++;
                if ("FOUND".equalsIgnoreCase(item.type)) totalFound++;
                if ("Resolved".equalsIgnoreCase(item.status)) totalReturned++;
            }
        }

        tvStatReported.setText(String.valueOf(totalReported));
        tvStatFound.setText(String.valueOf(totalFound));
        tvStatReturned.setText(String.valueOf(totalReturned));
    }

    private void showEditProfileDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        EditText etName = new EditText(this);
        etName.setHint("Full Name");
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        etName.setText(tvName.getText().toString());
        layout.addView(etName);

        EditText etEmail = new EditText(this);
        etEmail.setHint("HCDC Email");
        etEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etEmail.setText(tvEmail.getText().toString());
        layout.addView(etEmail);

        EditText etPhone = new EditText(this);
        etPhone.setHint("Phone Number (e.g., 0912 345 6789)");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setText(prefs.getString("USER_PHONE", ""));
        layout.addView(etPhone);

        new AlertDialog.Builder(this)
                .setTitle("Edit Profile & Contact Info")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = etName.getText().toString().trim();
                    String newEmail = etEmail.getText().toString().trim();
                    String newPhone = etPhone.getText().toString().trim();

                    if (newName.isEmpty() || newEmail.isEmpty()) {
                        Toast.makeText(this, "Name and email cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                    if (currentUser != null) {
                        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                .setDisplayName(newName)
                                .build();
                        currentUser.updateProfile(profileUpdates);
                    }

                    prefs.edit()
                            .putString("USER_NAME", newName)
                            .putString("USER_EMAIL", newEmail)
                            .putString("USER_PHONE", newPhone)
                            .apply();

                    tvName.setText(newName);
                    tvEmail.setText(newEmail);
                    Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showNotificationsDialog() {
        String[] items = {
                "Campus Lost Item Alerts",
                "Found Match Notifications",
                "Email Updates for My Reports"
        };
        boolean[] checked = {
                prefs.getBoolean("ALERT_LOST", true),
                prefs.getBoolean("ALERT_MATCH", true),
                prefs.getBoolean("ALERT_EMAIL", false)
        };

        new AlertDialog.Builder(this)
                .setTitle("Report Alerts & Notifications")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Save Preferences", (dialog, which) -> {
                    prefs.edit()
                            .putBoolean("ALERT_LOST", checked[0])
                            .putBoolean("ALERT_MATCH", checked[1])
                            .putBoolean("ALERT_EMAIL", checked[2])
                            .apply();
                    Toast.makeText(this, "Notification preferences saved!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showTermsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Terms of Service & Privacy Policy")
                .setMessage("Back To You! – HCDC Campus Lost & Found Network\n\n" +
                        "1. Campus Integrity: Only post genuine lost or found items within Holy Cross of Davao College.\n\n" +
                        "2. Safe Handover: Meet in public campus areas (Student Affairs Office, Main Lobby, or Library) when returning or claiming items.\n\n" +
                        "3. Privacy: Your HCDC email and contact details are only displayed on reports you submit so finders or owners can reach you.")
                .setPositiveButton("I Understand", null)
                .show();
    }
}