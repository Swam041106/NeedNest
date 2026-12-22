
package com.example.neednest;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.DecimalFormat;

public class MyRequirementsActivity
        extends AppCompatActivity {

    private LinearLayout requirementsContainer;
    private TextView tvRequirementCount;

    private ListenerRegistration listener;

    private final DecimalFormat format =
            new DecimalFormat("#,##0.##");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_my_requirements);
        SessionNavigator.enableKeyboardHandling(this);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        requirementsContainer =
                findViewById(R.id.myRequirementsContainer);

        tvRequirementCount =
                findViewById(R.id.tvRequirementCount);

        String ngoId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        loadRequirements(ngoId);
    }

    private void loadRequirements(String ngoId) {

        tvRequirementCount.setText("Loading requirements...");

        listener = FirebaseFirestore.getInstance()
                .collection("requirements")
                .whereEqualTo("ngoId", ngoId)
                .limit(50)
                .addSnapshotListener((snapshot, error) -> {

                    requirementsContainer.removeAllViews();

                    if (error != null) {
                        tvRequirementCount.setText(
                                "Unable to load requirements");

                        Toast.makeText(this,
                                error.getMessage(),
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (snapshot == null || snapshot.isEmpty()) {
                        tvRequirementCount.setText(
                                "No requirements posted yet");

                        addEmptyMessage(
                                "Create your first requirement from the NGO dashboard.");
                        return;
                    }

                    tvRequirementCount.setText(
                            snapshot.size()
                                    + " requirement(s) found");

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        addRequirementCard(doc);
                    }
                });
    }

    private void addRequirementCard(DocumentSnapshot doc) {

        String item = safe(doc.getString("itemName"));
        String category = safe(doc.getString("category"));
        String unit = safe(doc.getString("unit"));
        String priority = safe(doc.getString("priority"));
        String description = safe(doc.getString("description"));

        double required = number(doc, "quantityRequired");
        double reserved = number(doc, "quantityReserved");
        double received = number(doc, "quantityReceived");

        double stillNeeded =
                Math.max(0, required - reserved - received);

        String progress;

        if (received >= required && required > 0) {
            progress = "Fulfilled";
        } else if (stillNeeded <= 0) {
            progress = "Fully Committed";
        } else {
            progress = "Open";
        }

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(14);
        card.setLayoutParams(params);

        card.setRadius(dp(14));
        card.setCardElevation(dp(3));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                dp(16), dp(14), dp(16), dp(14)
        );

        TextView title = new TextView(this);

        title.setText(item);
        title.setTextSize(20);
        title.setTypeface(null, 1);
        title.setTextColor(Color.rgb(36, 107, 89));

        content.addView(title);

        TextView details = new TextView(this);

        details.setText(
                "Category: " + category
                        + "\nPriority: " + priority
                        + "\nRequired: " + format.format(required) + " " + unit
                        + "\nReserved: " + format.format(reserved) + " " + unit
                        + "\nReceived: " + format.format(received) + " " + unit
                        + "\nStill needed: " + format.format(stillNeeded) + " " + unit
        );

        details.setTextSize(15);
        details.setTextColor(Color.DKGRAY);
        details.setPadding(0, dp(10), 0, dp(8));

        content.addView(details);

        TextView statusView = new TextView(this);

        statusView.setText("Progress: " + progress);
        statusView.setTextSize(15);
        statusView.setTypeface(null, 1);

        statusView.setTextColor(
                "Fulfilled".equals(progress)
                        ? Color.rgb(36, 107, 89)
                        : Color.rgb(160, 110, 35)
        );

        content.addView(statusView);

        if (!"-".equals(description)
                && !description.isEmpty()) {

            TextView desc = new TextView(this);

            desc.setText("Notes: " + description);
            desc.setTextSize(13);
            desc.setTextColor(Color.DKGRAY);
            desc.setPadding(0, dp(10), 0, 0);

            content.addView(desc);
        }

        card.addView(content);
        requirementsContainer.addView(card);
    }

    private void addEmptyMessage(String message) {

        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(15);
        text.setTextColor(Color.DKGRAY);
        text.setPadding(dp(8), dp(12), dp(8), dp(12));

        requirementsContainer.addView(text);
    }

    private double number(DocumentSnapshot doc, String field) {

        Object value = doc.get(field);

        return value instanceof Number
                ? ((Number) value).doubleValue()
                : 0;
    }

    private String safe(String value) {
        return value == null ? "-" : value;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {

        if (listener != null) {
            listener.remove();
        }

        super.onDestroy();
    }
}
