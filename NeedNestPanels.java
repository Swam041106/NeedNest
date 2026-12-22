
package com.example.neednest;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NeedNestPanels {

    protected final AppCompatActivity activity;
    protected final FirebaseFirestore db;
    protected final String uid;
    protected final LinearLayout panel;

    protected final List<ListenerRegistration> listeners =
            new ArrayList<>();

    protected int generation = 0;

    private static final int MUTED =
            Color.rgb(98, 117, 105);

    private final DonorFoodPanel donorFoodPanel;
    private final NgoFoodOffersPanel ngoFoodOffersPanel;
    private final NgoDirectoryPanel ngoDirectoryPanel;
    private final DonationHistoryPanel donationHistoryPanel;
    private final NgoLocationPanel ngoLocationPanel;
    private final ProfilePanel profilePanel;
    private final ImpactPanel impactPanel;

    public NeedNestPanels(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        this(activity, db, uid, panel, true);
    }

    protected NeedNestPanels(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel,
            boolean coordinator) {

        this.activity = activity;
        this.db = db;
        this.uid = uid;
        this.panel = panel;

        if (coordinator) {

            donorFoodPanel = new DonorFoodPanel(
                    activity, db, uid, panel);

            ngoFoodOffersPanel = new NgoFoodOffersPanel(
                    activity, db, uid, panel);

            ngoDirectoryPanel = new NgoDirectoryPanel(
                    activity, db, uid, panel);

            donationHistoryPanel = new DonationHistoryPanel(
                    activity, db, uid, panel);

            ngoLocationPanel = new NgoLocationPanel(
                    activity, db, uid, panel);

            profilePanel = new ProfilePanel(
                    activity, db, uid, panel);

            impactPanel = new ImpactPanel(
                    activity, db, uid, panel);

        } else {

            donorFoodPanel = null;
            ngoFoodOffersPanel = null;
            ngoDirectoryPanel = null;
            donationHistoryPanel = null;
            ngoLocationPanel = null;
            profilePanel = null;
            impactPanel = null;
        }
    }

    // Stop active Firebase listeners when
    // switching tabs or leaving a dashboard.
    public void stop() {

        generation++;

        for (ListenerRegistration listener : listeners) {
            listener.remove();
        }

        listeners.clear();

        if (donorFoodPanel != null) {

            donorFoodPanel.stop();
            ngoFoodOffersPanel.stop();
            ngoDirectoryPanel.stop();
            donationHistoryPanel.stop();
            ngoLocationPanel.stop();
            profilePanel.stop();
            impactPanel.stop();
        }
    }

    protected boolean active(int token) {

        return token == generation
                && !activity.isFinishing()
                && FirebaseAuth.getInstance()
                .getCurrentUser() != null
                && uid.equals(
                FirebaseAuth.getInstance()
                        .getCurrentUser()
                        .getUid());
    }

    protected int dp(int value) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density);
    }

    protected String safe(String value) {

        return value == null ? "" : value;
    }

    protected double number(
            DocumentSnapshot doc,
            String key) {

        Object value = doc.get(key);

        return value instanceof Number
                ? ((Number) value).doubleValue()
                : 0;
    }

    protected String fmt(double value) {

        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.format(
                Locale.US, "%.2f", value);
    }

    protected void toast(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // Different button colours for Donor and NGO.
    protected int primaryColor() {

        if (activity instanceof NgoDashboardActivity) {
            return Color.rgb(183, 79, 90);
        }

        return Color.rgb(0, 136, 186);
    }

    protected LinearLayout column() {

        LinearLayout layout =
                new LinearLayout(activity);

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        return layout;
    }

    protected TextView text(
            String value,
            int size,
            boolean bold) {

        TextView view = new TextView(activity);

        view.setText(value);
        view.setTextSize(size);

        view.setTextColor(
                bold ? primaryColor() : MUTED
        );

        view.setPadding(
                0, dp(5), 0, dp(5)
        );

        if (bold) {
            view.setTypeface(null, 1);
        }

        return view;
    }

    protected LinearLayout card(
            LinearLayout parent) {

        MaterialCardView card =
                new MaterialCardView(activity);

        card.setRadius(dp(14));
        card.setCardElevation(dp(2));

        if (activity instanceof NgoDashboardActivity) {
            card.setCardBackgroundColor(
                    Color.rgb(255, 247, 246));
        } else {
            card.setCardBackgroundColor(
                    Color.rgb(239, 249, 252));
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(10);

        parent.addView(card, params);

        LinearLayout body = column();

        body.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        card.addView(body);

        return body;
    }

    protected Button button(
            LinearLayout parent,
            String label,
            Runnable action) {

        Button button = new Button(activity);

        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);

        button.setBackgroundTintList(
                ColorStateList.valueOf(
                        primaryColor())
        );

        parent.addView(button);

        if (action != null) {
            button.setOnClickListener(
                    v -> action.run()
            );
        }

        return button;
    }

    protected EditText input(
            LinearLayout parent,
            String label,
            boolean numeric) {

        parent.addView(
                text(label, 12, true)
        );

        EditText input =
                new EditText(activity);

        input.setTextSize(13);
        input.setHint(label);

        if (numeric) {

            input.setInputType(
                    android.text.InputType.TYPE_CLASS_NUMBER
                            |
                            android.text.InputType
                                    .TYPE_NUMBER_FLAG_DECIMAL
            );
        }

        parent.addView(input);
        return input;
    }

    protected Spinner spinner(
            LinearLayout parent,
            String label,
            String[] options) {

        parent.addView(
                text(label, 12, true)
        );

        Spinner spinner =
                new Spinner(activity);

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        activity,
                        android.R.layout
                                .simple_spinner_dropdown_item,
                        options
                );

        spinner.setAdapter(adapter);
        parent.addView(spinner);

        return spinner;
    }

    protected void message(
            String title,
            String detail) {

        LinearLayout body = card(panel);

        body.addView(
                text(title, 15, true)
        );

        body.addView(
                text(detail, 12, false)
        );
    }

    protected void openDirections(String ngoId) {

        db.collection("ngoLocations")
                .document(ngoId)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) {
                        toast("NGO address not available");
                        return;
                    }

                    String address =
                            safe(doc.getString("address"))
                                    + ", "
                                    + safe(doc.getString("city"));

                    try {

                        String url =
                                "https://www.google.com/maps/search/"
                                        + "?api=1&query="
                                        + URLEncoder.encode(
                                        address, "UTF-8"
                                );

                        activity.startActivity(
                                new Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(url)
                                )
                        );

                    } catch (Exception e) {

                        toast("Unable to open Maps");
                    }
                })
                .addOnFailureListener(e ->
                        toast(safe(e.getMessage()))
                );
    }

    // ==============================
    // FEATURE DELEGATION
    // ==============================

    public void showDonorFoodForm() {
        stop();
        donorFoodPanel.showDonorFoodForm();
    }

    public void showNgoFoodOffers() {
        stop();
        ngoFoodOffersPanel.showNgoFoodOffers();
    }

    public void showNgoDirectory() {
        stop();
        ngoDirectoryPanel.showNgoDirectory();
    }

    public void showDonorHistory() {
        stop();
        donationHistoryPanel.showDonorHistory();
    }

    public void showNgoLocation() {
        stop();
        ngoLocationPanel.showNgoLocation();
    }

    public void showProfile() {
        stop();
        profilePanel.showProfile();
    }

    public void showNgoImpact() {
        stop();
        impactPanel.showNgoImpact();
    }

    public void showDonorImpact() {
        stop();
        impactPanel.showDonorImpact();
    }
}
