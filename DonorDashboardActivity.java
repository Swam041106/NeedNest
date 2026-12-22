
package com.example.neednest;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DonorDashboardActivity extends AppCompatActivity {

    private static final int BLUE = Color.rgb(0, 136, 186);
    private static final int DARK = Color.rgb(3, 83, 124);
    private static final int MUTED = Color.rgb(90, 116, 130);
    private static final int CORAL = Color.rgb(238, 108, 112);

    private FirebaseFirestore db;
    private String donorId;
    private NeedNestPanels extraPanels;

    private TextView tvTotalDonations;
    private TextView tvPendingDonations;
    private TextView tvReceivedDonations;
    private TextView tvDonorPanelTitle;
    private TextView tvDonorPanelSubtitle;
    private TextView tvDonorPanelBody;
    private TextView tvDonorSectionHeading;

    private LinearLayout donorPanelList;
    private MaterialButton btnDonorPanelAction;

    private ListenerRegistration panelListener;
    private ListenerRegistration regularStatsListener;
    private ListenerRegistration foodStatsListener;

    private final int[] regularCounts = new int[3];
    private final int[] foodCounts = new int[3];

    private boolean regularLoaded;
    private boolean foodLoaded;
    private boolean regularError;
    private boolean foodError;

    private boolean offerFormOpen = false;
    private String offerRequirementId;

    private int selectedMenu = R.id.navBrowseNeeds;
    private Class<?> destination;

    private final int[] menuIds = {
            R.id.navBrowseNeeds,
            R.id.navDonateFood,
            R.id.navFindNgos,
            R.id.navMyDonations,
            R.id.navDonorMessages,
            R.id.navDonorImpact
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_donor_dashboard);
        SessionNavigator.enableKeyboardHandling(this);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            SessionNavigator.signOut(this);
            return;
        }

        donorId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        db = FirebaseFirestore.getInstance();

        tvTotalDonations = findViewById(R.id.tvTotalDonations);
        tvPendingDonations = findViewById(R.id.tvPendingDonations);
        tvReceivedDonations = findViewById(R.id.tvReceivedDonations);

        tvDonorPanelTitle = findViewById(R.id.tvDonorPanelTitle);
        tvDonorPanelSubtitle = findViewById(R.id.tvDonorPanelSubtitle);
        tvDonorPanelBody = findViewById(R.id.tvDonorPanelBody);
        tvDonorSectionHeading = findViewById(R.id.tvDonorSectionHeading);

        donorPanelList = findViewById(R.id.donorPanelList);
        btnDonorPanelAction = findViewById(R.id.btnDonorPanelAction);

        extraPanels = new NeedNestPanels(
                this, db, donorId, donorPanelList
        );

        // Round profile picture and registered name
        new NeedNestProfileHeader(
                this,
                R.id.imgDonorAvatar,
                R.id.navDonorProfile
        );

        findViewById(R.id.navDonorProfile)
                .setOnClickListener(
                        v -> showSection(R.id.navDonorProfile)
                );

        for (int id : menuIds) {
            View tab = findViewById(id);
            if (tab != null) {
                tab.setOnClickListener(v -> showSection(id));
            }
        }

        View logout = findViewById(R.id.navDonorLogout);
        if (logout != null) {
            logout.setOnClickListener(
                    v -> SessionNavigator.signOut(this)
            );
        }

        btnDonorPanelAction.setOnClickListener(v -> {
            if (offerFormOpen) {
                showSection(R.id.navBrowseNeeds);
            } else if (selectedMenu == R.id.navBrowseNeeds) {
                showSection(R.id.navMyDonations);
            } else if (destination != null) {
                startActivity(new Intent(this, destination));
            }
        });

        showSection(R.id.navBrowseNeeds);

        // Visible feature cards, colourful theme, four bottom tabs
        NeedNestDashboardRefresh.installDonor(this);
        highlightMenu();
    }

    private void highlightMenu() {
        NeedNestDashboardRefresh.highlightDonor(
                this, selectedMenu
        );
    }

    // ======================================
    // DONOR NAVIGATION
    // ======================================

    private void showSection(int id) {

        selectedMenu = id;
        offerFormOpen = false;
        offerRequirementId = null;

        highlightMenu();
        stopPanelListener();
        extraPanels.stop();

        donorPanelList.removeAllViews();
        destination = null;

        tvDonorPanelBody.setVisibility(View.VISIBLE);
        tvDonorSectionHeading.setVisibility(View.GONE);
        btnDonorPanelAction.setVisibility(View.VISIBLE);

        if (id == R.id.navBrowseNeeds) {

            setPanel(
                    "Browse NGO Needs",
                    "Explore what NGOs currently need",
                    "Choose a requirement to offer a donation.",
                    "My Donation History",
                    null
            );

            tvDonorSectionHeading.setText("Available Requirements");
            tvDonorSectionHeading.setVisibility(View.VISIBLE);

            loadActiveNeeds(50);

        } else if (id == R.id.navDonateFood) {

            setPanel(
                    "Donate Food",
                    "Share surplus food with an NGO",
                    "Create a food donation offer.",
                    "",
                    null
            );

            btnDonorPanelAction.setVisibility(View.GONE);
            extraPanels.showDonorFoodForm();

        } else if (id == R.id.navFindNgos) {

            setPanel(
                    "Find NGOs",
                    "Discover NGOs near your area",
                    "Search by NGO name or city.",
                    "",
                    null
            );

            btnDonorPanelAction.setVisibility(View.GONE);
            extraPanels.showNgoDirectory();

        } else if (id == R.id.navMyDonations) {

            setPanel(
                    "My Donations",
                    "Track your donation journey",
                    "See pending, accepted and received donations.",
                    "",
                    null
            );

            btnDonorPanelAction.setVisibility(View.GONE);
            extraPanels.showDonorHistory();

        } else if (id == R.id.navDonorMessages) {

            setPanel(
                    "Messages",
                    "Stay connected with NGOs",
                    "Continue previous conversations in real time.",
                    "Open Messages",
                    ChatListActivity.class
            );

            addInfoCard(
                    donorPanelList,
                    "Your Conversations",
                    "Open Messages to view your NGO chats."
            );

        } else if (id == R.id.navDonorImpact) {

            setPanel(
                    "My Impact",
                    "See the difference you are making",
                    "",
                    "",
                    null
            );

            tvDonorPanelBody.setVisibility(View.GONE);
            btnDonorPanelAction.setVisibility(View.GONE);
            extraPanels.showDonorImpact();

        } else if (id == R.id.navDonorProfile) {

            setPanel(
                    "My Profile",
                    "Edit your donor contact details",
                    "",
                    "",
                    null
            );

            tvDonorPanelBody.setVisibility(View.GONE);
            btnDonorPanelAction.setVisibility(View.GONE);
            extraPanels.showProfile();
        }
    }

    private void setPanel(
            String title,
            String subtitle,
            String description,
            String button,
            Class<?> nextActivity) {

        tvDonorPanelTitle.setText(title);
        tvDonorPanelSubtitle.setText(subtitle);
        tvDonorPanelBody.setText(description);
        btnDonorPanelAction.setText(button);
        destination = nextActivity;
    }

    // ======================================
    // BROWSE NGO REQUIREMENTS
    // ======================================

    private void loadActiveNeeds(int maximum) {

        donorPanelList.removeAllViews();

        EditText search = new EditText(this);
        search.setHint("Search an item or category");
        search.setSingleLine(true);
        search.setTextSize(14);
        donorPanelList.addView(search);

        Spinner priorityFilter = new Spinner(this);
        String[] priorities = {
                "All Priorities",
                "Urgent",
                "High",
                "Medium",
                "Low"
        };

        priorityFilter.setAdapter(
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        priorities
                )
        );

        donorPanelList.addView(priorityFilter);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        donorPanelList.addView(results);

        List<DocumentSnapshot> requirements = new ArrayList<>();

        Runnable refresh = () -> {

            if (selectedMenu != R.id.navBrowseNeeds || offerFormOpen) {
                return;
            }

            results.removeAllViews();

            String query = search.getText().toString()
                    .trim().toLowerCase(Locale.ROOT);

            String chosen = priorityFilter.getSelectedItem() == null
                    ? "All Priorities"
                    : priorityFilter.getSelectedItem().toString();

            List<DocumentSnapshot> sorted =
                    new ArrayList<>(requirements);

            Collections.sort(sorted, (a, b) ->
                    Integer.compare(
                            priorityRank(b.getString("priority")),
                            priorityRank(a.getString("priority"))
                    )
            );

            int shown = 0;

            for (DocumentSnapshot doc : sorted) {

                double available = availableQuantity(doc);
                if (available <= 0) continue;

                String item = safe(doc.getString("itemName"));
                String category = safe(doc.getString("category"));
                String priority = safe(doc.getString("priority"));
                String unit = safe(doc.getString("unit"));

                if (!(item + " " + category)
                        .toLowerCase(Locale.ROOT)
                        .contains(query)) {
                    continue;
                }

                if (!chosen.equals("All Priorities")
                        && !chosen.equals(priority)) {
                    continue;
                }

                if (shown >= maximum) break;
                shown++;

                addActionCard(
                        results,
                        item,
                        "Needed: " + format(available) + " " + unit
                                + "\nCategory: " + category
                                + "\nPriority: " + priority,
                        "Offer Donation",
                        () -> openOfferForm(doc.getId())
                );
            }

            if (shown == 0) {
                addInfoCard(
                        results,
                        "No matching requirements",
                        "Try another search or priority."
                );
            }
        };

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                refresh.run();
            }

            @Override
            public void afterTextChanged(Editable e) {}
        });

        priorityFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        refresh.run();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                }
        );

        panelListener = db.collection("requirements")
                .whereEqualTo("status", "active")
                .limit(100)
                .addSnapshotListener((snapshot, error) -> {

                    if (selectedMenu != R.id.navBrowseNeeds
                            || offerFormOpen) {
                        return;
                    }

                    requirements.clear();

                    if (error != null) {
                        results.removeAllViews();
                        addInfoCard(
                                results,
                                "Cannot load requirements",
                                safe(error.getMessage())
                        );
                        return;
                    }

                    if (snapshot != null) {
                        requirements.addAll(snapshot.getDocuments());
                    }

                    refresh.run();
                });
    }

    private int priorityRank(String p) {
        if ("Urgent".equals(p)) return 4;
        if ("High".equals(p)) return 3;
        if ("Medium".equals(p)) return 2;
        if ("Low".equals(p)) return 1;
        return 0;
    }

    // ======================================
    // INLINE DONATION FORM
    // ======================================

    private void openOfferForm(String requirementId) {

        stopPanelListener();

        offerFormOpen = true;
        offerRequirementId = requirementId;
        selectedMenu = R.id.navBrowseNeeds;

        highlightMenu();

        donorPanelList.removeAllViews();
        tvDonorSectionHeading.setVisibility(View.GONE);

        tvDonorPanelTitle.setText("Offer a Donation");
        tvDonorPanelSubtitle.setText(
                "Choose how much you would like to give"
        );

        tvDonorPanelBody.setText("Loading requirement...");
        btnDonorPanelAction.setText("Back to Needs");

        db.collection("requirements")
                .document(requirementId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (isStillEditing(requirementId)) {
                        showOfferForm(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isStillEditing(requirementId)) {
                        tvDonorPanelBody.setText(
                                "Unable to load requirement."
                        );
                    }
                });
    }

    private boolean isStillEditing(String requirementId) {
        return !isFinishing()
                && offerFormOpen
                && selectedMenu == R.id.navBrowseNeeds
                && requirementId.equals(offerRequirementId);
    }

    private void showOfferForm(DocumentSnapshot req) {

        donorPanelList.removeAllViews();

        if (!req.exists()
                || !"active".equals(req.getString("status"))) {
            tvDonorPanelBody.setText(
                    "This requirement is no longer available."
            );
            return;
        }

        double available = availableQuantity(req);
        String ngoId = req.getString("ngoId");
        String unit = req.getString("unit");

        if (available <= 0 || ngoId == null
                || ngoId.isEmpty() || unit == null
                || unit.isEmpty()) {

            tvDonorPanelBody.setText(
                    "This requirement cannot receive offers."
            );
            return;
        }

        tvDonorPanelBody.setText(
                "The NGO will review and accept your offer."
        );

        LinearLayout form = makeCard(donorPanelList);

        form.addView(makeText(
                safe(req.getString("itemName")), 17, true
        ));

        form.addView(makeText(
                "Available: " + format(available) + " " + unit
                        + "\nCategory: "
                        + safe(req.getString("category"))
                        + "\nPriority: "
                        + safe(req.getString("priority")),
                12,
                false
        ));

        form.addView(makeText(
                "Quantity to donate (" + unit + ")",
                13,
                true
        ));

        EditText quantityInput = new EditText(this);
        quantityInput.setHint("Enter quantity");
        quantityInput.setSingleLine(true);
        quantityInput.setInputType(
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        form.addView(quantityInput);

        Button send = makeButton(form, "Send Donation Offer");
        Button cancel = makeButton(form, "Cancel");

        cancel.setBackgroundTintList(
                ColorStateList.valueOf(0xFFFFE4E2)
        );
        cancel.setTextColor(DARK);

        cancel.setOnClickListener(
                v -> showSection(R.id.navBrowseNeeds)
        );

        send.setOnClickListener(v -> {

            double quantity;

            try {
                quantity = Double.parseDouble(
                        quantityInput.getText().toString().trim()
                );
            } catch (NumberFormatException e) {
                quantityInput.setError("Enter a valid quantity");
                return;
            }

            if (Double.isNaN(quantity)
                    || Double.isInfinite(quantity)
                    || quantity <= 0
                    || quantity > available) {

                quantityInput.setError(
                        "Enter a quantity up to " + format(available)
                );
                return;
            }

            send.setEnabled(false);
            send.setText("Sending...");

            submitOffer(req.getId(), quantity, send);
        });
    }

    private void submitOffer(
            String requirementId,
            double quantity,
            Button send) {

        if (FirebaseAuth.getInstance().getCurrentUser() == null
                || !donorId.equals(
                FirebaseAuth.getInstance()
                        .getCurrentUser().getUid())) {

            resetSendButton(send);
            toast("Please sign in again");
            return;
        }

        db.collection("requirements")
                .document(requirementId)
                .get(Source.SERVER)
                .addOnSuccessListener(req -> {

                    if (!isStillEditing(requirementId)) return;

                    double available = req.exists()
                            ? availableQuantity(req) : 0;

                    String ngoId = req.getString("ngoId");
                    String unit = req.getString("unit");

                    if (!req.exists()
                            || !"active".equals(req.getString("status"))
                            || ngoId == null || ngoId.isEmpty()
                            || unit == null || unit.isEmpty()
                            || available < quantity) {

                        resetSendButton(send);
                        toast("Quantity changed. Please try again.");
                        showSection(R.id.navBrowseNeeds);
                        return;
                    }

                    Map<String, Object> donation = new HashMap<>();

                    donation.put("requirementId", requirementId);
                    donation.put("donorId", donorId);
                    donation.put("ngoId", ngoId);
                    donation.put("quantity", quantity);
                    donation.put("unit", unit);
                    donation.put("status", "pending");
                    donation.put(
                            "createdAt",
                            FieldValue.serverTimestamp()
                    );

                    db.collection("donations")
                            .add(donation)
                            .addOnSuccessListener(ref -> {
                                toast("Donation offer sent successfully!");
                                showSection(R.id.navMyDonations);
                            })
                            .addOnFailureListener(e -> {
                                if (isStillEditing(requirementId)) {
                                    resetSendButton(send);
                                    toast("Failed: " + safe(e.getMessage()));
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    if (isStillEditing(requirementId)) {
                        resetSendButton(send);
                        toast(safe(e.getMessage()));
                    }
                });
    }

    private void resetSendButton(Button button) {
        button.setEnabled(true);
        button.setText("Send Donation Offer");
    }

    private double availableQuantity(DocumentSnapshot doc) {
        return Math.max(
                0,
                number(doc, "quantityRequired")
                        - number(doc, "quantityReserved")
                        - number(doc, "quantityReceived")
        );
    }

    // ======================================
    // LIVE FIREBASE COUNTERS
    // ======================================

    private void startStats() {

        stopStats();

        regularLoaded = false;
        foodLoaded = false;
        regularError = false;
        foodError = false;

        tvTotalDonations.setText("...");
        tvPendingDonations.setText("...");
        tvReceivedDonations.setText("...");

        regularStatsListener = db.collection("donations")
                .whereEqualTo("donorId", donorId)
                .addSnapshotListener((snap, error) -> {
                    regularLoaded = true;
                    regularError = error != null;

                    if (error == null && snap != null) {
                        countStatuses(
                                snap.getDocuments(),
                                regularCounts
                        );
                    }
                    updateStats();
                });

        foodStatsListener = db.collection("foodDonations")
                .whereEqualTo("donorId", donorId)
                .addSnapshotListener((snap, error) -> {
                    foodLoaded = true;
                    foodError = error != null;

                    if (error == null && snap != null) {
                        countStatuses(
                                snap.getDocuments(),
                                foodCounts
                        );
                    }
                    updateStats();
                });
    }

    private void countStatuses(
            List<DocumentSnapshot> docs,
            int[] counts) {

        counts[0] = docs.size();
        counts[1] = 0;
        counts[2] = 0;

        for (DocumentSnapshot doc : docs) {

            String status = doc.getString("status");

            if ("pending".equals(status)) counts[1]++;
            if ("received".equals(status)) counts[2]++;
        }
    }

    private void updateStats() {

        if (!regularLoaded || !foodLoaded) return;

        if (regularError || foodError) {
            tvTotalDonations.setText("--");
            tvPendingDonations.setText("--");
            tvReceivedDonations.setText("--");
            return;
        }

        tvTotalDonations.setText(
                String.valueOf(regularCounts[0] + foodCounts[0])
        );
        tvPendingDonations.setText(
                String.valueOf(regularCounts[1] + foodCounts[1])
        );
        tvReceivedDonations.setText(
                String.valueOf(regularCounts[2] + foodCounts[2])
        );
    }

    // ======================================
    // COLOURFUL DONATION CARDS
    // ======================================

    private LinearLayout makeCard(LinearLayout parent) {

        MaterialCardView card = new MaterialCardView(this);

        card.setRadius(dp(17));
        card.setCardElevation(dp(2));
        card.setCardBackgroundColor(0xFFEFF9FC);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);

        parent.addView(card, params);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(
                dp(14), dp(12), dp(14), dp(12)
        );
        card.addView(body);

        return body;
    }

    private TextView makeText(
            String value, int size, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(bold ? DARK : MUTED);
        text.setPadding(0, dp(5), 0, dp(5));

        if (bold) {
            text.setTypeface(null, 1);
        }
        return text;
    }

    private Button makeButton(
            LinearLayout parent, String label) {

        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                ColorStateList.valueOf(BLUE)
        );

        parent.addView(button);
        return button;
    }

    private void addInfoCard(
            LinearLayout parent,
            String title,
            String description) {

        addActionCard(parent, title, description, null, null);
    }

    private void addActionCard(
            LinearLayout parent,
            String title,
            String description,
            String buttonText,
            Runnable action) {

        LinearLayout body = makeCard(parent);

        body.addView(makeText(
                title.isEmpty() ? "Requirement" : title,
                14, true
        ));

        body.addView(makeText(
                description == null ? "" : description,
                12, false
        ));

        if (buttonText != null && action != null) {
            Button button = makeButton(body, buttonText);

            button.setOnClickListener(v -> action.run());
        }
    }

    private double number(DocumentSnapshot doc, String field) {
        Object value = doc.get(field);
        return value instanceof Number
                ? ((Number) value).doubleValue() : 0;
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.2f", value);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {
        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    // ======================================
    // CLEANUP AND LIFECYCLE
    // ======================================

    private void stopPanelListener() {
        if (panelListener != null) {
            panelListener.remove();
            panelListener = null;
        }
    }

    private void stopStats() {

        if (regularStatsListener != null) {
            regularStatsListener.remove();
            regularStatsListener = null;
        }

        if (foodStatsListener != null) {
            foodStatsListener.remove();
            foodStatsListener = null;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (donorId == null) return;

        startStats();

        if (panelListener == null && !offerFormOpen) {
            showSection(selectedMenu);
        }

        highlightMenu();
    }

    @Override
    protected void onStop() {
        stopPanelListener();

        if (extraPanels != null) {
            extraPanels.stop();
        }

        stopStats();
        super.onStop();
    }
}
