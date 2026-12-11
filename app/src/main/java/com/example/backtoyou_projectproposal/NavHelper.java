package com.example.backtoyou_projectproposal;

import android.app.Activity;
import android.content.Intent;
import android.widget.ImageView;

public class NavHelper {

    public static void setupBottomNav(Activity activity, String currentScreen) {
        ImageView navHome = activity.findViewById(R.id.navHome);
        ImageView navSearch = activity.findViewById(R.id.navSearch);
        ImageView navReport = activity.findViewById(R.id.navReport);
        ImageView navMyItems = activity.findViewById(R.id.navMyItems);
        ImageView navProfile = activity.findViewById(R.id.navProfile);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                if (!currentScreen.equals("HOME")) {
                    navigateTo(activity, HomeActivity.class);
                }
            });
        }

        if (navSearch != null) {
            navSearch.setOnClickListener(v -> {
                if (!currentScreen.equals("SEARCH")) {
                    navigateTo(activity, BrowseItemsActivity.class);
                }
            });
        }

        if (navReport != null) {
            navReport.setOnClickListener(v ->
                    activity.startActivity(new Intent(activity, ReportItemActivity.class))
            );
        }

        if (navMyItems != null) {
            navMyItems.setOnClickListener(v -> {
                if (!currentScreen.equals("MY_ITEMS")) {
                    navigateTo(activity, MyItemsActivity.class);
                }
            });
        }

        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                if (!currentScreen.equals("PROFILE")) {
                    navigateTo(activity, ProfileActivity.class);
                }
            });
        }
    }

    private static void navigateTo(Activity activity, Class<?> target) {
        Intent intent = new Intent(activity, target);
        intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0);
    }
}