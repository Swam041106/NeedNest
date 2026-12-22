
package com.example.neednest;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class NgoLocationPanel extends NeedNestPanels {

    public NgoLocationPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    @Override
    public void showNgoLocation() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        LinearLayout body = card(panel);

        body.addView(
                text(
                        "Public NGO Drop-off Location",
                        16,
                        true
                )
        );

        EditText name =
                input(body, "NGO name", false);

        EditText city =
                input(body, "City", false);

        EditText address =
                input(body, "Full address", false);

        // Load registered NGO name
        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    if (active(token)
                            && doc.exists()
                            && name.getText().length() == 0) {

                        name.setText(
                                safe(doc.getString("name"))
                        );
                    }
                });

        // Load saved NGO address
        db.collection("ngoLocations")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!active(token)
                            || !doc.exists()) {
                        return;
                    }

                    name.setText(
                            safe(doc.getString("ngoName"))
                    );

                    city.setText(
                            safe(doc.getString("city"))
                    );

                    address.setText(
                            safe(doc.getString("address"))
                    );
                });

        Button save =
                button(
                        body,
                        "Save Location",
                        null
                );

        save.setOnClickListener(v -> {

            if (!active(token)) return;

            String ngoName =
                    name.getText().toString().trim();

            String ngoCity =
                    city.getText().toString().trim();

            String ngoAddress =
                    address.getText().toString().trim();

            if (ngoName.isEmpty()
                    || ngoName.length() > 120) {

                name.setError("Invalid NGO name");
                return;
            }

            if (ngoCity.isEmpty()
                    || ngoCity.length() > 80) {

                city.setError("Invalid city");
                return;
            }

            if (ngoAddress.isEmpty()
                    || ngoAddress.length() > 500) {

                address.setError("Invalid address");
                return;
            }

            Map<String, Object> data =
                    new HashMap<>();

            data.put("ngoId", uid);
            data.put("ngoName", ngoName);
            data.put("city", ngoCity);
            data.put("address", ngoAddress);

            data.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            save.setEnabled(false);

            db.collection("ngoLocations")
                    .document(uid)
                    .set(data)
                    .addOnSuccessListener(result -> {

                        if (!active(token)) return;

                        save.setEnabled(true);
                        toast("NGO location saved");
                    })
                    .addOnFailureListener(e -> {

                        if (!active(token)) return;

                        save.setEnabled(true);
                        toast(safe(e.getMessage()));
                    });
        });
    }
}
