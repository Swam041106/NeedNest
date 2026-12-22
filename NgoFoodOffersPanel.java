
package com.example.neednest;

import android.content.Intent;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.Locale;

public class NgoFoodOffersPanel extends NeedNestPanels {

    public NgoFoodOffersPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    @Override
    public void showNgoFoodOffers() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        listeners.add(
                db.collection("foodDonations")
                        .whereEqualTo("ngoId", uid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            panel.removeAllViews();

                            if (error != null) {

                                message(
                                        "Unable to load food offers",
                                        safe(error.getMessage())
                                );
                                return;
                            }

                            if (snapshot == null
                                    || snapshot.isEmpty()) {

                                message(
                                        "No food offers",
                                        "New offers appear here."
                                );
                                return;
                            }

                            for (DocumentSnapshot doc :
                                    snapshot.getDocuments()) {

                                String status =
                                        safe(doc.getString("status"));

                                LinearLayout body =
                                        card(panel);

                                body.addView(
                                        text(
                                                safe(doc.getString("itemName")),
                                                15,
                                                true
                                        )
                                );

                                body.addView(
                                        text(
                                                "Donor: "
                                                        + safe(doc.getString("donorName"))
                                                        + "\nQuantity: "
                                                        + fmt(number(doc, "quantity"))
                                                        + " "
                                                        + safe(doc.getString("unit"))
                                                        + "\nType: "
                                                        + safe(doc.getString("foodType"))
                                                        + "\nStatus: "
                                                        + status.toUpperCase(Locale.US)
                                                        + "\n"
                                                        + safe(doc.getString("notes")),
                                                12,
                                                false
                                        )
                                );

                                if ("pending".equals(status)) {

                                    button(
                                            body,
                                            "Accept Offer",
                                            () -> changeFoodStatus(
                                                    doc.getId(),
                                                    "pending",
                                                    "accepted"
                                            )
                                    );

                                    button(
                                            body,
                                            "Reject Offer",
                                            () -> changeFoodStatus(
                                                    doc.getId(),
                                                    "pending",
                                                    "rejected"
                                            )
                                    );

                                } else if ("accepted".equals(status)) {

                                    button(
                                            body,
                                            "Mark as Received",
                                            () -> changeFoodStatus(
                                                    doc.getId(),
                                                    "accepted",
                                                    "received"
                                            )
                                    );
                                }

                                // Chat available after acceptance.
                                if ("accepted".equals(status)
                                        || "received".equals(status)) {

                                    button(
                                            body,
                                            "Chat with Donor",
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
                            }
                        })
        );
    }

    private void changeFoodStatus(
            String documentId,
            String expected,
            String next) {

        new AlertDialog.Builder(activity)
                .setTitle("Update food offer")
                .setMessage(
                        "Change status to " + next + "?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Confirm",
                        (dialog, which) -> {

                            DocumentReference ref =
                                    db.collection("foodDonations")
                                            .document(documentId);

                            db.runTransaction(transaction -> {

                                DocumentSnapshot doc =
                                        transaction.get(ref);

                                if (!doc.exists()
                                        || !uid.equals(
                                        doc.getString("ngoId"))
                                        || !expected.equals(
                                        doc.getString("status"))) {

                                    throw new FirebaseFirestoreException(
                                            "Offer has already changed",
                                            FirebaseFirestoreException
                                                    .Code.ABORTED
                                    );
                                }

                                transaction.update(
                                        ref,
                                        "status",
                                        next,
                                        "statusUpdatedAt",
                                        FieldValue.serverTimestamp()
                                );

                                return null;

                            }).addOnSuccessListener(result ->
                                    toast(
                                            "Offer updated: " + next
                                    )
                            ).addOnFailureListener(e ->
                                    toast(
                                            "Update failed: "
                                                    + safe(e.getMessage())
                                    )
                            );
                        }
                )
                .show();
    }
}
