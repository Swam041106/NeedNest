
package com.example.neednest;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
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
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class NgoDashboardActivity extends AppCompatActivity {

    // NGO Coral, Teal and Peach theme
    private static final int CORAL = Color.rgb(183, 79, 90);
    private static final int DARK = Color.rgb(142, 56, 67);
    private static final int TEAL = Color.rgb(8, 125, 131);
    private static final int RED = Color.rgb(189, 47, 65);

    private FirebaseFirestore db;
    private String ngoId;

    private TextView tvRequirementsCount;
    private TextView tvIncomingCount;
    private TextView tvReceivedCount;

    private TextView tvPanelTitle;
    private TextView tvPanelSubtitle;
    private TextView tvPanelBody;
    private TextView tvRecentSection;

    private LinearLayout panelListContainer;
    private MaterialButton btnOpenPanel;
    private View inlinePostForm;

    private EditText etInlineItem;
    private EditText etInlineQuantity;
    private EditText etInlineDescription;

    private Spinner spinnerInlineCategory;
    private Spinner spinnerInlineUnit;
    private Spinner spinnerInlinePriority;

    private TextView tvInlineNeedBy;
    private Button btnInlineDraft;
    private Button btnInlinePost;

    private String needByDate = "";

    private NeedNestPanels extraPanels;

    private ListenerRegistration requirementsStatsListener;
    private ListenerRegistration donationsStatsListener;
    private ListenerRegistration panelListener;

    private int selectedMenuId = R.id.cardPostRequirement;
    private Class<?> selectedDestination;

    private final int[] menuIds = {
            R.id.cardPostRequirement,
            R.id.cardIncoming,
            R.id.cardMessages,
            R.id.btnFoodOffers,
            R.id.btnMyRequirements,
            R.id.btnSetNgoLocation,
            R.id.navNgoImpact
    };

    // ======================================
    // ON CREATE
    // ======================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_ngo_dashboard);
        SessionNavigator.enableKeyboardHandling(this);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            SessionNavigator.signOut(this);
            return;
        }

        ngoId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        db = FirebaseFirestore.getInstance();

        tvRequirementsCount = findViewById(R.id.tvRequirementsCount);
        tvIncomingCount = findViewById(R.id.tvIncomingCount);
        tvReceivedCount = findViewById(R.id.tvReceivedCount);

        tvPanelTitle = findViewById(R.id.tvPanelTitle);
        tvPanelSubtitle = findViewById(R.id.tvPanelSubtitle);
        tvPanelBody = findViewById(R.id.tvPanelBody);
        tvRecentSection = findViewById(R.id.tvRecentSection);

        panelListContainer = findViewById(R.id.panelListContainer);
        btnOpenPanel = findViewById(R.id.btnOpenPanel);
        inlinePostForm = findViewById(R.id.inlinePostForm);

        extraPanels = new NeedNestPanels(
                this,
                db,
                ngoId,
                panelListContainer
        );

        // Circular profile photo and registered NGO name
        new NeedNestProfileHeader(
                this,
                R.id.imgNgoAvatar,
                R.id.navNgoProfile
        );

        findViewById(R.id.navNgoProfile)
                .setOnClickListener(
                        v -> showSection(R.id.navNgoProfile)
                );

        setupPostForm();
        setupNavigation();

        showSection(R.id.cardPostRequirement);

        // Show visible feature shortcuts and Coral theme
        NeedNestDashboardRefresh.installNgo(this);
        highlightBottomNavigation();
    }

    // ======================================
    // BOTTOM NAVIGATION
    // ======================================

    private void setupNavigation() {

        for (int id : menuIds) {

            View tab = findViewById(id);

            if (tab != null) {
                tab.setOnClickListener(v -> showSection(id));
            }
        }

        View logout = findViewById(R.id.tvLogout);

        if (logout != null) {
            logout.setOnClickListener(
                    v -> SessionNavigator.signOut(this)
            );
        }

        btnOpenPanel.setOnClickListener(v -> {

            if (selectedDestination != null) {
                startActivity(new Intent(
                        this,
                        selectedDestination
                ));
            }
        });
    }

    private void highlightBottomNavigation() {

        NeedNestDashboardRefresh.highlightNgo(
                this,
                selectedMenuId
        );
    }

    // ======================================
    // NGO FEATURE NAVIGATION
    // ======================================

    private void showSection(int menuId) {

        selectedMenuId = menuId;
        highlightBottomNavigation();

        stopPanelListener();
        extraPanels.stop();

        panelListContainer.removeAllViews();

        selectedDestination = null;

        btnOpenPanel.setVisibility(View.VISIBLE);
        tvPanelBody.setVisibility(View.VISIBLE);
        inlinePostForm.setVisibility(View.GONE);
        tvRecentSection.setVisibility(View.GONE);

        if (menuId == R.id.cardPostRequirement) {

            setPanel(
                    "Post a Requirement",
                    "Tell donors what your NGO needs",
                    "",
                    "",
                    null
            );

            tvPanelBody.setVisibility(View.GONE);
            btnOpenPanel.setVisibility(View.GONE);

            inlinePostForm.setVisibility(View.VISIBLE);
            tvRecentSection.setVisibility(View.VISIBLE);

            loadRequirements(3);

        } else if (menuId == R.id.cardIncoming) {

            setPanel(
                    "Incoming Donations",
                    "Review and manage donation offers",
                    "",
                    "",
                    null
            );

            tvPanelBody.setVisibility(View.GONE);
            btnOpenPanel.setVisibility(View.GONE);

            loadIncomingDonations();

        } else if (menuId == R.id.cardMessages) {

            setPanel(
                    "Messages",
                    "Stay connected with donors",
                    "Continue existing conversations in real time.",
                    "Open Messages",
                    ChatListActivity.class
            );

            addInfoCard(
                    "Your Conversations",
                    "Open Messages to chat with donors."
            );

        } else if (menuId == R.id.btnFoodOffers) {

            setPanel(
                    "Incoming Food Offers",
                    "Manage surplus food donations",
                    "Accept, reject or confirm food deliveries.",
                    "",
                    null
            );

            btnOpenPanel.setVisibility(View.GONE);
            extraPanels.showNgoFoodOffers();

        } else if (menuId == R.id.btnMyRequirements) {

            setPanel(
                    "My Requirements",
                    "Track needs and fulfilment",
                    "View required, reserved and received quantities.",
                    "Open Full Requirements",
                    MyRequirementsActivity.class
            );

            tvRecentSection.setVisibility(View.VISIBLE);
            loadRequirements(50);

        } else if (menuId == R.id.btnSetNgoLocation) {

            setPanel(
                    "NGO Location",
                    "Help donors find your NGO",
                    "Update your public drop-off address.",
                    "",
                    null
            );

            btnOpenPanel.setVisibility(View.GONE);
            extraPanels.showNgoLocation();

        } else if (menuId == R.id.navNgoImpact) {

            setPanel(
                    "NGO Impact",
                    "Your community contribution",
                    "",
                    "",
                    null
            );

            tvPanelBody.setVisibility(View.GONE);
            btnOpenPanel.setVisibility(View.GONE);

            extraPanels.showNgoImpact();

        } else if (menuId == R.id.navNgoProfile) {

            setPanel(
                    "My Profile",
                    "Edit NGO contact details",
                    "",
                    "",
                    null
            );

            tvPanelBody.setVisibility(View.GONE);
            btnOpenPanel.setVisibility(View.GONE);

            extraPanels.showProfile();
        }
    }

    private void setPanel(
            String title,
            String subtitle,
            String description,
            String buttonText,
            Class<?> destination) {

        tvPanelTitle.setText(title);
        tvPanelSubtitle.setText(subtitle);
        tvPanelBody.setText(description);
        btnOpenPanel.setText(buttonText);

        selectedDestination = destination;
    }

    // ======================================
    // NGO POST REQUIREMENT FORM
    // ======================================

    private void setupPostForm() {

        etInlineItem = findViewById(R.id.etInlineItem);
        etInlineQuantity = findViewById(R.id.etInlineQuantity);
        etInlineDescription = findViewById(R.id.etInlineDescription);

        spinnerInlineCategory =
                findViewById(R.id.spinnerInlineCategory);

        spinnerInlineUnit =
                findViewById(R.id.spinnerInlineUnit);

        spinnerInlinePriority =
                findViewById(R.id.spinnerInlinePriority);

        tvInlineNeedBy = findViewById(R.id.tvInlineNeedBy);
        btnInlineDraft = findViewById(R.id.btnInlineDraft);
        btnInlinePost = findViewById(R.id.btnInlinePost);

        setSpinner(
                spinnerInlineCategory,
                new String[]{
                        "Groceries",
                        "Food",
                        "Clothes",
                        "Essentials",
                        "Other"
                }
        );

        setSpinner(
                spinnerInlineUnit,
                new String[]{
                        "kg",
                        "packets",
                        "pieces",
                        "meals",
                        "litres"
                }
        );

        setSpinner(
                spinnerInlinePriority,
                new String[]{
                        "Low",
                        "Medium",
                        "High",
                        "Urgent"
                }
        );

        restoreDraft();

        tvInlineNeedBy.setOnClickListener(v -> {

            Calendar now = Calendar.getInstance();

            DatePickerDialog picker =
                    new DatePickerDialog(
                            this,
                            (view, year, month, day) -> {

                                needByDate = String.format(
                                        Locale.US,
                                        "%04d-%02d-%02d",
                                        year,
                                        month + 1,
                                        day
                                );

                                tvInlineNeedBy.setText(needByDate);
                            },
                            now.get(Calendar.YEAR),
                            now.get(Calendar.MONTH),
                            now.get(Calendar.DAY_OF_MONTH)
                    );

            picker.getDatePicker().setMinDate(
                    System.currentTimeMillis() - 1000
            );

            picker.show();
        });

        // Coral Post button
        btnInlinePost.setBackgroundTintList(
                ColorStateList.valueOf(CORAL)
        );

        btnInlinePost.setTextColor(Color.WHITE);

        // Peach Save Draft button
        btnInlineDraft.setBackgroundTintList(
                ColorStateList.valueOf(0xFFFFE8E4)
        );

        btnInlineDraft.setTextColor(DARK);

        btnInlineDraft.setOnClickListener(v -> saveDraft());
        btnInlinePost.setOnClickListener(v -> publishRequirement());
    }

    private void setSpinner(
            Spinner spinner,
            String[] choices) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        choices
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    // ======================================
    // SAVE AND RESTORE REQUIREMENT DRAFT
    // ======================================

    private SharedPreferences draftPreferences() {

        return getSharedPreferences(
                "ngo_requirement_draft_" + ngoId,
                MODE_PRIVATE
        );
    }

    private void saveDraft() {

        draftPreferences().edit()
                .putString(
                        "item",
                        etInlineItem.getText().toString()
                )
                .putString(
                        "quantity",
                        etInlineQuantity.getText().toString()
                )
                .putString(
                        "description",
                        etInlineDescription.getText().toString()
                )
                .putInt(
                        "category",
                        spinnerInlineCategory.getSelectedItemPosition()
                )
                .putInt(
                        "unit",
                        spinnerInlineUnit.getSelectedItemPosition()
                )
                .putInt(
                        "priority",
                        spinnerInlinePriority.getSelectedItemPosition()
                )
                .putString("needBy", needByDate)
                .apply();

        toast("Draft saved on this phone");
    }

    private void restoreDraft() {

        SharedPreferences draft = draftPreferences();

        etInlineItem.setText(
                draft.getString("item", "")
        );

        etInlineQuantity.setText(
                draft.getString("quantity", "")
        );

        etInlineDescription.setText(
                draft.getString("description", "")
        );

        spinnerInlineCategory.setSelection(
                draft.getInt("category", 0)
        );

        spinnerInlineUnit.setSelection(
                draft.getInt("unit", 0)
        );

        spinnerInlinePriority.setSelection(
                draft.getInt("priority", 1)
        );

        needByDate = draft.getString("needBy", "");

        tvInlineNeedBy.setText(
                needByDate.isEmpty()
                        ? "Select date"
                        : needByDate
        );
    }

    // ======================================
    // POST REQUIREMENT TO FIRESTORE
    // ======================================

    private void publishRequirement() {

        if (!signedInAsNgo()) return;

        String item = etInlineItem.getText()
                .toString().trim();

        String quantityText = etInlineQuantity.getText()
                .toString().trim();

        String description = etInlineDescription.getText()
                .toString().trim();

        if (item.isEmpty() || item.length() > 120) {

            etInlineItem.setError(
                    "Enter a valid item name (max 120 characters)"
            );
            return;
        }

        double quantity;

        try {
            quantity = Double.parseDouble(quantityText);

        } catch (NumberFormatException e) {
            etInlineQuantity.setError("Enter a valid quantity");
            return;
        }

        if (Double.isNaN(quantity)
                || Double.isInfinite(quantity)
                || quantity <= 0
                || quantity > 1000000) {

            etInlineQuantity.setError(
                    "Enter a positive quantity up to 1,000,000"
            );
            return;
        }

        if (!needByDate.isEmpty()) {

            description = "Needed by: " + needByDate
                    + (description.isEmpty()
                    ? ""
                    : "\n" + description);
        }

        Map<String, Object> requirement = new HashMap<>();

        requirement.put("ngoId", ngoId);
        requirement.put("itemName", item);
        requirement.put(
                "category",
                spinnerInlineCategory.getSelectedItem().toString()
        );

        requirement.put("quantityRequired", quantity);
        requirement.put("quantityReserved", 0);
        requirement.put("quantityReceived", 0);

        requirement.put(
                "unit",
                spinnerInlineUnit.getSelectedItem().toString()
        );

        requirement.put(
                "priority",
                spinnerInlinePriority.getSelectedItem().toString()
        );

        requirement.put("description", description);
        requirement.put("status", "active");

        requirement.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        btnInlinePost.setEnabled(false);
        btnInlinePost.setText("Posting...");

        db.collection("requirements")
                .add(requirement)
                .addOnSuccessListener(ref -> {

                    btnInlinePost.setEnabled(true);
                    btnInlinePost.setText("Post Requirement");

                    draftPreferences().edit().clear().apply();

                    etInlineItem.setText("");
                    etInlineQuantity.setText("");
                    etInlineDescription.setText("");

                    needByDate = "";
                    tvInlineNeedBy.setText("Select date");

                    toast("Requirement posted successfully");
                })
                .addOnFailureListener(e -> {

                    btnInlinePost.setEnabled(true);
                    btnInlinePost.setText("Post Requirement");

                    toast(
                            "Unable to post: " + safe(e.getMessage())
                    );
                });
    }

    // ======================================
    // LIVE REQUIREMENTS
    // ======================================

    private void loadRequirements(int maximum) {

        panelListener = db.collection("requirements")
                .whereEqualTo("ngoId", ngoId)
                .addSnapshotListener((snapshot, error) -> {

                    if (selectedMenuId != R.id.cardPostRequirement
                            && selectedMenuId != R.id.btnMyRequirements) {
                        return;
                    }

                    panelListContainer.removeAllViews();

                    if (error != null) {

                        addInfoCard(
                                "Unable to load requirements",
                                safe(error.getMessage())
                        );
                        return;
                    }

                    if (snapshot == null || snapshot.isEmpty()) {

                        addInfoCard(
                                "No requirements yet",
                                "Create your first requirement."
                        );
                        return;
                    }

                    int shown = 0;

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        if (shown >= maximum) break;
                        shown++;

                        double required =
                                number(doc, "quantityRequired");

                        double reserved =
                                number(doc, "quantityReserved");

                        double received =
                                number(doc, "quantityReceived");

                        double remaining = Math.max(
                                0,
                                required - reserved - received
                        );

                        String item =
                                safe(doc.getString("itemName"));

                        String unit =
                                safe(doc.getString("unit"));

                        addInfoCard(
                                item.isEmpty() ? "Requirement" : item,
                                "Required: " + format(required) + " " + unit
                                        + "\nReserved: " + format(reserved)
                                        + "\nReceived: " + format(received)
                                        + "\nStill needed: "
                                        + format(remaining) + " " + unit
                        );
                    }
                });
    }

    // ======================================
    // INCOMING DONATIONS
    // ======================================

    private void loadIncomingDonations() {

        addInfoCard(
                "Loading Donations",
                "Checking the latest donor offers..."
        );

        panelListener = db.collection("donations")
                .whereEqualTo("ngoId", ngoId)
                .addSnapshotListener((snapshot, error) -> {

                    if (selectedMenuId != R.id.cardIncoming) {
                        return;
                    }

                    panelListContainer.removeAllViews();

                    if (error != null) {

                        addInfoCard(
                                "Unable to load donations",
                                safe(error.getMessage())
                        );
                        return;
                    }

                    if (snapshot == null || snapshot.isEmpty()) {

                        addInfoCard(
                                "No incoming donations",
                                "New donor offers will appear here."
                        );
                        return;
                    }

                    int pending = 0;

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        if ("pending".equals(
                                doc.getString("status"))) {
                            pending++;
                        }
                    }

                    addInfoCard(
                            "Donation Overview",
                            "Total: " + snapshot.size()
                                    + " | Pending: " + pending
                    );

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        addDonationCard(doc);
                    }
                });
    }

    // ======================================
    // NGO DONATION CARD
    // ======================================

    private void addDonationCard(DocumentSnapshot doc) {

        String donationId = doc.getId();
        String status = safe(doc.getString("status"));

        double quantity = number(doc, "quantity");
        String unit = safe(doc.getString("unit"));

        LinearLayout body = makeCard();

        TextView itemTitle = makeText(
                "Donation Offer",
                16,
                true
        );

        body.addView(itemTitle);

        body.addView(makeText(
                "Quantity: " + format(quantity) + " " + unit
                        + "\nStatus: "
                        + status.toUpperCase(Locale.ROOT),
                12,
                false
        ));

        // Accept or reject pending donation
        if ("pending".equals(status)) {

            Button accept = makeButton(
                    body, "Accept Donation", TEAL
            );

            Button reject = makeButton(
                    body, "Reject Donation", RED
            );

            accept.setOnClickListener(v ->
                    confirmAction(
                            "Accept Donation",
                            "Accept this donation offer?",
                            () -> updateDonationStatus(
                                    donationId,
                                    true,
                                    accept,
                                    reject
                            )
                    )
            );

            reject.setOnClickListener(v ->
                    confirmAction(
                            "Reject Donation",
                            "Reject this donation offer?",
                            () -> updateDonationStatus(
                                    donationId,
                                    false,
                                    accept,
                                    reject
                            )
                    )
            );
        }

        // Real-time chat after donation acceptance
        if ("accepted".equals(status)
                || "received".equals(status)) {

            Button chat = makeButton(
                    body, "Chat with Donor", CORAL
            );

            chat.setOnClickListener(v -> {

                Intent intent = new Intent(
                        this,
                        ChatActivity.class
                );

                intent.putExtra("donationId", donationId);
                startActivity(intent);
            });
        }

        if ("accepted".equals(status)) {

            Button receivedButton = makeButton(
                    body,
                    "Mark as Received",
                    TEAL
            );

            receivedButton.setOnClickListener(v ->
                    confirmAction(
                            "Confirm Receipt",
                            "Have you physically received this donation?",
                            () -> markDonationReceived(
                                    donationId,
                                    receivedButton
                            )
                    )
            );
        }

        if ("received".equals(status)) {

            body.addView(makeText(
                    "Donation successfully received",
                    12,
                    false
            ));
        }

        if ("rejected".equals(status)) {

            body.addView(makeText(
                    "This offer was declined.",
                    12,
                    false
            ));
        }

        // Show related requirement item
        String requirementId = doc.getString("requirementId");

        if (requirementId != null && !requirementId.isEmpty()) {

            db.collection("requirements")
                    .document(requirementId)
                    .get()
                    .addOnSuccessListener(req -> {

                        if (req.exists()) {

                            String item =
                                    req.getString("itemName");

                            if (item != null) {
                                itemTitle.setText(item);
                            }
                        }
                    });
        }
    }

    private void confirmAction(
            String title,
            String message,
            Runnable action) {

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        "Confirm",
                        (dialog, which) -> action.run()
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ======================================
    // ACCEPT OR REJECT A DONATION
    // ======================================

    private void updateDonationStatus(
            String donationId,
            boolean accept,
            Button acceptButton,
            Button rejectButton) {

        if (!signedInAsNgo()) return;

        acceptButton.setEnabled(false);
        rejectButton.setEnabled(false);

        DocumentReference donationRef =
                db.collection("donations")
                        .document(donationId);

        db.runTransaction(transaction -> {

            DocumentSnapshot donation =
                    transaction.get(donationRef);

            if (!donation.exists()
                    || !ngoId.equals(
                    donation.getString("ngoId"))
                    || !"pending".equals(
                    donation.getString("status"))) {

                throw transactionError(
                        "Donation is no longer pending"
                );
            }

            if (accept) {

                String requirementId =
                        donation.getString("requirementId");

                if (requirementId == null
                        || requirementId.isEmpty()) {

                    throw transactionError(
                            "Missing requirement ID"
                    );
                }

                DocumentReference requirementRef =
                        db.collection("requirements")
                                .document(requirementId);

                DocumentSnapshot requirement =
                        transaction.get(requirementRef);

                if (!requirement.exists()
                        || !ngoId.equals(
                        requirement.getString("ngoId"))
                        || !"active".equals(
                        requirement.getString("status"))) {

                    throw transactionError(
                            "Requirement not available"
                    );
                }

                double quantity =
                        number(donation, "quantity");

                double required =
                        number(requirement, "quantityRequired");

                double reserved =
                        number(requirement, "quantityReserved");

                double received =
                        number(requirement, "quantityReceived");

                if (quantity <= 0
                        || reserved + received + quantity > required) {

                    throw transactionError(
                            "Not enough quantity remaining"
                    );
                }

                // Reserve the accepted quantity atomically
                transaction.update(
                        requirementRef,
                        "quantityReserved",
                        reserved + quantity,
                        "lastAcceptedDonationId",
                        donationId
                );
            }

            transaction.update(
                    donationRef,
                    "status",
                    accept ? "accepted" : "rejected"
            );

            return null;

        }).addOnSuccessListener(result -> {

            toast(
                    accept
                            ? "Donation accepted"
                            : "Donation rejected"
            );

        }).addOnFailureListener(e -> {

            acceptButton.setEnabled(true);
            rejectButton.setEnabled(true);

            toast(
                    "Update failed: " + safe(e.getMessage())
            );
        });
    }

    // ======================================
    // MARK DONATION AS RECEIVED
    // ======================================

    private void markDonationReceived(
            String donationId,
            Button button) {

        if (!signedInAsNgo()) return;

        button.setEnabled(false);
        button.setText("Updating...");

        DocumentReference donationRef =
                db.collection("donations")
                        .document(donationId);

        db.runTransaction(transaction -> {

            DocumentSnapshot donation =
                    transaction.get(donationRef);

            if (!donation.exists()
                    || !ngoId.equals(
                    donation.getString("ngoId"))
                    || !"accepted".equals(
                    donation.getString("status"))) {

                throw transactionError(
                        "Donation is not accepted"
                );
            }

            String requirementId =
                    donation.getString("requirementId");

            if (requirementId == null
                    || requirementId.isEmpty()) {

                throw transactionError(
                        "Missing requirement ID"
                );
            }

            DocumentReference requirementRef =
                    db.collection("requirements")
                            .document(requirementId);

            DocumentSnapshot requirement =
                    transaction.get(requirementRef);

            if (!requirement.exists()
                    || !ngoId.equals(
                    requirement.getString("ngoId"))
                    || !"active".equals(
                    requirement.getString("status"))) {

                throw transactionError(
                        "Requirement unavailable"
                );
            }

            double quantity =
                    number(donation, "quantity");

            double required =
                    number(requirement, "quantityRequired");

            double reserved =
                    number(requirement, "quantityReserved");

            double received =
                    number(requirement, "quantityReceived");

            if (quantity <= 0
                    || reserved < quantity
                    || received + quantity > required) {

                throw transactionError(
                        "Invalid quantity for receipt"
                );
            }

            // Transfer quantity from reserved to received
            transaction.update(
                    requirementRef,
                    "quantityReserved",
                    reserved - quantity,
                    "quantityReceived",
                    received + quantity,
                    "lastReceivedDonationId",
                    donationId
            );

            transaction.update(
                    donationRef,
                    "status",
                    "received"
            );

            return null;

        }).addOnSuccessListener(result -> {

            toast("Donation marked as received");

        }).addOnFailureListener(e -> {

            button.setEnabled(true);
            button.setText("Mark as Received");

            toast(
                    "Update failed: " + safe(e.getMessage())
            );
        });
    }

    private FirebaseFirestoreException transactionError(
            String message) {

        return new FirebaseFirestoreException(
                message,
                FirebaseFirestoreException.Code.ABORTED
        );
    }

    private boolean signedInAsNgo() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null
                || !ngoId.equals(
                FirebaseAuth.getInstance()
                        .getCurrentUser().getUid())) {

            toast("Please sign in again");
            return false;
        }

        return true;
    }

    // ======================================
    // LIVE NGO COUNTERS
    // ======================================

    private void startStatsListeners() {

        stopStatsListeners();

        tvRequirementsCount.setText("...");
        tvIncomingCount.setText("...");
        tvReceivedCount.setText("...");

        requirementsStatsListener =
                db.collection("requirements")
                        .whereEqualTo("ngoId", ngoId)
                        .addSnapshotListener((snapshot, error) -> {

                            if (error != null) {
                                tvRequirementsCount.setText("--");
                                return;
                            }

                            tvRequirementsCount.setText(
                                    snapshot == null
                                            ? "0"
                                            : String.valueOf(snapshot.size())
                            );
                        });

        donationsStatsListener =
                db.collection("donations")
                        .whereEqualTo("ngoId", ngoId)
                        .addSnapshotListener((snapshot, error) -> {

                            if (error != null) {
                                tvIncomingCount.setText("--");
                                tvReceivedCount.setText("--");
                                return;
                            }

                            int pending = 0;
                            int received = 0;

                            if (snapshot != null) {

                                for (DocumentSnapshot doc :
                                        snapshot.getDocuments()) {

                                    String status =
                                            doc.getString("status");

                                    if ("pending".equals(status)) {
                                        pending++;
                                    }

                                    if ("received".equals(status)) {
                                        received++;
                                    }
                                }
                            }

                            tvIncomingCount.setText(
                                    String.valueOf(pending)
                            );

                            tvReceivedCount.setText(
                                    String.valueOf(received)
                            );
                        });
    }

    // ======================================
    // COLOURFUL NGO CARDS
    // ======================================

    private LinearLayout makeCard() {

        MaterialCardView card = new MaterialCardView(this);

        card.setRadius(dp(16));
        card.setCardElevation(dp(2));

        card.setCardBackgroundColor(
                Color.rgb(255, 247, 246)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(12);
        panelListContainer.addView(card, params);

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
        text.setTextColor(
                bold ? DARK : Color.rgb(116, 98, 103)
        );

        text.setPadding(0, dp(5), 0, dp(5));

        if (bold) {
            text.setTypeface(null, 1);
        }

        return text;
    }

    private Button makeButton(
            LinearLayout parent,
            String label,
            int colour) {

        Button button = new Button(this);

        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);

        button.setBackgroundTintList(
                ColorStateList.valueOf(colour)
        );

        parent.addView(button);

        return button;
    }

    private void addInfoCard(
            String title,
            String description) {

        LinearLayout body = makeCard();

        body.addView(makeText(title, 14, true));
        body.addView(makeText(description, 12, false));
    }

    private double number(
            DocumentSnapshot doc, String field) {

        Object value = doc.get(field);

        return value instanceof Number
                ? ((Number) value).doubleValue()
                : 0;
    }

    private String format(double value) {

        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }

        return String.format(
                Locale.US, "%.2f", value
        );
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {

        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }

    private void toast(String message) {
        Toast.makeText(
                this, message, Toast.LENGTH_LONG
        ).show();
    }

    // ======================================
    // FIREBASE LISTENER CLEANUP
    // ======================================

    private void stopPanelListener() {

        if (panelListener != null) {
            panelListener.remove();
            panelListener = null;
        }
    }

    private void stopStatsListeners() {

        if (requirementsStatsListener != null) {
            requirementsStatsListener.remove();
            requirementsStatsListener = null;
        }

        if (donationsStatsListener != null) {
            donationsStatsListener.remove();
            donationsStatsListener = null;
        }
    }

    // ======================================
    // LIFECYCLE
    // ======================================

    @Override
    protected void onStart() {
        super.onStart();

        if (ngoId == null) return;

        startStatsListeners();

        if (panelListener == null) {
            showSection(selectedMenuId);
        }

        highlightBottomNavigation();
    }

    @Override
    protected void onStop() {

        stopPanelListener();
        stopStatsListeners();

        if (extraPanels != null) {
            extraPanels.stop();
        }

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        stopPanelListener();
        stopStatsListeners();

        super.onDestroy();
    }
}
