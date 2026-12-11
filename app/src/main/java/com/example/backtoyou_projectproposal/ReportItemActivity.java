package com.example.backtoyou_projectproposal;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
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
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import java.util.UUID;

public class ReportItemActivity extends AppCompatActivity {

    private String reportType = "LOST";
    private String currentStatus = "Active";
    private String pendingBy = "";
    private String savedImageUri = "";
    private String editingReportId = null;

    private ImageView ivPreview;
    private LinearLayout llPlaceholder;
    private TextView tabLost, tabFound;

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    ivPreview.setImageBitmap(bitmap);
                    ivPreview.setVisibility(View.VISIBLE);
                    llPlaceholder.setVisibility(View.GONE);
                    savedImageUri = saveBitmapToInternalStorage(bitmap);
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        java.io.InputStream is = getContentResolver().openInputStream(uri);
                        if (is != null) {
                            Bitmap bitmap = BitmapFactory.decodeStream(is);
                            is.close();
                            if (bitmap != null) {
                                ivPreview.setImageBitmap(bitmap);
                                ivPreview.setVisibility(View.VISIBLE);
                                llPlaceholder.setVisibility(View.GONE);
                                savedImageUri = saveBitmapToInternalStorage(bitmap);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_item);

        ivPreview = findViewById(R.id.ivItemPreview);
        llPlaceholder = findViewById(R.id.llUploadPlaceholder);
        tabLost = findViewById(R.id.tabLostItem);
        tabFound = findViewById(R.id.tabFoundItem);

        EditText etItemName = findViewById(R.id.etItemName);
        EditText etDescription = findViewById(R.id.etItemDescription);
        EditText etLocation = findViewById(R.id.etItemLocation);
        TextView tvDate = findViewById(R.id.tvDateSelected);
        EditText etContact = findViewById(R.id.etContactInfo);
        AppCompatButton btnSubmit = findViewById(R.id.btnSubmitReport);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        tabLost.setOnClickListener(v -> setReportType("LOST"));
        tabFound.setOnClickListener(v -> setReportType("FOUND"));

        editingReportId = getIntent().getStringExtra("EDIT_REPORT_ID");
        if (editingReportId != null) {
            ReportStorage.ReportItem existing = ReportStorage.getReportById(this, editingReportId);
            if (existing != null) {
                // If item is currently PENDING, default the edit tab to FOUND so the owner can easily confirm it
                if ("PENDING".equalsIgnoreCase(existing.type)) {
                    setReportType("FOUND");
                } else {
                    setReportType(existing.type);
                }
                currentStatus = existing.status;
                pendingBy = existing.pendingBy != null ? existing.pendingBy : "";
                etItemName.setText(existing.title);
                etDescription.setText(existing.description);
                etLocation.setText(existing.location);
                tvDate.setText(existing.date);
                tvDate.setTextColor(Color.WHITE);
                etContact.setText(existing.contact);
                savedImageUri = existing.imageUri;

                if (savedImageUri != null && !savedImageUri.isEmpty()) {
                    loadSafePreview(savedImageUri);
                }

                btnSubmit.setText("SAVE CHANGES");
            }
        }

        FrameLayout flUploadPhoto = findViewById(R.id.flUploadPhoto);
        flUploadPhoto.setOnClickListener(v -> {
            String[] options = {"Take Photo (Camera)", "Choose from Gallery"};
            new AlertDialog.Builder(this)
                    .setTitle("Upload Item Photo")
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) takePhotoLauncher.launch(null);
                        else pickGalleryLauncher.launch("image/*");
                    })
                    .show();
        });

        findViewById(R.id.llDatePicker).setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        tvDate.setText((month + 1) + "/" + dayOfMonth + "/" + year);
                        tvDate.setTextColor(Color.WHITE);
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        btnSubmit.setOnClickListener(v -> {
            String title = etItemName.getText().toString().trim();
            String desc = etDescription.getText().toString().trim();
            String location = etLocation.getText().toString().trim();
            String date = tvDate.getText().toString().trim();
            String contact = etContact.getText().toString().trim();

            if (title.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Please enter the item name and location", Toast.LENGTH_SHORT).show();
                return;
            }

            if (date.equals("Date Found / Lost")) {
                date = "Today";
            }

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
            String currentOwnerId = (user != null)
                    ? user.getUid()
                    : prefs.getString("USER_UID", prefs.getString("USER_EMAIL", "LOCAL_USER"));

            if (currentOwnerId == null || currentOwnerId.isEmpty()) {
                currentOwnerId = "LOCAL_USER";
            }

            if (editingReportId != null) {
                ReportStorage.ReportItem old = ReportStorage.getReportById(this, editingReportId);
                if (old != null && old.ownerId != null && !old.ownerId.isEmpty()) {
                    currentOwnerId = old.ownerId;
                }
                // Sync status when owner edits report between FOUND and LOST
                if ("FOUND".equalsIgnoreCase(reportType)) {
                    currentStatus = "Resolved";
                } else {
                    currentStatus = "Active";
                    pendingBy = "";
                }
            }

            String id = (editingReportId != null) ? editingReportId : UUID.randomUUID().toString();
            ReportStorage.ReportItem item = new ReportStorage.ReportItem(
                    id, currentOwnerId, pendingBy, reportType, title, desc, location, date, contact, currentStatus, savedImageUri
            );

            ReportStorage.addOrUpdateReport(this, item);
            Toast.makeText(this, editingReportId != null ? "Report updated!" : "Report added!", Toast.LENGTH_SHORT).show();

            if (editingReportId == null) {
                startActivity(new Intent(this, MyItemsActivity.class));
            }
            finish();
        });
    }

    private void loadSafePreview(String uriStr) {
        try {
            Uri uri = Uri.parse(uriStr);
            if ("file".equals(uri.getScheme())) {
                ivPreview.setImageURI(uri);
                ivPreview.setVisibility(View.VISIBLE);
                llPlaceholder.setVisibility(View.GONE);
            } else {
                InputStream is = getContentResolver().openInputStream(uri);
                if (is != null) {
                    Bitmap bmp = BitmapFactory.decodeStream(is);
                    is.close();
                    if (bmp != null) {
                        ivPreview.setImageBitmap(bmp);
                        ivPreview.setVisibility(View.VISIBLE);
                        llPlaceholder.setVisibility(View.GONE);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private void setReportType(String type) {
        reportType = type;
        if ("LOST".equals(type)) {
            tabLost.setBackgroundResource(R.drawable.btn_create_account_red);
            tabLost.setTextColor(Color.WHITE);
            tabFound.setBackground(null);
            tabFound.setTextColor(Color.parseColor("#9E9E9E"));
        } else {
            tabFound.setBackgroundResource(R.drawable.btn_create_account_red);
            tabFound.setTextColor(Color.WHITE);
            tabLost.setBackground(null);
            tabLost.setTextColor(Color.parseColor("#9E9E9E"));
        }
    }

    private String copyUriToInternalStorage(Uri sourceUri) {
        try {
            InputStream is = getContentResolver().openInputStream(sourceUri);
            if (is == null) return "";
            File file = new File(getFilesDir(), "img_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            fos.close();
            is.close();
            return Uri.fromFile(file).toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String saveBitmapToInternalStorage(Bitmap bitmap) {
        try {
            File file = new File(getFilesDir(), "img_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.close();
            return Uri.fromFile(file).toString();
        } catch (Exception e) {
            return "";
        }
    }
}