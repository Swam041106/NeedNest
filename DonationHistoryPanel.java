
package com.example.neednest;

import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DonationHistoryPanel extends NeedNestPanels {

    public DonationHistoryPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    @Override
    public void showDonorHistory() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        List<DocumentSnapshot> regular =
                new ArrayList<>();

        List<DocumentSnapshot> food =
                new ArrayList<>();

        boolean[] loaded = {false, false};

        Runnable draw = () -> {

            if (!active(token)) return;

            panel.removeAllViews();

            if (!loaded[0] || !loaded[1]) {

                message(
                        "Loading donations",
                        "Fetching your donation history..."
                );
                return;
            }

            if (regular.isEmpty() && food.isEmpty()) {

                message(
                        "No donations yet",
                        "Browse NGO requirements or offer food."
                );
                return;
            }

            // REGULAR REQUIREMENT DONATIONS

            for (DocumentSnapshot doc : regular) {

                LinearLayout body = card(panel);

                TextView heading =
                        text(
                                "Requirement Donation",
                                15,
                                true
                        );

                body.addView(heading);

                String status =
                        safe(doc.getString("status"));

                body.addView(
                        text(
                                "Quantity: "
                                        + fmt(number(doc, "quantity"))
                                        + " "
                                        + safe(doc.getString("unit"))
                                        + "\nStatus: "
                                        + status.toUpperCase(Locale.US),
                                12,
                                false
                        )
                );

                String requirementId =
                        doc.getString("requirementId");

                if (requirementId != null) {

                    db.collection("requirements")
                            .document(requirementId)
                            .get()
                            .addOnSuccessListener(req -> {

                                if (active(token)
                                        && req.exists()) {

                                    heading.setText(
                                            safe(req.getString("itemName"))
                                    );
                                }
                            });
                }

                if ("accepted".equals(status)
                        || "received".equals(status)) {

                    button(
                            body,
                            "Chat with NGO",
                            () -> {

                                Intent intent =
                                        new Intent(
                                                activity,
                                                ChatActivity.class
                                        );

                                intent.putExtra(
                                        "donationId",
                                        doc.getId()
                                );

                                intent.putExtra(
                                        "donationCollection",
                                        "donations"
                                );

                                activity.startActivity(intent);
                            }
                    );
                }

                String ngoId =
                        doc.getString("ngoId");

                if (ngoId != null) {

                    button(
                            body,
                            "NGO Directions",
                            () -> openDirections(ngoId)
                    );
                }
            }

            // DIRECT FOOD DONATIONS

            for (DocumentSnapshot doc : food) {

                LinearLayout body =
                        card(panel);

                body.addView(
                        text(
                                safe(doc.getString("itemName"))
                                        + " - Food Offer",
                                15,
                                true
                        )
                );

                String status =
                        safe(doc.getString("status"));

                body.addView(
                        text(
                                "NGO: "
                                        + safe(doc.getString("ngoName"))
                                        + "\nQuantity: "
                                        + fmt(number(doc, "quantity"))
                                        + " "
                                        + safe(doc.getString("unit"))
                                        + "\nStatus: "
                                        + status.toUpperCase(Locale.US),
                                12,
                                false
                        )
                );

                if ("accepted".equals(status)
                        || "received".equals(status)) {

                    button(
                            body,
                            "Chat with NGO",
                            () -> {

                                Intent intent =
                                        new Intent(
                                                activity,
                                                ChatActivity.class
                                        );

                                intent.putExtra(
                                        "donationId",
                                        doc.getId()
                                );

                                intent.putExtra(
                                        "donationCollection",
                                        "foodDonations"
                                );

                                activity.startActivity(intent);
                            }
                    );
                }

                String ngoId =
                        doc.getString("ngoId");

                if (ngoId != null) {

                    button(
                            body,
                            "NGO Directions",
                            () -> openDirections(ngoId)
                    );
                }
            }
        };

        // LIVE REGULAR DONATIONS

        listeners.add(
                db.collection("donations")
                        .whereEqualTo("donorId", uid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            regular.clear();

                            if (error != null) {

                                panel.removeAllViews();

                                message(
                                        "History error",
                                        safe(error.getMessage())
                                );
                                return;
                            }

                            if (snapshot != null) {

                                regular.addAll(
                                        snapshot.getDocuments()
                                );
                            }

                            loaded[0] = true;
                            draw.run();
                        })
        );

        // LIVE FOOD DONATIONS

        listeners.add(
                db.collection("foodDonations")
                        .whereEqualTo("donorId", uid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            food.clear();

                            if (error != null) {

                                panel.removeAllViews();

                                message(
                                        "Food history error",
                                        safe(error.getMessage())
                                );
                                return;
                            }

                            if (snapshot != null) {

                                food.addAll(
                                        snapshot.getDocuments()
                                );
                            }

                            loaded[1] = true;
                            draw.run();
                        })
        );
    }
}
