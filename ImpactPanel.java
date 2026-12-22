
package com.example.neednest;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ImpactPanel extends NeedNestPanels {

    public ImpactPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    // =====================================
    // DONOR IMPACT
    // =====================================

    @Override
    public void showDonorImpact() {
        loadImpact(false);
    }

    // =====================================
    // NGO IMPACT
    // =====================================

    @Override
    public void showNgoImpact() {
        loadImpact(true);
    }

    // =====================================
    // FETCH REAL-TIME DATA
    // =====================================

    private void loadImpact(boolean isNgo) {

        stop();
        panel.removeAllViews();

        final int token = generation;

        final List<DocumentSnapshot> regular =
                new ArrayList<>();

        final List<DocumentSnapshot> food =
                new ArrayList<>();

        final List<DocumentSnapshot> requirements =
                new ArrayList<>();

        final boolean[] loaded = {
                false,
                false,
                !isNgo
        };

        final String[] errors = {
                null,
                null,
                null
        };

        String userField =
                isNgo ? "ngoId" : "donorId";

        Runnable render = () -> {

            if (!active(token)) return;

            panel.removeAllViews();

            if (errors[0] != null
                    || errors[1] != null
                    || errors[2] != null) {

                String error = errors[0] != null
                        ? errors[0]
                        : errors[1] != null
                          ? errors[1]
                          : errors[2];

                message(
                        "Unable to load Impact",
                        error
                );

                return;
            }

            if (!loaded[0]
                    || !loaded[1]
                    || !loaded[2]) {

                message(
                        "Loading Impact",
                        "Calculating your donation statistics..."
                );

                return;
            }

            drawImpact(
                    isNgo,
                    regular,
                    food,
                    requirements
            );
        };

        render.run();

        // REGULAR DONATIONS
        listeners.add(
                db.collection("donations")
                        .whereEqualTo(userField, uid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            loaded[0] = true;
                            errors[0] = error == null
                                    ? null
                                    : error.getMessage();

                            regular.clear();

                            if (snapshot != null) {
                                regular.addAll(
                                        snapshot.getDocuments()
                                );
                            }

                            render.run();
                        })
        );

        // DIRECT FOOD DONATIONS
        listeners.add(
                db.collection("foodDonations")
                        .whereEqualTo(userField, uid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            loaded[1] = true;
                            errors[1] = error == null
                                    ? null
                                    : error.getMessage();

                            food.clear();

                            if (snapshot != null) {
                                food.addAll(
                                        snapshot.getDocuments()
                                );
                            }

                            render.run();
                        })
        );

        // NGO REQUIREMENTS
        if (isNgo) {

            listeners.add(
                    db.collection("requirements")
                            .whereEqualTo("ngoId", uid)
                            .addSnapshotListener((snapshot, error) -> {

                                if (!active(token)) return;

                                loaded[2] = true;
                                errors[2] = error == null
                                        ? null
                                        : error.getMessage();

                                requirements.clear();

                                if (snapshot != null) {
                                    requirements.addAll(
                                            snapshot.getDocuments()
                                    );
                                }

                                render.run();
                            })
            );
        }
    }

    // =====================================
    // DRAW THE IMPACT DASHBOARD
    // =====================================

    private void drawImpact(
            boolean isNgo,
            List<DocumentSnapshot> regular,
            List<DocumentSnapshot> food,
            List<DocumentSnapshot> requirements) {

        int pending = 0;
        int accepted = 0;
        int received = 0;
        int rejected = 0;

        List<DocumentSnapshot> all =
                new ArrayList<>();

        all.addAll(regular);
        all.addAll(food);

        for (DocumentSnapshot doc : all) {

            String status =
                    safe(doc.getString("status"));

            switch (status) {

                case "pending":
                    pending++;
                    break;

                case "accepted":
                    accepted++;
                    break;

                case "received":
                    received++;
                    break;

                case "rejected":
                    rejected++;
                    break;
            }
        }

        int total = all.size();

        // Separate progress: acceptance and delivery.
        int processed = accepted + received + rejected;

        int processingPercent = total == 0
                ? 0
                : Math.round(100f * processed / total);

        int completionPercent = total == 0
                ? 0
                : Math.round(100f * received / total);

        LinearLayout summary = card(panel);

        summary.addView(
                text(
                        isNgo
                                ? "Your NGO Impact"
                                : "Your Giving Impact",
                        19,
                        true
                )
        );

        summary.addView(
                text(
                        isNgo
                                ? "Live donation activity received by your NGO"
                                : "Live progress of your donation offers",
                        12,
                        false
                )
        );

        // TOTAL OFFERS
        addLargeStat(
                summary,
                String.valueOf(total),
                isNgo
                        ? "Donation offers received"
                        : "Total donation offers"
        );

        // COLOURED STATUS CARDS
        LinearLayout firstRow = new LinearLayout(activity);
        firstRow.setOrientation(LinearLayout.HORIZONTAL);
        summary.addView(firstRow);

        addStatusCard(
                firstRow,
                "Pending",
                pending,
                0xFFFFF1D9,
                0xFF91651E
        );

        addStatusCard(
                firstRow,
                "Accepted",
                accepted,
                0xFFDFF4F1,
                0xFF087D83
        );

        LinearLayout secondRow = new LinearLayout(activity);
        secondRow.setOrientation(LinearLayout.HORIZONTAL);
        summary.addView(secondRow);

        addStatusCard(
                secondRow,
                "Received",
                received,
                0xFFDDF2E7,
                0xFF216C4F
        );

        addStatusCard(
                secondRow,
                "Rejected",
                rejected,
                0xFFFFE3E8,
                0xFFAC485B
        );

        // COMPLETION PROGRESS
        summary.addView(
                text(
                        "Successfully received: "
                                + completionPercent + "%",
                        15,
                        true
                )
        );

        addProgressBar(
                summary,
                completionPercent
        );

        summary.addView(
                text(
                        received + " out of " + total
                                + " donation offers have been marked Received.",
                        12,
                        false
                )
        );

        // PROCESSING PROGRESS
        summary.addView(
                text(
                        "Offers reviewed: "
                                + processingPercent + "%",
                        14,
                        true
                )
        );

        addProgressBar(
                summary,
                processingPercent
        );

        summary.addView(
                text(
                        "Accepted donations count as completed "
                                + "only after the NGO confirms receipt.",
                        12,
                        false
                )
        );

        // DONATION BREAKDOWN
        LinearLayout breakdown = card(panel);

        breakdown.addView(
                text(
                        "Donation Breakdown",
                        16,
                        true
                )
        );

        breakdown.addView(
                text(
                        "NGO requirement donations: "
                                + regular.size()
                                + "\nDirect food offers: "
                                + food.size(),
                        13,
                        false
                )
        );

        // USEFUL MESSAGE IF NOTHING IS RECEIVED YET
        if (total > 0 && received == 0) {

            LinearLayout note = card(panel);

            note.addView(
                    text(
                            "Why is completion 0%?",
                            15,
                            true
                    )
            );

            note.addView(
                    text(
                            "You have " + accepted
                                    + " accepted offer(s), but none "
                                    + "has been marked Received yet.\n\n"
                                    + "After the NGO receives a donation, "
                                    + "it must select Mark as Received. "
                                    + "The statistics will then update automatically.",
                            12,
                            false
                    )
            );
        }

        if (total == 0) {

            message(
                    "No donations recorded yet",
                    isNgo
                            ? "New donor offers will appear here."
                            : "Start by offering a donation to an NGO."
            );
        }

        // ADDITIONAL NGO REQUIREMENT IMPACT
        if (isNgo) {

            drawRequirements(requirements);
        }
    }

    // =====================================
    // NGO REQUIREMENT FULFILMENT
    // =====================================

    private void drawRequirements(
            List<DocumentSnapshot> requirements) {

        LinearLayout overview = card(panel);

        overview.addView(
                text(
                        "Requirement Fulfilment",
                        17,
                        true
                )
        );

        overview.addView(
                text(
                        "Requirements posted: "
                                + requirements.size(),
                        13,
                        false
                )
        );

        if (requirements.isEmpty()) {

            overview.addView(
                    text(
                            "Post requirements to track "
                                    + "fulfilment progress.",
                            12,
                            false
                    )
            );

            return;
        }

        for (DocumentSnapshot doc : requirements) {

            String item =
                    safe(doc.getString("itemName"));

            String unit =
                    safe(doc.getString("unit"));

            double required =
                    number(doc, "quantityRequired");

            double reserved =
                    number(doc, "quantityReserved");

            double received =
                    number(doc, "quantityReceived");

            double remaining = Math.max(
                    0,
                    required - reserved - received
            );

            int percent = required <= 0
                    ? 0
                    : (int) Math.min(
                    100,
                    Math.round(
                            100.0 * received / required
                    )
            );

            LinearLayout body = card(panel);

            body.addView(
                    text(
                            item.isEmpty()
                                    ? "Requirement"
                                    : item,
                            15,
                            true
                    )
            );

            body.addView(
                    text(
                            "Required: " + fmt(required) + " " + unit
                                    + "\nReserved: " + fmt(reserved) + " " + unit
                                    + "\nReceived: " + fmt(received) + " " + unit
                                    + "\nStill needed: " + fmt(remaining) + " " + unit,
                            12,
                            false
                    )
            );

            body.addView(
                    text(
                            "Fulfilled: " + percent + "%",
                            12,
                            true
                    )
            );

            addProgressBar(body, percent);
        }
    }

    // =====================================
    // COLOURED STATISTIC CARD
    // =====================================

    private void addStatusCard(
            LinearLayout row,
            String label,
            int value,
            int background,
            int foreground) {

        LinearLayout box = new LinearLayout(activity);

        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(
                dp(8), dp(13), dp(8), dp(13)
        );

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(background);
        shape.setCornerRadius(dp(16));

        box.setBackground(shape);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        dp(88),
                        1
                );

        params.setMargins(
                dp(3), dp(6), dp(3), dp(6)
        );

        row.addView(box, params);

        TextView number = new TextView(activity);

        number.setText(String.valueOf(value));
        number.setTextSize(24);
        number.setTypeface(null, Typeface.BOLD);
        number.setTextColor(foreground);
        number.setGravity(Gravity.CENTER);

        box.addView(number);

        TextView title = new TextView(activity);

        title.setText(label);
        title.setTextSize(12);
        title.setTextColor(foreground);
        title.setGravity(Gravity.CENTER);

        box.addView(title);
    }

    // =====================================
    // TOTAL OFFERS NUMBER
    // =====================================

    private void addLargeStat(
            LinearLayout parent,
            String number,
            String label) {

        TextView value = text(
                number,
                29,
                true
        );

        value.setGravity(Gravity.CENTER);
        value.setPadding(
                0, dp(12), 0, 0
        );

        parent.addView(value);

        TextView subtitle = text(
                label,
                12,
                false
        );

        subtitle.setGravity(Gravity.CENTER);
        parent.addView(subtitle);
    }

    // =====================================
    // PROGRESS BAR
    // =====================================

    private void addProgressBar(
            LinearLayout parent,
            int percentage) {

        ProgressBar bar = new ProgressBar(
                activity,
                null,
                android.R.attr.progressBarStyleHorizontal
        );

        bar.setMax(100);
        bar.setProgress(percentage);

        bar.setProgressTintList(
                ColorStateList.valueOf(
                        primaryColor()
                )
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(9)
                );

        params.topMargin = dp(7);
        params.bottomMargin = dp(10);

        parent.addView(bar, params);
    }
}
