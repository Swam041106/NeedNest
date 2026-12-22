
package com.example.neednest;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SessionNavigator {

    // =====================================
    // OPEN DASHBOARD ACCORDING TO ROLE
    // =====================================

    public static void openDashboard(Activity activity) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            openLogin(activity);
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }

                    if (!document.exists()) {

                        showError(
                                activity,
                                "User profile not found"
                        );

                        return;
                    }

                    String role =
                            document.getString("role");

                    Class<?> target;

                    if ("NGO".equals(role)) {

                        target = NgoDashboardActivity.class;

                    } else if ("DONOR".equals(role)) {

                        target = DonorDashboardActivity.class;

                    } else {

                        showError(
                                activity,
                                "Unsupported account role"
                        );

                        return;
                    }

                    Intent intent = new Intent(
                            activity,
                            target
                    );

                    intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    activity.startActivity(intent);
                    activity.finish();

                })
                .addOnFailureListener(e -> {

                    if (activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }

                    showError(
                            activity,
                            "Unable to load profile: "
                                    + e.getMessage()
                    );
                });
    }

    // =====================================
    // AUTHENTICATION ERRORS
    // =====================================

    private static void showError(
            Activity activity,
            String message) {

        FirebaseAuth.getInstance().signOut();

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();

        openLogin(activity);
    }

    // =====================================
    // OPEN LOGIN SCREEN
    // =====================================

    public static void openLogin(Activity activity) {

        Intent intent = new Intent(
                activity,
                LoginActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        activity.startActivity(intent);
        activity.finish();
    }

    // =====================================
    // LOGOUT
    // =====================================

    public static void signOut(Activity activity) {

        FirebaseAuth.getInstance().signOut();

        openLogin(activity);
    }

    // =====================================
    // KEYBOARD / SCREEN VISIBILITY FIX
    // =====================================

    public static void enableKeyboardHandling(
            Activity activity) {

        ViewGroup content =
                activity.findViewById(
                        android.R.id.content
                );

        if (content == null
                || content.getChildCount() == 0) {
            return;
        }

        View root = content.getChildAt(0);

        if (root == null) return;

        // The app targets recent Android versions.
        // Handle system bars and keyboard insets
        // rather than letting fields go behind them.
        WindowCompat.setDecorFitsSystemWindows(
                activity.getWindow(),
                false
        );

        // Avoid automatic padding on top of
        // the padding calculated below.
        root.setFitsSystemWindows(false);

        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        // Allows ScrollViews to use the available
        // area while the keyboard is visible.
        if (root instanceof ScrollView) {

            ((ScrollView) root)
                    .setClipToPadding(false);
        }

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    Insets keyboard = insets.getInsets(
                            WindowInsetsCompat.Type.ime()
                    );

                    int bottomInset = Math.max(
                            systemBars.bottom,
                            keyboard.bottom
                    );

                    view.setPadding(
                            initialLeft + systemBars.left,
                            initialTop + systemBars.top,
                            initialRight + systemBars.right,
                            initialBottom + bottomInset
                    );

                    return insets;
                }
        );

        ViewCompat.requestApplyInsets(root);
    }
}
