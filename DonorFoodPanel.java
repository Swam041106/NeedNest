
package com.example.neednest;

import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DonorFoodPanel extends NeedNestPanels {

    public DonorFoodPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    @Override
    public void showDonorFoodForm() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        message(
                "Donate Food",
                "Select an NGO and describe the food you can offer."
        );

        LinearLayout form = card(panel);

        form.addView(
                text("Receiving NGO", 12, true)
        );

        Spinner ngoSpinner =
                new Spinner(activity);

        form.addView(ngoSpinner);

        List<DocumentSnapshot> ngoOptions =
                new ArrayList<>();

        final String[] donorName = {""};

        // Load logged-in donor name
        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    if (active(token) && doc.exists()) {
                        donorName[0] =
                                safe(doc.getString("name"));
                    }
                });

        // Load available NGOs
        listeners.add(
                db.collection("ngoLocations")
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            ngoOptions.clear();

                            List<String> labels =
                                    new ArrayList<>();

                            if (snapshot != null) {

                                for (DocumentSnapshot doc :
                                        snapshot.getDocuments()) {

                                    ngoOptions.add(doc);

                                    labels.add(
                                            safe(doc.getString("ngoName"))
                                                    + " - "
                                                    + safe(doc.getString("city"))
                                    );
                                }
                            }

                            if (labels.isEmpty()) {
                                labels.add(
                                        "No NGO locations available"
                                );
                            }

                            ngoSpinner.setAdapter(
                                    new ArrayAdapter<>(
                                            activity,
                                            android.R.layout
                                                    .simple_spinner_dropdown_item,
                                            labels
                                    )
                            );

                            if (error != null) {
                                toast(safe(error.getMessage()));
                            }
                        })
        );

        EditText item =
                input(form, "Food item", false);

        Spinner foodType = spinner(
                form,
                "Food type",
                new String[]{
                        "Cooked Food",
                        "Packaged Food",
                        "Fresh Produce"
                }
        );

        EditText quantity =
                input(form, "Quantity", true);

        Spinner unit = spinner(
                form,
                "Unit",
                new String[]{
                        "kg",
                        "packets",
                        "meals"
                }
        );

        EditText notes =
                input(form, "Additional notes", false);

        Button send =
                button(form, "Send Food Offer", null);

        send.setOnClickListener(v -> {

            if (!active(token)) return;

            if (ngoOptions.isEmpty()) {
                toast("No available NGOs");
                return;
            }

            String itemName =
                    item.getText().toString().trim();

            String description =
                    notes.getText().toString().trim();

            double amount;

            try {

                amount = Double.parseDouble(
                        quantity.getText().toString().trim()
                );

            } catch (Exception e) {

                quantity.setError(
                        "Enter a valid quantity"
                );
                return;
            }

            if (itemName.isEmpty()
                    || itemName.length() > 120) {

                item.setError(
                        "Enter 1–120 characters"
                );
                return;
            }

            if (Double.isNaN(amount)
                    || Double.isInfinite(amount)
                    || amount <= 0
                    || amount > 10000) {

                quantity.setError(
                        "Enter a positive quantity up to 10000"
                );
                return;
            }

            if (description.length() > 400) {

                notes.setError(
                        "Maximum 400 characters"
                );
                return;
            }

            if (donorName[0].isEmpty()) {

                toast(
                        "Your profile is still loading"
                );
                return;
            }

            int position =
                    ngoSpinner.getSelectedItemPosition();

            if (position < 0
                    || position >= ngoOptions.size()) {

                toast("Select an NGO");
                return;
            }

            DocumentSnapshot ngo =
                    ngoOptions.get(position);

            Map<String, Object> data =
                    new HashMap<>();

            data.put("donorId", uid);
            data.put("donorName", donorName[0]);
            data.put("ngoId", ngo.getId());

            data.put(
                    "ngoName",
                    safe(ngo.getString("ngoName"))
            );

            data.put("itemName", itemName);

            data.put(
                    "foodType",
                    foodType.getSelectedItem().toString()
            );

            data.put("quantity", amount);

            data.put(
                    "unit",
                    unit.getSelectedItem().toString()
            );

            data.put("notes", description);
            data.put("status", "pending");

            data.put(
                    "createdAt",
                    FieldValue.serverTimestamp()
            );

            data.put(
                    "statusUpdatedAt",
                    FieldValue.serverTimestamp()
            );

            send.setEnabled(false);

            db.collection("foodDonations")
                    .add(data)
                    .addOnSuccessListener(ref -> {

                        if (!active(token)) return;

                        send.setEnabled(true);

                        item.setText("");
                        quantity.setText("");
                        notes.setText("");

                        toast(
                                "Food offer submitted successfully"
                        );
                    })
                    .addOnFailureListener(e -> {

                        if (!active(token)) return;

                        send.setEnabled(true);

                        toast(
                                "Failed: "
                                        + safe(e.getMessage())
                        );
                    });
        });
    }
}
