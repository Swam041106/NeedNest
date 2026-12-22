package com.example.neednest;

/**
 * Firestore model for a document in the "users" collection.
 * Document ID = the Firebase Auth UID.
 * The password is never stored here. Firebase Auth handles it.
 */
public class UserModel {
    private String uid;
    private String name;
    private String phone;
    private String email;
    private String role;      // "DONOR", "NGO" or "VOLUNTEER"
    private long createdAt;

    // Required empty constructor for Firestore
    public UserModel() {}

    public UserModel(String uid, String name, String phone, String email, String role) {
        this.uid = uid;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.role = role;
        this.createdAt = System.currentTimeMillis();
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}