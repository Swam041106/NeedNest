
package com.example.neednest;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfilePanel extends NeedNestPanels {

    public ProfilePanel(
            AppCompatActivity activity,
            FirebaseFirestore db,
            String uid,
            LinearLayout panel) {

        super(activity, db, uid, panel, false);
    }

    // ======================================
    // SHOW PROFILE SCREEN
    // ======================================

    @Override
    public void showProfile() {

        stop();
        panel.removeAllViews();

        final int token = generation;

        LinearLayout body = card(panel);

        body.addView(
                text("My Profile", 17, true)
        );

        EditText name =
                input(body, "Full name", false);

        EditText phone =
                input(body, "Phone number", false);

        TextView info =
                text("Loading profile...", 12, false);

        body.addView(info);

        Button save =
                button(body, "Save Profile", null);

        save.setEnabled(false);

        final String[] role = {""};

        // Load the registered profile.
        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!active(token)) return;

                    if (!doc.exists()) {
                        info.setText("Profile not found");
                        return;
                    }

                    name.setText(
                            safe(doc.getString("name"))
                    );

                    phone.setText(
                            safe(doc.getString("phone"))
                    );

                    role[0] =
                            safe(doc.getString("role"));

                    info.setText(
                            "Email: "
                                    + safe(doc.getString("email"))
                                    + "\nRole: "
                                    + role[0]
                    );

                    save.setEnabled(
                            !role[0].isEmpty()
                    );
                })
                .addOnFailureListener(error -> {

                    if (!active(token)) return;

                    info.setText(
                            "Could not load profile: "
                                    + error.getMessage()
                    );
                });

        // ==================================
        // SAVE PROFILE
        // ==================================

        save.setOnClickListener(v -> {

            if (!active(token)) return;

            String newName =
                    name.getText().toString().trim();

            String newPhone =
                    phone.getText().toString().trim();

            if (newName.isEmpty()
                    || newName.length() > 100) {

                name.setError(
                        "Enter a name (up to 100 characters)"
                );

                return;
            }

            if (!newPhone.matches("[+0-9 -]{10,18}")) {

                phone.setError(
                        "Enter a valid contact number"
                );

                return;
            }

            if (!"DONOR".equals(role[0])
                    && !"NGO".equals(role[0])) {

                toast(
                        "Could not verify your account role"
                );

                return;
            }

            save.setEnabled(false);
            save.setText("Saving...");

            Map<String, Object> userUpdate =
                    new HashMap<>();

            userUpdate.put("name", newName);
            userUpdate.put("phone", newPhone);

            // ==================================
            // STEP 1: UPDATE REGISTERED PROFILE
            // ==================================

            db.collection("users")
                    .document(uid)
                    .update(userUpdate)
                    .addOnSuccessListener(ignored -> {

                        // ==================================
                        // STEP 2: UPDATE PUBLIC CHAT NAME
                        // ==================================

                        Map<String, Object> publicData =
                                new HashMap<>();

                        publicData.put(
                                "displayName",
                                newName
                        );

                        publicData.put(
                                "role",
                                role[0]
                        );

                        db.collection("publicProfiles")
                                .document(uid)
                                .set(publicData)
                                .addOnSuccessListener(ignored2 ->

                                        syncOldChatContacts(
                                                token,
                                                save,
                                                newName,
                                                newPhone
                                        )
                                )
                                .addOnFailureListener(error -> {

                                    enableSave(token, save);

                                    if (active(token)) {

                                        toast(
                                                "Profile saved, but chat name "
                                                        + "update failed: "
                                                        + error.getMessage()
                                        );
                                    }
                                });
                    })
                    .addOnFailureListener(error -> {

                        enableSave(token, save);

                        if (active(token)) {

                            toast(
                                    "Profile save failed: "
                                            + error.getMessage()
                            );
                        }
                    });
        });
    }

    // ======================================
    // STEP 3: UPDATE PREVIOUS CHAT CONTACTS
    // ======================================

    private void syncOldChatContacts(
            int token,
            Button save,
            String newName,
            String newPhone) {

        // Get every conversation containing this user.
        db.collection("conversations")
                .whereArrayContains(
                        "participants",
                        uid
                )
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Task<?>> writes =
                            new ArrayList<>();

                    for (DocumentSnapshot conversation :
                            snapshot.getDocuments()) {

                        Map<String, Object> contact =
                                new HashMap<>();

                        contact.put(
                                "name",
                                newName
                        );

                        contact.put(
                                "phone",
                                newPhone
                        );

                        contact.put(
                                "updatedAt",
                                FieldValue.serverTimestamp()
                        );

                        // Update only this user's OWN contact.
                        writes.add(
                                db.collection("conversations")
                                        .document(conversation.getId())
                                        .collection("contacts")
                                        .document(uid)
                                        .set(contact)
                        );
                    }

                    // No previous conversations yet.
                    if (writes.isEmpty()) {

                        enableSave(token, save);

                        if (active(token)) {

                            toast(
                                    "Profile and chat name updated"
                            );
                        }

                        return;
                    }

                    // Wait for all contact updates.
                    Tasks.whenAllComplete(writes)
                            .addOnSuccessListener(results -> {

                                int failed = 0;

                                for (Task<?> result : results) {

                                    if (!result.isSuccessful()) {
                                        failed++;
                                    }
                                }

                                enableSave(token, save);

                                if (!active(token)) return;

                                if (failed == 0) {

                                    toast(
                                            "Profile and all chat contacts updated"
                                    );

                                } else {

                                    toast(
                                            "Profile saved; "
                                                    + failed
                                                    + " chat contact(s) could not update"
                                    );
                                }
                            })
                            .addOnFailureListener(error -> {

                                enableSave(token, save);

                                if (active(token)) {

                                    toast(
                                            "Profile saved; chat contact sync failed: "
                                                    + error.getMessage()
                                    );
                                }
                            });
                })
                .addOnFailureListener(error -> {

                    enableSave(token, save);

                    if (active(token)) {

                        toast(
                                "Profile saved; old chat contacts not updated: "
                                        + error.getMessage()
                        );
                    }
                });
    }

    // ======================================
    // RESET SAVE BUTTON
    // ======================================

    private void enableSave(
            int token,
            Button save) {

        if (!active(token)) return;

        save.setText("Save Profile");
        save.setEnabled(true);
    }
}
