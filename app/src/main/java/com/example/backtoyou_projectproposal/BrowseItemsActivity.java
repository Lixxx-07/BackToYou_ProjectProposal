package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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

public class BrowseItemsActivity extends AppCompatActivity {

    private LinearLayout llGridContainer;
    private TextView chipAll, chipElectronics, chipAccessories, chipOthers;
    private EditText etSearch;

    private String selectedCategory = "ALL";
    private String selectedTypeFilter = "ALL";
    private static final List<String> DEFAULT_DEMO_IDS = Arrays.asList("1", "2", "3", "4", "5", "6");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse_items);

        NavHelper.setupBottomNav(this, "SEARCH");

        llGridContainer = findViewById(R.id.llBrowseGridContainer);
        etSearch = findViewById(R.id.etBrowseSearch);
        ImageView ivFilterMenu = findViewById(R.id.ivFilterMenu);

        chipAll = findViewById(R.id.chipAll);
        chipElectronics = findViewById(R.id.chipElectronics);
        chipAccessories = findViewById(R.id.chipAccessories);
        chipOthers = findViewById(R.id.chipOthers);

        chipAll.setOnClickListener(v -> selectChip(chipAll, "ALL"));
        chipElectronics.setOnClickListener(v -> selectChip(chipElectronics, "ELECTRONICS"));
        chipAccessories.setOnClickListener(v -> selectChip(chipAccessories, "ACCESSORIES"));
        chipOthers.setOnClickListener(v -> selectChip(chipOthers, "OTHERS"));

        ivFilterMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            popup.getMenu().add(0, 1, 0, "Show All Reports");
            popup.getMenu().add(0, 2, 1, "Lost Items Only");
            popup.getMenu().add(0, 3, 2, "Found Items Only");
            popup.getMenu().add(0, 4, 3, "Pending Items Only");

            popup.setOnMenuItemClickListener(menuItem -> {
                if (menuItem.getItemId() == 1) selectedTypeFilter = "ALL";
                else if (menuItem.getItemId() == 2) selectedTypeFilter = "LOST";
                else if (menuItem.getItemId() == 3) selectedTypeFilter = "FOUND";
                else if (menuItem.getItemId() == 4) selectedTypeFilter = "PENDING";
                renderFilteredGrid();
                return true;
            });
            popup.show();
        });

        String query = getIntent().getStringExtra("SEARCH_QUERY");
        if (query != null) {
            etSearch.setText(query);
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                renderFilteredGrid();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderFilteredGrid();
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

    private void selectChip(TextView selected, String category) {
        selectedCategory = category;
        TextView[] chips = {chipAll, chipElectronics, chipAccessories, chipOthers};
        for (TextView chip : chips) {
            chip.setBackgroundResource(R.drawable.bg_dark_card);
            chip.setTextColor(Color.parseColor("#9E9E9E"));
        }
        selected.setBackgroundResource(R.drawable.btn_create_account_red);
        selected.setTextColor(Color.WHITE);
        renderFilteredGrid();
    }

    private void renderFilteredGrid() {
        llGridContainer.removeAllViews();
        List<ReportStorage.ReportItem> allItems = ReportStorage.getAllReports(this);
        List<ReportStorage.ReportItem> filtered = new ArrayList<>();
        String q = etSearch.getText().toString().toLowerCase().trim();

        for (ReportStorage.ReportItem item : allItems) {
            if (!canCurrentUserSeePendingItem(item)) {
                continue;
            }

            if (!selectedTypeFilter.equals("ALL") && !item.type.equalsIgnoreCase(selectedTypeFilter)) {
                continue;
            }

            String titleLower = item.title.toLowerCase();
            if (selectedCategory.equals("ELECTRONICS") &&
                    !(titleLower.contains("phone") || titleLower.contains("earbud") || titleLower.contains("laptop") || titleLower.contains("charger"))) {
                continue;
            }
            if (selectedCategory.equals("ACCESSORIES") &&
                    !(titleLower.contains("wallet") || titleLower.contains("watch") || titleLower.contains("bag") || titleLower.contains("id") || titleLower.contains("glass"))) {
                continue;
            }
            if (selectedCategory.equals("OTHERS") &&
                    (titleLower.contains("phone") || titleLower.contains("earbud") || titleLower.contains("wallet") || titleLower.contains("watch"))) {
                continue;
            }
            if (!q.isEmpty() &&
                    !titleLower.contains(q) &&
                    !item.location.toLowerCase().contains(q) &&
                    !item.description.toLowerCase().contains(q)) {
                continue;
            }

            filtered.add(item);
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < filtered.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            if (i > 0) rowParams.topMargin = dpToPx(14);
            row.setLayoutParams(rowParams);

            View leftCard = createBrowseCard(inflater, filtered.get(i));
            LinearLayout.LayoutParams leftParams = (LinearLayout.LayoutParams) leftCard.getLayoutParams();
            leftParams.rightMargin = dpToPx(7);
            row.addView(leftCard);

            if (i + 1 < filtered.size()) {
                View rightCard = createBrowseCard(inflater, filtered.get(i + 1));
                LinearLayout.LayoutParams rightParams = (LinearLayout.LayoutParams) rightCard.getLayoutParams();
                rightParams.leftMargin = dpToPx(7);
                row.addView(rightCard);
            } else {
                View spacer = new View(this);
                LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(0, 1, 1f);
                spacerParams.leftMargin = dpToPx(7);
                row.addView(spacer, spacerParams);
            }

            llGridContainer.addView(row);
        }
    }

    private View createBrowseCard(LayoutInflater inflater, final ReportStorage.ReportItem item) {
        View card = inflater.inflate(R.layout.item_browse_card, llGridContainer, false);

        TextView tvBadge = card.findViewById(R.id.tvBrowseBadge);
        TextView tvTitle = card.findViewById(R.id.tvBrowseTitle);
        TextView tvSub = card.findViewById(R.id.tvBrowseSub);
        ImageView ivPhoto = card.findViewById(R.id.ivBrowsePhoto);
        ImageView ivMore = card.findViewById(R.id.ivBrowseMore);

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
        tvSub.setText(item.location + " • " + item.date);

        loadSafeImage(ivPhoto, item.imageUri);

        if (ivMore != null) {
            ivMore.setVisibility(View.VISIBLE);
            ivMore.setOnClickListener(v -> showItemOptions(item));
        }

        card.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("[" + item.type + "] " + item.title)
                .setMessage("Location: " + item.location +
                        "\nDate: " + item.date +
                        "\nStatus: " + item.status +
                        "\n\nDescription:\n" + (item.description.isEmpty() ? "No description provided." : item.description) +
                        "\n\nContact:\n" + (item.contact.isEmpty() ? "Visit HCDC Student Affairs Office" : item.contact))
                .setPositiveButton("Close", null)
                .show());

        return card;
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

    private void showItemOptions(final ReportStorage.ReportItem item) {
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
                            renderFilteredGrid();
                            Toast.makeText(this, "Confirmed as FOUND!", Toast.LENGTH_SHORT).show();
                        } else if (which == 2) {
                            markItemAsPending(item);
                        } else if (which == 3) {
                            unmarkItemAsFound(item);
                        } else if (which == 4) {
                            ReportStorage.deleteReport(this, item.id);
                            renderFilteredGrid();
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
        renderFilteredGrid();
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
        renderFilteredGrid();
        Toast.makeText(this, "Unmarked — set back to LOST (Not Found)", Toast.LENGTH_SHORT).show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}