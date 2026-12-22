
package com.example.neednest;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public final class NeedNestDashboardRefresh {

    private static final int DONOR = Color.rgb(0, 136, 186);
    private static final int DONOR_DARK = Color.rgb(3, 83, 124);

    private static final int NGO = Color.rgb(183, 79, 90);
    private static final int NGO_DARK = Color.rgb(142, 56, 67);

    private static final int WHITE = Color.WHITE;

    private NeedNestDashboardRefresh() {}

    public static void installDonor(Activity activity) {
        install(activity, true);
    }

    public static void installNgo(Activity activity) {
        install(activity, false);
    }

    private static void install(
            Activity activity,
            boolean donor) {

        int first = donor
                ? R.id.navFindNgos
                : R.id.btnFoodOffers;

        View firstShortcut = activity.findViewById(first);

        if (firstShortcut == null) return;

        // Move hidden feature views into quick cards.
        if (!(firstShortcut.getParent()
                instanceof MaterialCardView)) {

            ViewGroup container = findMainColumn(activity);

            if (container instanceof LinearLayout) {

                addQuickAccess(
                        activity,
                        (LinearLayout) container,
                        donor
                );
            }
        }

        // Remove More from the bottom navigation.
        int moreId = donor
                ? R.id.navDonorMore
                : R.id.navNgoMore;

        View more = activity.findViewById(moreId);

        if (more != null
                && more.getParent() instanceof ViewGroup) {

            ((ViewGroup) more.getParent())
                    .removeView(more);
        }

        moveLogoutToHeader(activity, donor);

        style(activity, donor);
    }

    // =====================================
    // BOTTOM NAVIGATION HIGHLIGHT
    // =====================================

    public static void highlightDonor(
            Activity activity,
            int selectedId) {

        highlight(activity, selectedId, true);
    }

    public static void highlightNgo(
            Activity activity,
            int selectedId) {

        highlight(activity, selectedId, false);
    }

    private static void highlight(
            Activity activity,
            int selectedId,
            boolean donor) {

        style(activity, donor);

        int main = donor ? DONOR : NGO;

        int muted = donor
                ? Color.rgb(98, 117, 135)
                : Color.rgb(138, 112, 116);

        int light = donor
                ? Color.rgb(220, 246, 251)
                : Color.rgb(255, 235, 231);

        int[] tabs = donor
                ? new int[]{
                R.id.navBrowseNeeds,
                R.id.navDonateFood,
                R.id.navDonorMessages,
                R.id.navDonorProfile
        }
                : new int[]{
                R.id.cardPostRequirement,
                R.id.cardIncoming,
                R.id.cardMessages,
                R.id.navNgoProfile
        };

        for (int id : tabs) {

            TextView tab = activity.findViewById(id);

            if (tab == null) continue;

            boolean active = id == selectedId;

            int ink = active ? main : muted;

            tab.setTextColor(ink);

            tab.setCompoundDrawableTintList(
                    ColorStateList.valueOf(ink)
            );

            tab.setTypeface(
                    null,
                    active ? Typeface.BOLD : Typeface.NORMAL
            );

            tab.setBackground(
                    active
                            ? round(
                            light,
                            dp(activity, 15)
                    )
                            : null
            );
        }

        // Highlight selected quick-access card.
        int[] extra = donor
                ? new int[]{
                R.id.navFindNgos,
                R.id.navMyDonations,
                R.id.navDonorImpact
        }
                : new int[]{
                R.id.btnFoodOffers,
                R.id.btnMyRequirements,
                R.id.btnSetNgoLocation,
                R.id.navNgoImpact
        };

        for (int id : extra) {

            View shortcut = activity.findViewById(id);

            if (shortcut != null
                    && shortcut.getParent()
                    instanceof MaterialCardView) {

                MaterialCardView card =
                        (MaterialCardView) shortcut.getParent();

                card.setStrokeColor(
                        id == selectedId
                                ? main
                                : Color.TRANSPARENT
                );

                card.setStrokeWidth(
                        dp(
                                activity,
                                id == selectedId ? 2 : 0
                        )
                );
            }
        }
    }

    // =====================================
    // FIND MAIN CONTENT
    // =====================================

    private static ViewGroup findMainColumn(
            Activity activity) {

        TextView brand = findBrand(
                activity.findViewById(
                        android.R.id.content
                )
        );

        if (brand != null
                && brand.getParent()
                instanceof LinearLayout) {

            return (ViewGroup) brand.getParent();
        }

        return null;
    }

    // =====================================
    // TOP HEADER WITH LOGOUT
    // =====================================

    private static void moveLogoutToHeader(
            Activity activity,
            boolean donor) {

        TextView brand = findBrand(
                activity.findViewById(
                        android.R.id.content
                )
        );

        TextView logout = activity.findViewById(
                donor
                        ? R.id.navDonorLogout
                        : R.id.tvLogout
        );

        if (brand == null || logout == null) return;

        if (!(brand.getParent() instanceof LinearLayout)) {
            return;
        }

        LinearLayout parent =
                (LinearLayout) brand.getParent();

        if (parent.getOrientation()
                == LinearLayout.HORIZONTAL) {
            return;
        }

        int position = parent.indexOfChild(brand);

        remove(brand);
        remove(logout);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        brand.setText("NeedNest");
        brand.setTextSize(18);
        brand.setTypeface(null, Typeface.BOLD);

        brand.setTextColor(
                donor ? DONOR_DARK : NGO_DARK
        );

        header.addView(
                brand,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                )
        );

        logout.setText("Log out");
        logout.setTextSize(12);
        logout.setGravity(Gravity.CENTER);

        logout.setPadding(
                dp(activity, 12),
                dp(activity, 9),
                dp(activity, 12),
                dp(activity, 9)
        );

        logout.setTextColor(
                donor ? DONOR_DARK : NGO_DARK
        );

        logout.setBackground(
                round(
                        donor
                                ? Color.rgb(224, 245, 249)
                                : Color.rgb(255, 232, 229),
                        dp(activity, 14)
                )
        );

        logout.setVisibility(View.VISIBLE);

        header.addView(
                logout,
                new LinearLayout.LayoutParams(-2, -2)
        );

        parent.addView(
                header,
                position,
                new LinearLayout.LayoutParams(-1, -2)
        );
    }

    // =====================================
    // COLOURFUL QUICK ACCESS CARDS
    // =====================================

    private static void addQuickAccess(
            Activity activity,
            LinearLayout main,
            boolean donor) {

        View greeting = donor
                ? findGreeting(main, "Hello, Donor")
                : activity.findViewById(R.id.tvGreeting);

        int position = greeting == null
                ? 1
                : main.indexOfChild(greeting) + 2;

        position = Math.min(
                position,
                main.getChildCount()
        );

        TextView heading = new TextView(activity);

        heading.setText("Quick access");
        heading.setTextSize(17);
        heading.setTypeface(null, Typeface.BOLD);

        heading.setTextColor(
                donor ? DONOR_DARK : NGO_DARK
        );

        LinearLayout.LayoutParams headingLp =
                new LinearLayout.LayoutParams(-1, -2);

        headingLp.topMargin = dp(activity, 20);

        main.addView(heading, position++, headingLp);

        int[] ids = donor
                ? new int[]{
                R.id.navFindNgos,
                R.id.navMyDonations,
                R.id.navDonorImpact
        }
                : new int[]{
                R.id.btnFoodOffers,
                R.id.btnMyRequirements,
                R.id.btnSetNgoLocation,
                R.id.navNgoImpact
        };

        String[] titles = donor
                ? new String[]{
                "Find NGOs",
                "My Donations",
                "My Impact"
        }
                : new String[]{
                "Food Offers",
                "My Needs",
                "Set Location",
                "NGO Impact"
        };

        int[] icons = donor
                ? new int[]{
                android.R.drawable.ic_menu_mylocation,
                android.R.drawable.ic_menu_recent_history,
                android.R.drawable.ic_menu_info_details
        }
                : new int[]{
                android.R.drawable.ic_menu_agenda,
                android.R.drawable.ic_menu_sort_by_size,
                android.R.drawable.ic_menu_mylocation,
                android.R.drawable.ic_menu_info_details
        };

        int[] backgrounds = donor
                ? new int[]{
                0xFFD8F3F9,
                0xFFFFE5E6,
                0xFFFFF0CB
        }
                : new int[]{
                0xFFDCF4F0,
                0xFFFFE3E8,
                0xFFFFF0D8,
                0xFFEDE8FF
        };

        int[] inks = donor
                ? new int[]{
                0xFF086783,
                0xFFAB3F57,
                0xFF8E5C10
        }
                : new int[]{
                0xFF0D7472,
                0xFF993E52,
                0xFF93621C,
                0xFF7156A3
        };

        int columns = donor ? 3 : 2;

        for (int start = 0;
             start < ids.length;
             start += columns) {

            LinearLayout row =
                    new LinearLayout(activity);

            row.setOrientation(LinearLayout.HORIZONTAL);

            LinearLayout.LayoutParams rowLp =
                    new LinearLayout.LayoutParams(-1, -2);

            rowLp.topMargin = dp(activity, 10);

            main.addView(row, position++, rowLp);

            for (int i = start;
                 i < Math.min(start + columns, ids.length);
                 i++) {

                TextView original =
                        activity.findViewById(ids[i]);

                if (original == null) continue;

                // Keep existing ID and click listener.
                remove(original);

                original.setVisibility(View.VISIBLE);
                original.setText(titles[i]);
                original.setTextColor(inks[i]);
                original.setTextSize(11);

                original.setTypeface(
                        null,
                        Typeface.BOLD
                );

                original.setGravity(Gravity.CENTER);

                original.setPadding(
                        dp(activity, 5),
                        dp(activity, 8),
                        dp(activity, 5),
                        dp(activity, 8)
                );

                original.setMaxLines(2);

                original.setCompoundDrawablesWithIntrinsicBounds(
                        0,
                        icons[i],
                        0,
                        0
                );

                original.setCompoundDrawablePadding(
                        dp(activity, 7)
                );

                original.setCompoundDrawableTintList(
                        ColorStateList.valueOf(inks[i])
                );

                original.setBackgroundColor(
                        Color.TRANSPARENT
                );

                MaterialCardView card =
                        new MaterialCardView(activity);

                card.setCardBackgroundColor(
                        backgrounds[i]
                );

                card.setRadius(dp(activity, 18));
                card.setCardElevation(dp(activity, 2));
                card.setStrokeWidth(0);

                LinearLayout.LayoutParams cardLp =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(activity, 98),
                                1
                        );

                cardLp.leftMargin = dp(activity, 4);
                cardLp.rightMargin = dp(activity, 4);

                row.addView(card, cardLp);

                card.addView(
                        original,
                        new ViewGroup.LayoutParams(-1, -1)
                );

                card.setOnClickListener(
                        v -> original.performClick()
                );
            }
        }
    }

    // =====================================
    // DONOR / NGO COLOUR STYLING
    // =====================================

    private static void style(
            Activity activity,
            boolean donor) {

        int main = donor ? DONOR : NGO;
        int dark = donor ? DONOR_DARK : NGO_DARK;

        View root = ((ViewGroup) activity.findViewById(
                android.R.id.content
        )).getChildAt(0);

        root.setBackgroundColor(
                donor
                        ? 0xFFF2F9FD
                        : 0xFFFFF7F5
        );

        TextView greeting = donor
                ? findGreeting(root, "Hello, Donor")
                : activity.findViewById(R.id.tvGreeting);

        if (greeting != null) {

            GradientDrawable hero =
                    new GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            donor
                                    ? new int[]{
                                    0xFF075C89,
                                    0xFF16C3D4
                            }
                                    : new int[]{
                                    0xFF963E59,
                                    0xFFEF8E7E
                            }
                    );

            hero.setCornerRadius(dp(activity, 22));

            greeting.setBackground(hero);
            greeting.setTextColor(WHITE);

            greeting.setTypeface(
                    null,
                    Typeface.BOLD
            );

            greeting.setTextSize(24);

            greeting.setPadding(
                    dp(activity, 18),
                    dp(activity, 22),
                    dp(activity, 12),
                    dp(activity, 22)
            );
        }

        int[] stats = donor
                ? new int[]{
                R.id.tvTotalDonations,
                R.id.tvPendingDonations,
                R.id.tvReceivedDonations
        }
                : new int[]{
                R.id.tvRequirementsCount,
                R.id.tvIncomingCount,
                R.id.tvReceivedCount
        };

        int[] pastels = donor
                ? new int[]{
                0xFFD0F4F4,
                0xFFFFE4E2,
                0xFFE3EAFF
        }
                : new int[]{
                0xFFFFE0E1,
                0xFFDEF4F1,
                0xFFFFF1D5
        };

        for (int i = 0; i < stats.length; i++) {

            TextView number =
                    activity.findViewById(stats[i]);

            if (number == null) continue;

            number.setTextColor(dark);

            if (number.getParent() != null
                    && number.getParent().getParent()
                    instanceof MaterialCardView) {

                ((MaterialCardView)
                        number.getParent().getParent())
                        .setCardBackgroundColor(pastels[i]);
            }
        }

        int buttonId = donor
                ? R.id.btnDonorPanelAction
                : R.id.btnOpenPanel;

        MaterialButton action =
                activity.findViewById(buttonId);

        if (action != null) {

            action.setBackgroundTintList(
                    ColorStateList.valueOf(main)
            );

            action.setTextColor(WHITE);
            action.setCornerRadius(dp(activity, 14));
        }

        TextView title = activity.findViewById(
                donor
                        ? R.id.tvDonorPanelTitle
                        : R.id.tvPanelTitle
        );

        if (title != null) {
            title.setTextColor(dark);
        }
    }

    // =====================================
    // HELPERS
    // =====================================

    private static TextView findGreeting(
            View root,
            String expected) {

        if (root instanceof TextView
                && expected.equals(
                ((TextView) root)
                        .getText().toString())) {

            return (TextView) root;
        }

        if (root instanceof ViewGroup) {

            ViewGroup group = (ViewGroup) root;

            for (int i = 0;
                 i < group.getChildCount();
                 i++) {

                TextView found = findGreeting(
                        group.getChildAt(i),
                        expected
                );

                if (found != null) return found;
            }
        }

        return null;
    }

    private static TextView findBrand(View root) {

        if (root instanceof TextView) {

            TextView label = (TextView) root;

            if (label.getText().toString()
                    .startsWith("NeedNest")) {

                return label;
            }
        }

        if (root instanceof ViewGroup) {

            ViewGroup group = (ViewGroup) root;

            for (int i = 0;
                 i < group.getChildCount();
                 i++) {

                TextView found = findBrand(
                        group.getChildAt(i)
                );

                if (found != null) return found;
            }
        }

        return null;
    }

    private static void remove(View view) {

        if (view.getParent() instanceof ViewGroup) {

            ((ViewGroup) view.getParent())
                    .removeView(view);
        }
    }

    private static GradientDrawable round(
            int color,
            int radius) {

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(color);
        bg.setCornerRadius(radius);

        return bg;
    }

    private static int dp(
            Activity activity,
            int value) {

        return Math.round(
                value * activity
                        .getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
