
package com.example.neednest;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NgoDirectoryPanel extends NeedNestPanels {

    public NgoDirectoryPanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    @Override
    public void showNgoDirectory() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        EditText search =
                input(
                        panel,
                        "Search NGO or city",
                        false
                );

        LinearLayout results = column();
        panel.addView(results);

        List<DocumentSnapshot> ngos =
                new ArrayList<>();

        Runnable draw = () -> {

            if (!active(token)) return;

            results.removeAllViews();

            String query = search.getText()
                    .toString()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            int count = 0;

            for (DocumentSnapshot doc : ngos) {

                String name =
                        safe(doc.getString("ngoName"));

                String city =
                        safe(doc.getString("city"));

                if (!(name + " " + city)
                        .toLowerCase(Locale.ROOT)
                        .contains(query)) {
                    continue;
                }

                count++;

                LinearLayout body =
                        card(results);

                body.addView(
                        text(name, 15, true)
                );

                body.addView(
                        text(
                                city + "\n"
                                        + safe(doc.getString("address")),
                                12,
                                false
                        )
                );

                String ngoId = doc.getId();

                button(
                        body,
                        "Get Directions",
                        () -> openDirections(ngoId)
                );
            }

            if (count == 0) {

                LinearLayout body =
                        card(results);

                body.addView(
                        text(
                                "No matching NGOs found",
                                12,
                                false
                        )
                );
            }
        };

        search.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        draw.run();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable editable) {
                    }
                }
        );

        listeners.add(
                db.collection("ngoLocations")
                        .addSnapshotListener((snapshot, error) -> {

                            if (!active(token)) return;

                            if (error != null) {

                                results.removeAllViews();

                                LinearLayout body =
                                        card(results);

                                body.addView(
                                        text(
                                                safe(error.getMessage()),
                                                12,
                                                false
                                        )
                                );
                                return;
                            }

                            ngos.clear();

                            if (snapshot != null) {
                                ngos.addAll(
                                        snapshot.getDocuments()
                                );
                            }

                            draw.run();
                        })
        );
    }
}
