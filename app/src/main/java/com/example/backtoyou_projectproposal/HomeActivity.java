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
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private LinearLayout llLatestContainer;
    private static final List<String> DEFAULT_DEMO_IDS = Arrays.asList("1", "2", "3", "4", "5", "6");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        NavHelper.setupBottomNav(this, "HOME");

        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        String fullName = prefs.getString("USER_NAME", "Student");
        String firstName = fullName.contains(" ") ? fullName.substring(0, fullName.indexOf(" ")) : fullName;

        TextView tvGreeting = findViewById(R.id.tvGreeting);
        tvGreeting.setText("Hello, " + firstName + "!");

        llLatestContainer = findViewById(R.id.llLatestReportsContainer);

        findViewById(R.id.btnReportItem).setOnClickListener(v ->
                startActivity(new Intent(this, ReportItemActivity.class))
        );

        findViewById(R.id.btnBrowseItems).setOnClickListener(v ->
                startActivity(new Intent(this, BrowseItemsActivity.class))
        );

        findViewById(R.id.tvSeeAll).setOnClickListener(v ->
                startActivity(new Intent(this, BrowseItemsActivity.class))
        );

        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                Intent intent = new Intent(this, BrowseItemsActivity.class);
                intent.putExtra("SEARCH_QUERY", etSearch.getText().toString());
                startActivity(intent);
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLatestReports();
    }

    private String getCurrentOwnerId() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        if (user != null) return user.getUid();
        String savedUid = prefs.getString("USER_UID", "");
        if (!savedUid.isEmpty()) return savedUid;
        return prefs.getString("USER_EMAIL", "");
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

    private boolean canCurrentUserSeePendingItem(ReportStorage.ReportItem item) {
        if (!"PENDING".equalsIgnoreCase(item.type)) {
            return true;
        }
        if (isOwnedByCurrentUser(item)) {
            return true;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        String uid = (user != null) ? user.getUid() : prefs.getString("USER_UID", "");
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : prefs.getString("USER_EMAIL", "");

        return item.pendingBy != null && !item.pendingBy.isEmpty()
                && ((!uid.isEmpty() && item.pendingBy.equals(uid))
                || (!email.isEmpty() && item.pendingBy.equalsIgnoreCase(email)));
    }

    private void loadLatestReports() {
        llLatestContainer.removeAllViews();
        List<ReportStorage.ReportItem> reports = ReportStorage.getAllReports(this);

        LayoutInflater inflater = LayoutInflater.from(this);

        for (final ReportStorage.ReportItem item : reports) {
            if (!canCurrentUserSeePendingItem(item)) {
                continue;
            }

            View card = inflater.inflate(R.layout.item_report_card, llLatestContainer, false);

            TextView tvBadge = card.findViewById(R.id.tvCardBadge);
            TextView tvTitle = card.findViewById(R.id.tvCardTitle);
            TextView tvSub = card.findViewById(R.id.tvCardSub);
            ImageView ivPhoto = card.findViewById(R.id.ivCardPhoto);
            ImageView ivMore = card.findViewById(R.id.ivCardMore);

            tvBadge.setText(item.type);
            if ("FOUND".equalsIgnoreCase(item.type)) {
                tvBadge.setBackgroundResource(R.drawable.bg_badge_found);
            } else if ("PENDING".equalsIgnoreCase(item.type)) {
                GradientDrawable pendingBg = new GradientDrawable();
                pendingBg.setColor(Color.parseColor("#FF6D00"));
                pendingBg.setCornerRadius(dpToPx(6));
                tvBadge.setBackground(pendingBg);
            } else {
                tvBadge.setBackgroundResource(R.drawable.btn_create_account_red);
            }

            tvTitle.setText(item.title);
            tvSub.setText(item.location + " • " + item.date + " (" + item.status + ")");

            loadSafeImage(ivPhoto, item.imageUri);

            if (ivMore != null) {
                ivMore.setVisibility(View.VISIBLE);
                ivMore.setOnClickListener(v -> showReportOptions(item));
            }
            card.setOnClickListener(v -> showReportOptions(item));

            llLatestContainer.addView(card);
        }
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
                "Mark as Pending Found",
                "Unmark as Found (Not Found)",
                "Delete Report"
        }
                : new String[]{
                "Mark as Found / Returned (Pending)",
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
                            loadLatestReports();
                            Toast.makeText(this, "Confirmed as FOUND!", Toast.LENGTH_SHORT).show();
                        } else if (which == 2) {
                            markItemAsPending(item);
                        } else if (which == 3) {
                            unmarkItemAsFound(item);
                        } else if (which == 4) {
                            ReportStorage.deleteReport(this, item.id);
                            loadLatestReports();
                            Toast.makeText(this, "Report deleted", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        if (which == 0) {
                            markItemAsPending(item);
                        } else if (which == 1) {
                            unmarkItemAsFound(item);
                        }
                    }
                })
                .show();
    }

    private void markItemAsPending(ReportStorage.ReportItem item) {
        item.type = "PENDING";
        item.status = "Pending";
        item.pendingBy = getCurrentOwnerId();
        ReportStorage.addOrUpdateReport(this, item);
        loadLatestReports();
        Toast.makeText(this, "Marked as PENDING — awaiting owner confirmation!", Toast.LENGTH_SHORT).show();
    }

    private void unmarkItemAsFound(ReportStorage.ReportItem item) {
        item.type = "LOST";
        item.status = "Active";
        item.pendingBy = "";
        if (DEFAULT_DEMO_IDS.contains(item.id)) {
            item.ownerId = "SYSTEM";
        }
        ReportStorage.addOrUpdateReport(this, item);
        loadLatestReports();
        Toast.makeText(this, "Unmarked — set back to LOST (Not Found)", Toast.LENGTH_SHORT).show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}