
package com.example.neednest;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class NeedNestProfileHeader
        implements DefaultLifecycleObserver {

    private static final String TAG =
            "NeedNestProfileHeader";

    // =====================================
    // FIREBASE AND ACTIVITY REFERENCES
    // =====================================

    private final AppCompatActivity activity;

    private final ImageView avatar;
    private final TextView displayName;

    private final FirebaseFirestore db =
            FirebaseFirestore.getInstance();

    private final String uid;

    private final ActivityResultLauncher<String>
            photoPicker;

    private ListenerRegistration nameListener;
    private ListenerRegistration photoListener;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    public NeedNestProfileHeader(
            AppCompatActivity activity,
            int avatarId,
            int nameId) {

        this.activity = activity;

        avatar = activity.findViewById(avatarId);
        displayName = activity.findViewById(nameId);

        uid = FirebaseAuth.getInstance()
                .getCurrentUser() == null
                ? null
                : FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        // Register image picker.
        photoPicker =
                activity.registerForActivityResult(
                        new ActivityResultContracts.GetContent(),
                        uri -> {

                            if (uri != null) {
                                savePhoto(uri);
                            }
                        }
                );

        // Default image when no photo is uploaded.
        avatar.setImageResource(
                android.R.drawable.ic_menu_camera
        );

        // Open gallery when profile photo is clicked.
        avatar.setOnClickListener(v -> {

            if (isCurrentUser()) {
                photoPicker.launch("image/*");
            }
        });

        // Observe Activity lifecycle.
        activity.getLifecycle().addObserver(this);
    }

    // =====================================
    // CHECK CURRENT USER
    // =====================================

    private boolean isCurrentUser() {

        return uid != null
                && FirebaseAuth.getInstance()
                .getCurrentUser() != null

                && uid.equals(
                FirebaseAuth.getInstance()
                        .getCurrentUser()
                        .getUid()
        );
    }

    // =====================================
    // START FIREBASE LISTENERS
    // =====================================

    @Override
    public void onStart(
            @NonNull LifecycleOwner owner) {

        if (!isCurrentUser()) {
            return;
        }

        // Avoid duplicate listeners.
        stopListeners();

        // ---------------------------------
        // REGISTERED NAME AND ROLE
        // ---------------------------------

        nameListener = db.collection("users")
                .document(uid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isCurrentUser()) {
                        return;
                    }

                    if (error != null) {

                        Log.e(
                                TAG,
                                "Could not load profile",
                                error
                        );

                        return;
                    }

                    if (snapshot == null
                            || !snapshot.exists()) {
                        displayName.setText("My Profile");
                        return;
                    }

                    String name =
                            snapshot.getString("name");

                    String role =
                            snapshot.getString("role");

                    if (name == null
                            || name.trim().isEmpty()) {

                        displayName.setText("My Profile");

                    } else {

                        displayName.setText(name.trim());

                        // IMPORTANT:
                        // Make the registered name
                        // available to the chat system.
                        if (role != null
                                && !role.trim().isEmpty()) {

                            publishPublicName(
                                    name.trim(),
                                    role.trim()
                            );
                        }
                    }
                });

        // ---------------------------------
        // PROFILE PHOTO LISTENER
        // ---------------------------------

        photoListener = db.collection("profilePhotos")
                .document(uid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isCurrentUser()) {
                        return;
                    }

                    if (error != null) {

                        Log.e(
                                TAG,
                                "Could not load profile photo",
                                error
                        );

                        avatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );

                        return;
                    }

                    if (snapshot == null
                            || !snapshot.exists()) {

                        avatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );

                        return;
                    }

                    String encoded =
                            snapshot.getString("imageBase64");

                    if (encoded == null
                            || encoded.isEmpty()) {

                        avatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );

                        return;
                    }

                    try {

                        byte[] bytes = Base64.decode(
                                encoded,
                                Base64.DEFAULT
                        );

                        Bitmap bitmap =
                                BitmapFactory.decodeByteArray(
                                        bytes,
                                        0,
                                        bytes.length
                                );

                        if (bitmap != null) {

                            avatar.setImageBitmap(bitmap);

                        } else {

                            avatar.setImageResource(
                                    android.R.drawable.ic_menu_camera
                            );
                        }

                    } catch (Exception e) {

                        Log.e(
                                TAG,
                                "Invalid profile photo",
                                e
                        );

                        avatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );
                    }
                });
    }

    // =====================================
    // PUBLISH REGISTERED NAME FOR CHAT
    // =====================================

    private void publishPublicName(
            String name,
            String role) {

        if (!isCurrentUser()) {
            return;
        }

        db.collection("publicProfiles")
                .document(uid)
                .get()
                .addOnSuccessListener(existing -> {

                    if (!isCurrentUser()) {
                        return;
                    }

                    // If the public profile
                    // already contains the correct
                    // registered name and role,
                    // no update is necessary.
                    if (existing.exists()) {

                        String existingName =
                                existing.getString("displayName");

                        String existingRole =
                                existing.getString("role");

                        if (name.equals(existingName)
                                && role.equals(existingRole)) {

                            return;
                        }
                    }

                    // Create or update public profile.
                    Map<String, Object> publicData =
                            new HashMap<>();

                    publicData.put(
                            "displayName",
                            name
                    );

                    publicData.put(
                            "role",
                            role
                    );

                    db.collection("publicProfiles")
                            .document(uid)
                            .set(publicData)
                            .addOnSuccessListener(unused -> {

                                Log.d(
                                        TAG,
                                        "Public chat name updated"
                                );
                            })
                            .addOnFailureListener(e -> {

                                Log.e(
                                        TAG,
                                        "Could not update chat name",
                                        e
                                );
                            });
                })
                .addOnFailureListener(e -> {

                    Log.e(
                            TAG,
                            "Could not check public profile",
                            e
                    );
                });
    }

    // =====================================
    // SAVE PROFILE PHOTO
    // =====================================

    private void savePhoto(Uri uri) {

        if (!isCurrentUser()) {
            return;
        }

        try {

            // First read dimensions
            // without loading the full image.
            BitmapFactory.Options size =
                    new BitmapFactory.Options();

            size.inJustDecodeBounds = true;

            try (
                    InputStream input =
                            activity.getContentResolver()
                                    .openInputStream(uri)
            ) {

                if (input == null) {
                    throw new Exception(
                            "Cannot open selected photo"
                    );
                }

                BitmapFactory.decodeStream(
                        input,
                        null,
                        size
                );
            }

            if (size.outWidth <= 0
                    || size.outHeight <= 0) {

                throw new Exception(
                        "Unsupported image format"
                );
            }

            // Reduce large images before
            // loading them into memory.
            int sample = 1;

            while (
                    size.outWidth / sample > 600
                            ||
                            size.outHeight / sample > 600
            ) {

                sample *= 2;
            }

            BitmapFactory.Options options =
                    new BitmapFactory.Options();

            options.inSampleSize = sample;

            Bitmap original;

            try (
                    InputStream input =
                            activity.getContentResolver()
                                    .openInputStream(uri)
            ) {

                if (input == null) {

                    throw new Exception(
                            "Cannot open photo"
                    );
                }

                original =
                        BitmapFactory.decodeStream(
                                input,
                                null,
                                options
                        );
            }

            if (original == null) {
                throw new Exception(
                        "Invalid selected photo"
                );
            }

            // ---------------------------------
            // CREATE SMALL PROFILE THUMBNAIL
            // ---------------------------------

            float scale = Math.min(
                    1f,
                    256f / Math.max(
                            original.getWidth(),
                            original.getHeight()
                    )
            );

            int width = Math.max(
                    1,
                    Math.round(
                            original.getWidth() * scale
                    )
            );

            int height = Math.max(
                    1,
                    Math.round(
                            original.getHeight() * scale
                    )
            );

            Bitmap thumbnail =
                    Bitmap.createScaledBitmap(
                            original,
                            width,
                            height,
                            true
                    );

            // ---------------------------------
            // COMPRESS TO JPEG
            // ---------------------------------

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            thumbnail.compress(
                    Bitmap.CompressFormat.JPEG,
                    75,
                    output
            );

            String encoded =
                    Base64.encodeToString(
                            output.toByteArray(),
                            Base64.NO_WRAP
                    );

            // Match Firestore size restrictions.
            if (encoded.length() > 140000) {

                Toast.makeText(
                        activity,
                        "Photo is too large. Select another image.",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            // ---------------------------------
            // SAVE PHOTO TO FIRESTORE
            // ---------------------------------

            Map<String, Object> photo =
                    new HashMap<>();

            photo.put(
                    "imageBase64",
                    encoded
            );

            photo.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            if (!isCurrentUser()) {
                return;
            }

            db.collection("profilePhotos")
                    .document(uid)
                    .set(photo)
                    .addOnSuccessListener(unused -> {

                        if (!isCurrentUser()) {
                            return;
                        }

                        Toast.makeText(
                                activity,
                                "Profile photo updated successfully",
                                Toast.LENGTH_SHORT
                        ).show();
                    })
                    .addOnFailureListener(e -> {

                        if (!isCurrentUser()) {
                            return;
                        }

                        Toast.makeText(
                                activity,
                                "Photo upload failed: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Photo processing error",
                    e
            );

            Toast.makeText(
                    activity,
                    "Could not read photo: "
                            + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // =====================================
    // REMOVE FIRESTORE LISTENERS
    // =====================================

    private void stopListeners() {

        if (nameListener != null) {

            nameListener.remove();
            nameListener = null;
        }

        if (photoListener != null) {

            photoListener.remove();
            photoListener = null;
        }
    }

    @Override
    public void onStop(
            @NonNull LifecycleOwner owner) {

        stopListeners();
    }

    @Override
    public void onDestroy(
            @NonNull LifecycleOwner owner) {

        stopListeners();

        activity.getLifecycle()
                .removeObserver(this);
    }
}
