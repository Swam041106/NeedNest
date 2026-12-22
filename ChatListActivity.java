
package com.example.neednest;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ChatListActivity extends AppCompatActivity {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private String myUid;
    private LinearLayout listContainer;
    private boolean screenActive = false;

    // 0 = conversations
    // 1 and 2 = regular donations
    // 3 and 4 = food donations
    private final boolean[] loaded = new boolean[5];
    private final String[] errors = new String[5];

    private final List<ListenerRegistration> sourceListeners =
            new ArrayList<>();

    private final Map<String, ListenerRegistration> messageListeners =
            new HashMap<>();

    private final Map<String, ListenerRegistration> nameListeners =
            new HashMap<>();

    private final Map<String, Offer> eligibleOffers =
            new HashMap<>();

    private final Map<String, ThreadInfo> threads =
            new HashMap<>();

    private final Map<String, String> peerNames =
            new HashMap<>();

    private static class Offer {
        String id;
        String collection;
        String peerId;
        String nameHint;
        String description;
        long timestamp;
    }

    private static class ThreadInfo {
        String id;
        String peerId;
        String lastMessage = "";
        long lastMessageTime = 0;
    }

    private static class ChatRow {
        String peerId;
        String titleHint;
        String preview;
        Offer openingOffer;
        long latestTime;
        int eligibleCount;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            SessionNavigator.openLogin(this);
            finish();
            return;
        }

        myUid = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        buildScreen();
    }

    // ======================================
    // CHAT LIST SCREEN
    // ======================================

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        root.setPadding(
                dp(18), dp(15), dp(18), 0
        );

        root.setBackgroundColor(0xFFF7FAF9);
        setContentView(root);

        TextView back = new TextView(this);
        back.setText("‹  Back");
        back.setTextSize(15);
        back.setTextColor(0xFF087D83);

        back.setPadding(
                0, dp(5), 0, dp(12)
        );

        back.setOnClickListener(v -> finish());
        root.addView(back);

        TextView title = new TextView(this);
        title.setText("Messages");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF085B62);

        root.addView(title);

        TextView hint = new TextView(this);

        hint.setText(
                "One chat per person • Regular and food donations"
        );

        hint.setTextSize(12);
        hint.setTextColor(0xFF71817F);

        hint.setPadding(
                0, dp(5), 0, dp(15)
        );

        root.addView(hint);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(listContainer);

        info("Loading conversations...");
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (myUid == null) return;

        screenActive = true;

        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = false;
            errors[i] = null;
        }

        eligibleOffers.clear();
        threads.clear();

        info("Loading conversations...");

        listenToThreads();

        // Fetch BOTH donation types for the current user.
        listenToOffers(1, "donations", "donorId");
        listenToOffers(2, "donations", "ngoId");

        listenToOffers(3, "foodDonations", "donorId");
        listenToOffers(4, "foodDonations", "ngoId");
    }

    // ======================================
    // GET ELIGIBLE DONATION OFFERS
    // ======================================

    private void listenToOffers(
            int slot,
            String collection,
            String field) {

        sourceListeners.add(
                db.collection(collection)
                        .whereEqualTo(field, myUid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!screenActive) return;

                            loaded[slot] = true;

                            errors[slot] = error == null
                                    ? null
                                    : error.getMessage();

                            if (error == null) {

                                // Replace older results from this query.
                                String prefix = slot + ":";

                                for (String key :
                                        new ArrayList<>(
                                                eligibleOffers.keySet()
                                        )) {

                                    if (key.startsWith(prefix)) {
                                        eligibleOffers.remove(key);
                                    }
                                }

                                if (snapshot != null) {

                                    for (DocumentSnapshot doc :
                                            snapshot.getDocuments()) {

                                        String status =
                                                safe(doc.getString("status"));

                                        // Only accepted/received offers
                                        // are eligible for chatting.
                                        if (!"accepted".equals(status)
                                                && !"received".equals(status)) {
                                            continue;
                                        }

                                        String donor =
                                                doc.getString("donorId");

                                        String ngo =
                                                doc.getString("ngoId");

                                        if (donor == null || ngo == null) {
                                            continue;
                                        }

                                        if (!myUid.equals(donor)
                                                && !myUid.equals(ngo)) {
                                            continue;
                                        }

                                        Offer offer = new Offer();

                                        offer.id = doc.getId();
                                        offer.collection = collection;

                                        offer.peerId = myUid.equals(donor)
                                                ? ngo
                                                : donor;

                                        offer.nameHint = myUid.equals(donor)
                                                ? safe(doc.getString("ngoName"))
                                                : safe(doc.getString("donorName"));

                                        String item =
                                                safe(doc.getString("itemName"));

                                        offer.description =
                                                ("foodDonations".equals(collection)
                                                        ? "Food offer"
                                                        : "Donation")
                                                        + (item.isEmpty()
                                                        ? ""
                                                        : ": " + item)
                                                        + " • " + status;

                                        offer.timestamp =
                                                dateMillis(
                                                        doc,
                                                        "statusUpdatedAt"
                                                );

                                        if (offer.timestamp == 0) {

                                            offer.timestamp =
                                                    dateMillis(
                                                            doc,
                                                            "createdAt"
                                                    );
                                        }

                                        eligibleOffers.put(
                                                prefix + collection + ":" + offer.id,
                                                offer
                                        );

                                        watchName(offer.peerId);
                                    }
                                }
                            }

                            render();
                        })
        );
    }

    // ======================================
    // EXISTING MESSAGE THREADS
    // ======================================

    private void listenToThreads() {

        sourceListeners.add(
                db.collection("conversations")
                        .whereArrayContains("participants", myUid)
                        .addSnapshotListener((snapshot, error) -> {

                            if (!screenActive) return;

                            loaded[0] = true;

                            errors[0] = error == null
                                    ? null
                                    : error.getMessage();

                            if (error != null) {
                                render();
                                return;
                            }

                            Set<String> current =
                                    new HashSet<>();

                            if (snapshot != null) {

                                for (DocumentSnapshot doc :
                                        snapshot.getDocuments()) {

                                    String donor =
                                            doc.getString("donorId");

                                    String ngo =
                                            doc.getString("ngoId");

                                    if (donor == null || ngo == null) {
                                        continue;
                                    }

                                    if (!myUid.equals(donor)
                                            && !myUid.equals(ngo)) {
                                        continue;
                                    }

                                    final String id = doc.getId();

                                    current.add(id);

                                    ThreadInfo thread =
                                            threads.get(id);

                                    if (thread == null) {
                                        thread = new ThreadInfo();
                                        thread.id = id;
                                        threads.put(id, thread);
                                    }

                                    thread.peerId = myUid.equals(donor)
                                            ? ngo
                                            : donor;

                                    watchName(thread.peerId);

                                    if (!messageListeners.containsKey(id)) {

                                        messageListeners.put(
                                                id,
                                                db.collection("conversations")
                                                        .document(id)
                                                        .collection("messages")
                                                        .orderBy(
                                                                "createdAt",
                                                                Query.Direction.DESCENDING
                                                        )
                                                        .limit(1)
                                                        .addSnapshotListener(
                                                                (messages, messageError) -> {

                                                                    if (!screenActive) return;

                                                                    ThreadInfo existing =
                                                                            threads.get(id);

                                                                    if (existing == null) return;

                                                                    if (messageError == null
                                                                            && messages != null
                                                                            && !messages.isEmpty()) {

                                                                        DocumentSnapshot last =
                                                                                messages.getDocuments().get(0);

                                                                        existing.lastMessage =
                                                                                safe(last.getString("text"));

                                                                        existing.lastMessageTime =
                                                                                dateMillis(
                                                                                        last,
                                                                                        "createdAt"
                                                                                );

                                                                    } else if (messageError == null) {

                                                                        existing.lastMessage = "";
                                                                        existing.lastMessageTime = 0;
                                                                    }

                                                                    render();
                                                                }
                                                        )
                                        );
                                    }
                                }
                            }

                            // Remove listeners for deleted conversations.
                            for (String id :
                                    new ArrayList<>(threads.keySet())) {

                                if (!current.contains(id)) {
                                    threads.remove(id);
                                }
                            }

                            for (String id :
                                    new ArrayList<>(messageListeners.keySet())) {

                                if (!current.contains(id)) {
                                    messageListeners.remove(id).remove();
                                }
                            }

                            render();
                        })
        );
    }

    // ======================================
    // LIVE REGISTERED NAMES
    // ======================================

    private void watchName(String peerId) {

        if (peerId == null
                || peerId.isEmpty()
                || nameListeners.containsKey(peerId)) {
            return;
        }

        nameListeners.put(
                peerId,
                db.collection("publicProfiles")
                        .document(peerId)
                        .addSnapshotListener((doc, error) -> {

                            if (!screenActive) return;

                            if (error == null) {

                                String name = doc == null
                                        ? ""
                                        : safe(doc.getString("displayName"));

                                if (name.isEmpty()) {
                                    peerNames.remove(peerId);
                                } else {
                                    peerNames.put(peerId, name);
                                }
                            }

                            render();
                        })
        );
    }

    // ======================================
    // COMBINE ALL CHATS BY PERSON
    // ======================================

    private void render() {

        if (listContainer == null || !screenActive) {
            return;
        }

        // Never guess donation type while another
        // Firebase collection is still loading.
        for (boolean done : loaded) {

            if (!done) {
                info("Loading conversations...");
                return;
            }
        }

        for (String error : errors) {

            if (error != null) {

                info(
                        "Could not load chats: " + error
                                + "\nCheck your Firebase rules and connection."
                );

                return;
            }
        }

        Map<String, ChatRow> byPeer =
                new HashMap<>();

        // Create one chat row for each person.
        for (Offer offer : eligibleOffers.values()) {

            ChatRow row =
                    byPeer.get(offer.peerId);

            if (row == null) {

                row = new ChatRow();
                row.peerId = offer.peerId;
                row.latestTime = -1;

                byPeer.put(row.peerId, row);
            }

            row.eligibleCount++;

            // Choose a verified offer to open.
            if (offer.timestamp >= row.latestTime
                    || row.openingOffer == null) {

                row.openingOffer = offer;
                row.titleHint = offer.nameHint;
                row.preview = offer.description;
                row.latestTime = offer.timestamp;
            }

            if (row.titleHint == null
                    || row.titleHint.isEmpty()) {

                row.titleHint = offer.nameHint;
            }
        }

        // Combine the latest messages from previous threads.
        // Food chats will NOT appear twice.
        for (ThreadInfo thread : threads.values()) {

            ChatRow row =
                    byPeer.get(thread.peerId);

            if (row == null
                    || thread.lastMessage.isEmpty()) {
                continue;
            }

            if (thread.lastMessageTime >= row.latestTime) {

                row.preview = thread.lastMessage;
                row.latestTime = thread.lastMessageTime;

                for (Offer offer : eligibleOffers.values()) {

                    if (offer.id.equals(thread.id)
                            && offer.peerId.equals(thread.peerId)) {

                        row.openingOffer = offer;
                        break;
                    }
                }
            }
        }

        List<ChatRow> rows =
                new ArrayList<>(byPeer.values());

        Collections.sort(
                rows,
                (a, b) -> Long.compare(
                        b.latestTime,
                        a.latestTime
                )
        );

        listContainer.removeAllViews();

        if (rows.isEmpty()) {

            info(
                    "No chats yet. Accept a regular donation "
                            + "or food offer to start chatting."
            );

            return;
        }

        for (ChatRow row : rows) {

            if (row.openingOffer == null) {
                continue;
            }

            Offer source = row.openingOffer;

            LinearLayout card =
                    new LinearLayout(this);

            card.setOrientation(LinearLayout.VERTICAL);

            card.setPadding(
                    dp(14), dp(13), dp(14), dp(13)
            );

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(
                    "foodDonations".equals(source.collection)
                            ? 0xFFFFECE7
                            : 0xFFDFF3F1
            );

            background.setCornerRadius(dp(15));
            background.setStroke(dp(1), 0xFFD5E2E0);

            card.setBackground(background);
            card.setElevation(dp(2));

            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);

            lp.bottomMargin = dp(12);

            listContainer.addView(card, lp);

            // Contact name
            TextView name = new TextView(this);

            String display =
                    peerNames.get(row.peerId);

            if (display == null || display.isEmpty()) {
                display = row.titleHint;
            }

            if (display == null || display.isEmpty()) {
                display = "Donor / NGO";
            }

            name.setText(display);
            name.setTextSize(16);
            name.setTypeface(null, Typeface.BOLD);
            name.setTextColor(0xFF085B62);

            card.addView(name);

            // Latest message or donation description
            TextView preview = new TextView(this);

            preview.setText(
                    row.preview == null
                            ? "Start chatting"
                            : row.preview
            );

            preview.setTextSize(13);
            preview.setMaxLines(2);
            preview.setTextColor(0xFF4E6663);

            preview.setPadding(
                    0, dp(6), 0, 0
            );

            card.addView(preview);

            // Number of donation offers with this person
            TextView detail = new TextView(this);

            detail.setText(
                    row.eligibleCount
                            + " accepted/received offer(s) • Tap to chat"
            );

            detail.setTextSize(11);
            detail.setTextColor(0xFF72827E);

            detail.setPadding(
                    0, dp(5), 0, 0
            );

            card.addView(detail);

            // Last activity
            if (row.latestTime > 0) {

                TextView date = new TextView(this);

                date.setText(
                        new SimpleDateFormat(
                                "dd MMM, h:mm a",
                                Locale.getDefault()
                        ).format(new Date(row.latestTime))
                );

                date.setTextSize(10);
                date.setTextColor(Color.GRAY);
                date.setGravity(Gravity.END);

                card.addView(date);
            }

            // Open chat using the verified donation collection.
            card.setOnClickListener(v -> {

                Intent intent = new Intent(
                        this,
                        ChatActivity.class
                );

                intent.putExtra(
                        "donationId",
                        source.id
                );

                intent.putExtra(
                        "donationCollection",
                        source.collection
                );

                intent.putExtra(
                        "peerId",
                        row.peerId
                );

                startActivity(intent);
            });
        }
    }

    // ======================================
    // HELPERS
    // ======================================

    private long dateMillis(
            DocumentSnapshot doc,
            String key) {

        return doc.getTimestamp(key) == null
                ? 0
                : doc.getTimestamp(key)
                .toDate().getTime();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    private void info(String message) {

        if (listContainer == null) return;

        listContainer.removeAllViews();

        TextView label = new TextView(this);
        label.setText(message);
        label.setTextSize(13);
        label.setTextColor(Color.GRAY);

        label.setPadding(
                0, dp(20), 0, 0
        );

        listContainer.addView(label);
    }

    // ======================================
    // FIREBASE LISTENER CLEANUP
    // ======================================

    @Override
    protected void onStop() {

        screenActive = false;

        for (ListenerRegistration listener : sourceListeners) {
            listener.remove();
        }

        for (ListenerRegistration listener :
                messageListeners.values()) {
            listener.remove();
        }

        for (ListenerRegistration listener :
                nameListeners.values()) {
            listener.remove();
        }

        sourceListeners.clear();
        messageListeners.clear();
        nameListeners.clear();

        eligibleOffers.clear();
        threads.clear();
        peerNames.clear();

        super.onStop();
    }
}
