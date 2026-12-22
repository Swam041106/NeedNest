
package com.example.neednest;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ChatActivity extends AppCompatActivity {

    private final FirebaseFirestore db =
            FirebaseFirestore.getInstance();

    private String myUid;
    private String peerUid;
    private String donationId;
    private String donationCollection;

    private String publicName = "";
    private String fallbackName = "";

    private boolean ready = false;
    private boolean active = false;

    private TextView tvName, tvPhone;
    private LinearLayout messageContainer;
    private ScrollView scrollView;
    private EditText messageInput;
    private Button sendButton;

    private ListenerRegistration conversationListener;
    private ListenerRegistration profileListener;

    private final Map<String, ListenerRegistration>
            messageListeners = new HashMap<>();

    private final Map<String, ListenerRegistration>
            contactListeners = new HashMap<>();

    private final Map<String, List<Message>>
            messageGroups = new HashMap<>();

    private final Map<String, String>
            contactNames = new HashMap<>();

    private final Map<String, String>
            contactPhones = new HashMap<>();

    private static class Message {
        String id;
        String conversationId;
        String senderId;
        String text;
        String status;
        long time;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            SessionNavigator.openLogin(this);
            finish();
            return;
        }

        myUid = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        donationId = getIntent()
                .getStringExtra("donationId");

        donationCollection = getIntent()
                .getStringExtra("donationCollection");

        if (!"foodDonations".equals(donationCollection)) {
            donationCollection = "donations";
        }

        buildScreen();
        SessionNavigator.enableKeyboardHandling(this);

        if (donationId == null
                || donationId.trim().isEmpty()) {

            fail("Donation ID is missing");
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (myUid == null || donationId == null
                || donationId.trim().isEmpty()) {
            return;
        }

        active = true;
        ready = false;
        sendButton.setEnabled(false);

        openDonation();
    }

    // =====================================
    // SCREEN DESIGN
    // =====================================

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF7F9F8);

        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        header.setBackgroundColor(Color.WHITE);

        root.addView(
                header,
                new LinearLayout.LayoutParams(-1, -2)
        );

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(32);
        back.setTextColor(0xFF087D83);
        back.setPadding(dp(5), 0, dp(15), 0);
        back.setOnClickListener(v -> finish());
        header.addView(back);

        LinearLayout contactHeader =
                new LinearLayout(this);

        contactHeader.setOrientation(
                LinearLayout.VERTICAL
        );

        header.addView(
                contactHeader,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        tvName = new TextView(this);
        tvName.setText("Loading name...");
        tvName.setTextSize(18);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(0xFF085B62);

        contactHeader.addView(tvName);

        tvPhone = new TextView(this);
        tvPhone.setText("Loading phone...");
        tvPhone.setTextSize(12);
        tvPhone.setTextColor(0xFF6B7A78);
        tvPhone.setPadding(0, dp(3), 0, 0);

        contactHeader.addView(tvPhone);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        root.addView(
                scrollView,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        messageContainer = new LinearLayout(this);
        messageContainer.setOrientation(
                LinearLayout.VERTICAL
        );
        messageContainer.setPadding(
                dp(12), dp(14), dp(12), dp(12)
        );

        scrollView.addView(messageContainer);

        LinearLayout composer = new LinearLayout(this);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(
                dp(8), dp(5), dp(8), dp(5)
        );
        composer.setBackgroundColor(Color.WHITE);

        root.addView(
                composer,
                new LinearLayout.LayoutParams(-1, -2)
        );

        messageInput = new EditText(this);
        messageInput.setHint("Type a message...");
        messageInput.setTextSize(14);
        messageInput.setSingleLine(false);
        messageInput.setMaxLines(4);

        composer.addView(
                messageInput,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        sendButton = new Button(this);
        sendButton.setText("Send");
        sendButton.setAllCaps(false);
        sendButton.setTextSize(12);
        sendButton.setTextColor(Color.WHITE);

        sendButton.setBackgroundTintList(
                ColorStateList.valueOf(0xFF087D83)
        );

        sendButton.setEnabled(false);
        sendButton.setOnClickListener(v -> sendMessage());

        composer.addView(sendButton);

        showEmpty("Loading conversation...");
    }

    // =====================================
    // VERIFY DONATION
    // =====================================

    private void openDonation() {

        db.collection(donationCollection)
                .document(donationId)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!active) return;

                    if (!doc.exists()) {
                        fail("Donation not found");
                        return;
                    }

                    String donor =
                            doc.getString("donorId");

                    String ngo =
                            doc.getString("ngoId");

                    String status =
                            doc.getString("status");

                    if (donor == null || ngo == null
                            || (!myUid.equals(donor)
                            && !myUid.equals(ngo))) {

                        fail("You cannot access this chat");
                        return;
                    }

                    if (!"accepted".equals(status)
                            && !"received".equals(status)) {

                        fail("Chat is available after acceptance");
                        return;
                    }

                    peerUid = myUid.equals(donor)
                            ? ngo : donor;

                    String requestedPeer = getIntent()
                            .getStringExtra("peerId");

                    if (requestedPeer != null
                            && !requestedPeer.equals(peerUid)) {

                        fail("Invalid chat contact");
                        return;
                    }

                    // Food offers already store the names.
                    fallbackName = myUid.equals(donor)
                            ? clean(doc.getString("ngoName"))
                            : clean(doc.getString("donorName"));

                    updateContactName();

                    observePublicProfile();
                    observeAllConversations();

                    createConversation(donor, ngo);
                })
                .addOnFailureListener(e -> {
                    if (active) {
                        fail("Chat error: " + e.getMessage());
                    }
                });
    }

    // =====================================
    // CREATE OR OPEN CHAT
    // =====================================

    private void createConversation(
            String donor,
            String ngo) {

        DocumentReference ref = db
                .collection("conversations")
                .document(donationId);

        db.runTransaction(transaction -> {

            DocumentSnapshot existing =
                    transaction.get(ref);

            if (!existing.exists()) {

                Map<String, Object> data =
                        new HashMap<>();

                data.put("donationId", donationId);
                data.put("donorId", donor);
                data.put("ngoId", ngo);

                data.put(
                        "participants",
                        Arrays.asList(donor, ngo)
                );

                data.put(
                        "createdAt",
                        FieldValue.serverTimestamp()
                );

                transaction.set(ref, data);

            } else if (
                    !donor.equals(existing.getString("donorId"))
                            || !ngo.equals(existing.getString("ngoId"))) {

                throw new IllegalStateException(
                        "Chat belongs to different users"
                );
            }

            return null;

        }).addOnSuccessListener(result -> {

            if (!active) return;

            ready = true;
            sendButton.setEnabled(true);

            publishMyProfile();

        }).addOnFailureListener(e -> {

            if (active) {
                fail("Unable to start chat: " + e.getMessage());
            }
        });
    }

    // =====================================
    // OTHER PERSON'S PUBLIC NAME
    // =====================================

    private void observePublicProfile() {

        if (profileListener != null) {
            profileListener.remove();
        }

        profileListener = db
                .collection("publicProfiles")
                .document(peerUid)
                .addSnapshotListener((doc, error) -> {

                    if (!active) return;

                    publicName = "";

                    if (error == null && doc != null
                            && doc.exists()) {

                        publicName = clean(
                                doc.getString("displayName")
                        );
                    }

                    updateContactName();
                });
    }

    // =====================================
    // UPDATE NAME AND PHONE
    // =====================================

    private void updateContactName() {

        String name = publicName;

        // If public profile is missing, use
        // the registered name shared in chat.
        if (name.isEmpty()) {

            name = contactNames.get(donationId);

            if (name == null || name.isEmpty()) {

                name = "";

                for (String value : contactNames.values()) {

                    if (value != null && !value.isEmpty()) {
                        name = value;
                        break;
                    }
                }
            }
        }

        if (name.isEmpty()) {
            name = fallbackName;
        }

        tvName.setText(
                name.isEmpty()
                        ? "Contact name unavailable"
                        : name
        );
    }

    private void updateContactPhone() {

        String phone = contactPhones.get(donationId);

        if (phone == null || phone.isEmpty()) {

            for (String value : contactPhones.values()) {

                if (value != null && !value.isEmpty()) {
                    phone = value;
                    break;
                }
            }
        }

        tvPhone.setText(
                phone == null || phone.isEmpty()
                        ? "Phone available after contact opens chat"
                        : phone
        );
    }

    // =====================================
    // CONTINUOUS MESSAGE HISTORY
    // =====================================

    private void observeAllConversations() {

        if (conversationListener != null) {
            conversationListener.remove();
        }

        conversationListener = db
                .collection("conversations")
                .whereArrayContains("participants", myUid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!active) return;

                    if (error != null) {
                        showEmpty(
                                "History unavailable: "
                                        + error.getMessage()
                        );
                        return;
                    }

                    if (snapshot == null) return;

                    Set<String> activeIds = new HashSet<>();

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        String donor =
                                doc.getString("donorId");

                        String ngo =
                                doc.getString("ngoId");

                        boolean samePeople =
                                (myUid.equals(donor)
                                        && peerUid.equals(ngo))
                                        ||
                                        (myUid.equals(ngo)
                                                && peerUid.equals(donor));

                        if (!samePeople) continue;

                        String conversationId = doc.getId();
                        activeIds.add(conversationId);

                        listenToMessages(conversationId);
                        listenToContact(conversationId);
                    }

                    for (String id :
                            new ArrayList<>(messageListeners.keySet())) {

                        if (!activeIds.contains(id)) {

                            messageListeners.remove(id).remove();
                            messageGroups.remove(id);
                        }
                    }

                    for (String id :
                            new ArrayList<>(contactListeners.keySet())) {

                        if (!activeIds.contains(id)) {

                            contactListeners.remove(id).remove();
                            contactNames.remove(id);
                            contactPhones.remove(id);
                        }
                    }

                    updateContactName();
                    updateContactPhone();
                    drawMessages();
                });
    }

    // =====================================
    // LISTEN FOR MESSAGES
    // =====================================

    private void listenToMessages(String id) {

        if (messageListeners.containsKey(id)) return;

        ListenerRegistration listener = db
                .collection("conversations")
                .document(id)
                .collection("messages")
                .orderBy(
                        "createdAt",
                        Query.Direction.ASCENDING
                )
                .addSnapshotListener((snapshot, error) -> {

                    if (!active) return;

                    if (error != null) {
                        Toast.makeText(
                                this,
                                "Message error: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    List<Message> rows = new ArrayList<>();

                    if (snapshot != null) {

                        for (DocumentSnapshot doc :
                                snapshot.getDocuments()) {

                            Message message = new Message();

                            message.id = doc.getId();
                            message.conversationId = id;
                            message.senderId =
                                    doc.getString("senderId");
                            message.text =
                                    doc.getString("text");
                            message.status =
                                    doc.getString("status");

                            message.time =
                                    doc.getTimestamp("createdAt") == null
                                            ? 0
                                            : doc.getTimestamp("createdAt")
                                            .toDate().getTime();

                            rows.add(message);

                            // Mark received messages as read.
                            if (!myUid.equals(message.senderId)
                                    && ("sent".equals(message.status)
                                    || "delivered".equals(message.status))) {

                                db.collection("conversations")
                                        .document(id)
                                        .collection("messages")
                                        .document(message.id)
                                        .update("status", "read");
                            }
                        }
                    }

                    messageGroups.put(id, rows);
                    drawMessages();
                });

        messageListeners.put(id, listener);
    }

    // =====================================
    // LISTEN FOR NAME + PHONE
    // =====================================

    private void listenToContact(String id) {

        if (contactListeners.containsKey(id)) return;

        ListenerRegistration listener = db
                .collection("conversations")
                .document(id)
                .collection("contacts")
                .document(peerUid)
                .addSnapshotListener((doc, error) -> {

                    if (!active) return;

                    if (error == null && doc != null
                            && doc.exists()) {

                        String name = clean(
                                doc.getString("name")
                        );

                        String phone = clean(
                                doc.getString("phone")
                        );

                        if (name.isEmpty()) {
                            contactNames.remove(id);
                        } else {
                            contactNames.put(id, name);
                        }

                        if (phone.isEmpty()) {
                            contactPhones.remove(id);
                        } else {
                            contactPhones.put(id, phone);
                        }
                    }

                    updateContactName();
                    updateContactPhone();
                });

        contactListeners.put(id, listener);
    }

    // =====================================
    // SHARE OWN REGISTERED PROFILE
    // =====================================

    private void publishMyProfile() {

        db.collection("users")
                .document(myUid)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!active || !doc.exists()) return;

                    String name =
                            clean(doc.getString("name"));

                    String phone =
                            clean(doc.getString("phone"));

                    String role =
                            clean(doc.getString("role"));

                    if (name.isEmpty()) return;

                    // Public name used by Chats list.
                    if (!role.isEmpty()) {

                        Map<String, Object> publicData =
                                new HashMap<>();

                        publicData.put("displayName", name);
                        publicData.put("role", role);

                        db.collection("publicProfiles")
                                .document(myUid)
                                .set(publicData);
                    }

                    // Contact name + phone for participants.
                    Map<String, Object> contact =
                            new HashMap<>();

                    contact.put("name", name);
                    contact.put("phone", phone);

                    contact.put(
                            "updatedAt",
                            FieldValue.serverTimestamp()
                    );

                    db.collection("conversations")
                            .document(donationId)
                            .collection("contacts")
                            .document(myUid)
                            .set(contact)
                            .addOnFailureListener(e ->
                                    Toast.makeText(
                                            this,
                                            "Contact could not be shared: "
                                                    + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                });
    }

    // =====================================
    // DRAW CHAT HISTORY
    // =====================================

    private void drawMessages() {

        if (messageContainer == null) return;

        List<Message> all = new ArrayList<>();

        for (List<Message> messages : messageGroups.values()) {
            all.addAll(messages);
        }

        Collections.sort(all, (a, b) -> {

            int comparison =
                    Long.compare(a.time, b.time);

            if (comparison != 0) return comparison;

            return (a.conversationId + a.id)
                    .compareTo(b.conversationId + b.id);
        });

        messageContainer.removeAllViews();

        if (all.isEmpty()) {
            showEmpty("No messages yet. Say hello!");
            return;
        }

        SimpleDateFormat date =
                new SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.getDefault()
                );

        SimpleDateFormat clock =
                new SimpleDateFormat(
                        "h:mm a",
                        Locale.getDefault()
                );

        String previousDate = "";

        for (Message message : all) {

            if (message.time > 0) {

                String currentDate =
                        date.format(new Date(message.time));

                if (!currentDate.equals(previousDate)) {

                    TextView day = new TextView(this);
                    day.setText(currentDate);
                    day.setGravity(Gravity.CENTER);
                    day.setTextColor(Color.GRAY);
                    day.setTextSize(11);

                    day.setPadding(
                            0, dp(10), 0, dp(12)
                    );

                    messageContainer.addView(day);

                    previousDate = currentDate;
                }
            }

            boolean mine =
                    myUid.equals(message.senderId);

            LinearLayout row = new LinearLayout(this);

            row.setGravity(
                    mine ? Gravity.END : Gravity.START
            );

            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(-1, -2);

            rowParams.bottomMargin = dp(9);

            messageContainer.addView(row, rowParams);

            LinearLayout bubble = new LinearLayout(this);
            bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setPadding(
                    dp(12), dp(9), dp(12), dp(7)
            );

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(
                    mine ? 0xFFD7F4F2 : Color.WHITE
            );

            background.setCornerRadius(dp(16));
            bubble.setBackground(background);
            bubble.setElevation(dp(1));

            row.addView(bubble);

            TextView content = new TextView(this);
            content.setText(clean(message.text));
            content.setTextSize(14);
            content.setTextColor(0xFF25433F);

            content.setMaxWidth(
                    (int) (
                            getResources()
                                    .getDisplayMetrics()
                                    .widthPixels * 0.73f
                    )
            );

            bubble.addView(content);

            TextView time = new TextView(this);

            String stamp =
                    message.time > 0
                            ? clock.format(new Date(message.time))
                            : "Sending...";

            time.setText(
                    stamp
                            + (mine
                            ? ("read".equals(message.status)
                               ? "  ✓✓"
                               : "  ✓")
                            : "")
            );

            time.setTextSize(10);
            time.setTextColor(0xFF72837E);
            time.setGravity(Gravity.END);

            bubble.addView(time);
        }

        scrollView.post(
                () -> scrollView.fullScroll(
                        ScrollView.FOCUS_DOWN
                )
        );
    }

    private void showEmpty(String message) {

        if (messageContainer == null) return;

        messageContainer.removeAllViews();

        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setTextSize(13);
        empty.setGravity(Gravity.CENTER);
        empty.setTextColor(Color.GRAY);

        empty.setPadding(
                dp(10), dp(40), dp(10), 0
        );

        messageContainer.addView(empty);
    }

    // =====================================
    // SEND MESSAGE
    // =====================================

    private void sendMessage() {

        if (!ready) return;

        String value = messageInput.getText()
                .toString().trim();

        if (value.isEmpty()) return;

        if (value.length() > 2000) {
            messageInput.setError(
                    "Maximum 2000 characters"
            );
            return;
        }

        sendButton.setEnabled(false);

        Map<String, Object> data = new HashMap<>();

        data.put("senderId", myUid);
        data.put("text", value);
        data.put("status", "sent");

        data.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        db.collection("conversations")
                .document(donationId)
                .collection("messages")
                .add(data)
                .addOnSuccessListener(ref -> {

                    messageInput.setText("");
                    sendButton.setEnabled(true);
                })
                .addOnFailureListener(e -> {

                    sendButton.setEnabled(true);

                    toast(
                            "Message failed: "
                                    + e.getMessage()
                    );
                });
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    private void toast(String value) {

        Toast.makeText(
                this,
                value,
                Toast.LENGTH_LONG
        ).show();
    }

    private void fail(String message) {

        ready = false;

        if (sendButton != null) {
            sendButton.setEnabled(false);
        }

        toast(message);

        if (tvPhone != null) {
            tvPhone.setText(message);
        }
    }

    // =====================================
    // LISTENER CLEANUP
    // =====================================

    @Override
    protected void onStop() {

        active = false;
        ready = false;

        if (sendButton != null) {
            sendButton.setEnabled(false);
        }

        if (conversationListener != null) {
            conversationListener.remove();
            conversationListener = null;
        }

        if (profileListener != null) {
            profileListener.remove();
            profileListener = null;
        }

        for (ListenerRegistration listener :
                messageListeners.values()) {
            listener.remove();
        }

        for (ListenerRegistration listener :
                contactListeners.values()) {
            listener.remove();
        }

        messageListeners.clear();
        contactListeners.clear();

        messageGroups.clear();
        contactNames.clear();
        contactPhones.clear();

        super.onStop();
    }
}
