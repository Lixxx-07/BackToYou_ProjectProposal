package com.example.backtoyou_projectproposal;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportStorage {

    public static class ReportItem {
        public String id;
        public String ownerId;
        public String pendingBy;
        public String type;
        public String title;
        public String description;
        public String location;
        public String date;
        public String contact;
        public String status;
        public String imageUri;
        public long timestamp;

        public ReportItem(String id, String ownerId, String type, String title, String description,
                          String location, String date, String contact, String status, String imageUri) {
            this(id, ownerId, "", type, title, description, location, date, contact, status, imageUri);
        }

        public ReportItem(String id, String ownerId, String pendingBy, String type, String title, String description,
                          String location, String date, String contact, String status, String imageUri) {
            this.id = id;
            this.ownerId = ownerId;
            this.pendingBy = pendingBy != null ? pendingBy : "";
            this.type = type;
            this.title = title;
            this.description = description;
            this.location = location;
            this.date = date;
            this.contact = contact;
            this.status = status;
            this.imageUri = imageUri;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public interface OnReportsUpdatedListener {
        void onUpdated(List<ReportItem> reports);
    }

    private static final String PREF_NAME = "BTY_REPORTS_DB";
    private static final String KEY_LIST = "REPORTS_JSON";
    private static final String COLLECTION_REPORTS = "reports";
    private static final String TAG = "FIRESTORE_SYNC";

    public static ListenerRegistration listenToReports(Context context, OnReportsUpdatedListener listener) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        return db.collection(COLLECTION_REPORTS)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Listen failed: " + error.getMessage(), error);
                        Toast.makeText(context, "Firestore read error: " + error.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (snapshots == null) {
                        return;
                    }
                    List<ReportItem> cloudList = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        ReportItem item = new ReportItem(
                                doc.getId(),
                                doc.getString("ownerId") != null ? doc.getString("ownerId") : "SYSTEM",
                                doc.getString("pendingBy") != null ? doc.getString("pendingBy") : "",
                                doc.getString("type") != null ? doc.getString("type") : "LOST",
                                doc.getString("title") != null ? doc.getString("title") : "",
                                doc.getString("description") != null ? doc.getString("description") : "",
                                doc.getString("location") != null ? doc.getString("location") : "",
                                doc.getString("date") != null ? doc.getString("date") : "",
                                doc.getString("contact") != null ? doc.getString("contact") : "",
                                doc.getString("status") != null ? doc.getString("status") : "Active",
                                doc.getString("imageUri") != null ? doc.getString("imageUri") : ""
                        );
                        Long ts = doc.getLong("timestamp");
                        if (ts != null) item.timestamp = ts;
                        cloudList.add(item);
                    }
                    saveLocalCache(context, cloudList);
                    if (listener != null) {
                        listener.onUpdated(cloudList);
                    }
                });
    }

    public static List<ReportItem> getAllReports(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_LIST, null);
        List<ReportItem> list = new ArrayList<>();

        if (jsonStr == null) {
            return list;
        }

        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ReportItem item = new ReportItem(
                        o.optString("id"),
                        o.optString("ownerId", "SYSTEM"),
                        o.optString("pendingBy", ""),
                        o.optString("type"),
                        o.optString("title"),
                        o.optString("description"),
                        o.optString("location"),
                        o.optString("date"),
                        o.optString("contact"),
                        o.optString("status", "Active"),
                        o.optString("imageUri", "")
                );
                item.timestamp = o.optLong("timestamp", System.currentTimeMillis());
                list.add(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private static void saveLocalCache(Context context, List<ReportItem> list) {
        JSONArray arr = new JSONArray();
        try {
            for (ReportItem item : list) {
                JSONObject o = new JSONObject();
                o.put("id", item.id);
                o.put("ownerId", item.ownerId);
                o.put("pendingBy", item.pendingBy != null ? item.pendingBy : "");
                o.put("type", item.type);
                o.put("title", item.title);
                o.put("description", item.description);
                o.put("location", item.location);
                o.put("date", item.date);
                o.put("contact", item.contact);
                o.put("status", item.status);
                o.put("imageUri", item.imageUri);
                o.put("timestamp", item.timestamp);
                arr.put(o);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LIST, arr.toString())
                .apply();
    }

    public static void addOrUpdateReport(Context context, ReportItem item) {
        List<ReportItem> list = getAllReports(context);
        boolean updated = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(item.id)) {
                list.set(i, item);
                updated = true;
                break;
            }
        }
        if (!updated) {
            list.add(0, item);
        }
        saveLocalCache(context, list);

        Map<String, Object> data = new HashMap<>();
        data.put("ownerId", item.ownerId);
        data.put("pendingBy", item.pendingBy != null ? item.pendingBy : "");
        data.put("type", item.type);
        data.put("title", item.title);
        data.put("description", item.description);
        data.put("location", item.location);
        data.put("date", item.date);
        data.put("contact", item.contact);
        data.put("status", item.status);
        data.put("imageUri", item.imageUri);
        data.put("timestamp", item.timestamp);

        FirebaseFirestore.getInstance()
                .collection(COLLECTION_REPORTS)
                .document(item.id)
                .set(data)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Successfully synced report to Firestore: " + item.id);
                    Toast.makeText(context, "Synced to Cloud!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync report: " + e.getMessage(), e);
                    Toast.makeText(context, "Firestore error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    public static ReportItem getReportById(Context context, String id) {
        for (ReportItem item : getAllReports(context)) {
            if (item.id.equals(id)) return item;
        }
        return null;
    }

    public static void deleteReport(Context context, String id) {
        List<ReportItem> list = getAllReports(context);
        list.removeIf(item -> item.id.equals(id));
        saveLocalCache(context, list);

        FirebaseFirestore.getInstance()
                .collection(COLLECTION_REPORTS)
                .document(id)
                .delete()
                .addOnSuccessListener(unused -> Log.d(TAG, "Deleted report from Firestore: " + id))
                .addOnFailureListener(e -> Toast.makeText(context, "Firestore delete error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}