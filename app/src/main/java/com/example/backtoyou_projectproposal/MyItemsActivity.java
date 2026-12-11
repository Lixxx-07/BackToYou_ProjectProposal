package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MyItemsActivity extends AppCompatActivity {

    private LinearLayout llMyItemsContainer;
    private TextView tvEmptyMyItems;
    private TextView tabReports, tabResolved;
    private boolean showingResolvedOnly = false;

    private static final List<String> DEFAULT_DEMO_IDS = Arrays.asList("1", "2", "3", "4", "5", "6");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_items);

        NavHelper.setupBottomNav(this, "MY_ITEMS");

        tabReports = findViewById(R.id.tabMyReports);
        tabResolved = findViewById(R.id.tabResolved);
        llMyItemsContainer = findViewById(R.id.llMyItemsContainer);
        tvEmptyMyItems = findViewById(R.id.tvEmptyMyItems);

        tabReports.setOnClickListener(v -> {
            showingResolvedOnly = false;
            tabReports.setBackgroundResource(R.drawable.btn_create_account_red);
            tabReports.setTextColor(Color.WHITE);
            tabResolved.setBackground(null);
            tabResolved.setTextColor(Color.parseColor("#9E9E9E"));
            renderMyItems();
        });

        tabResolved.setOnClickListener(v -> {
            showingResolvedOnly = true;
            tabResolved.setBackgroundResource(R.drawable.btn_create_account_red);
            tabResolved.setTextColor(Color.WHITE);
            tabReports.setBackground(null);
            tabReports.setTextColor(Color.parseColor("#9E9E9E"));
            renderMyItems();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderMyItems();
    }

    private boolean isOwnedByCurrentUser(ReportStorage.ReportItem item) {
        if (item.ownerId == null || item.ownerId.isEmpty() || "SYSTEM".equalsIgnoreCase(item.ownerId)) {
            return false;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        String uid = (user != null) ? user.getUid() : prefs.getString("USER_UID", "");
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : prefs.getString("USER_EMAIL", "");

        return (!uid.isEmpty() && item.ownerId.equals(uid))
                || (!email.isEmpty() && item.ownerId.equalsIgnoreCase(email));
    }

    private boolean isMarkedPendingByCurrentUser(ReportStorage.ReportItem item) {
        if (item.pendingBy == null || item.pendingBy.isEmpty()) return false;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        String uid = (user != null) ? user.getUid() : prefs.getString("USER_UID", "");
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : prefs.getString("USER_EMAIL", "");

        return (!uid.isEmpty() && item.pendingBy.equals(uid))
                || (!email.isEmpty() && item.pendingBy.equalsIgnoreCase(email));
    }

    private void renderMyItems() {
        llMyItemsContainer.removeAllViews();

        List<ReportStorage.ReportItem> allReports = ReportStorage.getAllReports(this);
        List<ReportStorage.ReportItem> myReports = new ArrayList<>();

        for (ReportStorage.ReportItem item : allReports) {
            boolean isOwner = isOwnedByCurrentUser(item);
            boolean isPendingFinder = isMarkedPendingByCurrentUser(item);

            if (!isOwner && !isPendingFinder) {
                continue;
            }

            if (showingResolvedOnly) {
                boolean isResolved = "Resolved".equalsIgnoreCase(item.status) || "FOUND".equalsIgnoreCase(item.type);
                if (!isResolved) continue;
            }

            myReports.add(item);
        }

        if (myReports.isEmpty()) {
            tvEmptyMyItems.setVisibility(View.VISIBLE);
            tvEmptyMyItems.setText(showingResolvedOnly
                    ? "No resolved items yet."
                    : "No items reported yet.\nTap + below to report a lost or found item.");
            return;
        }

        tvEmptyMyItems.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (final ReportStorage.ReportItem item : myReports) {
            View card = inflater.inflate(R.layout.item_report_card, llMyItemsContainer, false);

            TextView tvBadge = card.findViewById(R.id.tvCardBadge);
            TextView tvTitle = card.findViewById(R.id.tvCardTitle);
            TextView tvSub = card.findViewById(R.id.tvCardSub);
            TextView tvStatusPill = card.findViewById(R.id.tvCardStatusPill);
            ImageView ivPhoto = card.findViewById(R.id.ivCardPhoto);
            ImageView ivMore = card.findViewById(R.id.ivCardMore);

            boolean isFound = "FOUND".equalsIgnoreCase(item.type) || "Resolved".equalsIgnoreCase(item.status);
            boolean isPending = "PENDING".equalsIgnoreCase(item.type) || "Pending".equalsIgnoreCase(item.status);

            // Top solid badge: Lost (red) or Found (green)
            if (isFound) {
                tvBadge.setText("Found");
                tvBadge.setBackgroundResource(R.drawable.bg_badge_found);
            } else {
                tvBadge.setText("Lost");
                tvBadge.setBackgroundResource(R.drawable.btn_create_account_red);
            }

            tvTitle.setText(item.title);
            tvSub.setText(item.location + " • " + item.date);

            // Bottom-right outlined pill: Active (green), Pending (orange), or Done (green)
            if (tvStatusPill != null) {
                tvStatusPill.setVisibility(View.VISIBLE);
                if (isFound) {
                    applyOutlinedPill(tvStatusPill, "Done", "#22C55E");
                } else if (isPending) {
                    applyOutlinedPill(tvStatusPill, "Pending", "#F59E0B");
                } else {
                    applyOutlinedPill(tvStatusPill, "Active", "#22C55E");
                }
            }

            loadSafeImage(ivPhoto, item.imageUri);

            if (ivMore != null) {
                ivMore.setOnClickListener(v -> showReportOptions(item));
            }
            card.setOnClickListener(v -> showReportOptions(item));

            llMyItemsContainer.addView(card);
        }
    }

    private void applyOutlinedPill(TextView tv, String label, String hexColor) {
        int color = Color.parseColor(hexColor);
        tv.setText(label);
        tv.setTextColor(color);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.TRANSPARENT);
        pill.setStroke(dpToPx(1), color);
        pill.setCornerRadius(dpToPx(50));
        tv.setBackground(pill);
    }

    private void loadSafeImage(ImageView ivPhoto, String imageUri) {
        if (imageUri != null && !imageUri.isEmpty()) {
            try {
                Uri uri = Uri.parse(imageUri);
                if ("file".equals(uri.getScheme())) {
                    ivPhoto.setImageURI(uri);
                } else {
                    InputStream is = getContentResolver().openInputStream(uri);
                    if (is != null) {
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        is.close();
                        if (bmp != null) {
                            ivPhoto.setImageBitmap(bmp);
                            return;
                        }
                    }
                    ivPhoto.setImageResource(R.drawable.bg_neon_waves);
                }
            } catch (Throwable ignored) {
                ivPhoto.setImageResource(R.drawable.bg_neon_waves);
            }
        } else {
            ivPhoto.setImageResource(R.drawable.bg_neon_waves);
        }
    }

    private void showReportOptions(final ReportStorage.ReportItem item) {
        boolean isOwner = isOwnedByCurrentUser(item);

        String[] options = isOwner
                ? new String[]{
                "Edit Report",
                "Confirm Found / Returned",
                "Unmark as Found (Not Found)",
                "Delete Report"
        }
                : new String[]{
                "Unmark as Found (Not Found)"
        };

        new AlertDialog.Builder(this)
                .setTitle(item.title)
                .setItems(options, (dialog, which) -> {
                    if (isOwner) {
                        if (which == 0) {
                            Intent intent = new Intent(this, ReportItemActivity.class);
                            intent.putExtra("EDIT_REPORT_ID", item.id);
                            startActivity(intent);
                        } else if (which == 1) {
                            item.type = "FOUND";
                            item.status = "Resolved";
                            ReportStorage.addOrUpdateReport(this, item);
                            renderMyItems();
                            Toast.makeText(this, "Done! Item marked as Found & Returned.", Toast.LENGTH_SHORT).show();
                        } else if (which == 2) {
                            item.type = "LOST";
                            item.status = "Active";
                            item.pendingBy = "";
                            if (DEFAULT_DEMO_IDS.contains(item.id)) {
                                item.ownerId = "SYSTEM";
                            }
                            ReportStorage.addOrUpdateReport(this, item);
                            renderMyItems();
                            Toast.makeText(this, "Unmarked — set back to Active", Toast.LENGTH_SHORT).show();
                        } else if (which == 3) {
                            ReportStorage.deleteReport(this, item.id);
                            renderMyItems();
                            Toast.makeText(this, "Report deleted", Toast.LENGTH_SHORT).show();
                        }
                    } else if (which == 0) {
                        item.type = "LOST";
                        item.status = "Active";
                        item.pendingBy = "";
                        if (DEFAULT_DEMO_IDS.contains(item.id)) {
                            item.ownerId = "SYSTEM";
                        }
                        ReportStorage.addOrUpdateReport(this, item);
                        renderMyItems();
                        Toast.makeText(this, "Unmarked — set back to Active", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}