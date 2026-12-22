# 🪺 NeedNest — Connecting Donors with NGOs

**Connecting needs. Empowering communities. Creating impact.**

NeedNest is a native Android application that bridges the gap between individuals willing to donate and non-governmental organisations (NGOs) in need of essential resources. It brings requirement discovery, donation management, surplus food donations, real-time communication and impact tracking into a single connected platform.

> Helping someone shouldn't be complicated. Sometimes, all it takes is the right connection.

![Java](https://img.shields.io/badge/Java-Android%20Development-ED8B00?logo=openjdk&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Authentication-FFCA28?logo=firebase&logoColor=black)
![Firestore](https://img.shields.io/badge/Cloud%20Firestore-NoSQL-FF7139?logo=firebase&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-Build%20System-02303A?logo=gradle&logoColor=white)

## 📌 Problem Statement

Donors often lack visibility into what NGOs actually need, while NGOs struggle to communicate their requirements, coordinate incoming contributions and track fulfilment. Unused essentials and surplus food can consequently go to waste.

NeedNest provides a demand-driven donation workflow that allows donors to discover existing needs or offer surplus food directly, while NGOs manage resource allocation and communicate with donors.

## ✨ Features

### 👤 Donor Module

- Register and sign in with a dedicated donor account.
- Browse active NGO requirements and offer relevant items in specified quantities.
- Submit surplus food donations directly to an NGO, including food type, quantity, unit and notes.
- Search the NGO directory by organisation name or city.
- Open NGO addresses in Google Maps through Android Intents.
- Monitor donation status and history.
- Access one-to-one chats after a donation is accepted.
- View contribution statistics through the impact dashboard.
- Update profile information and profile photos.

### 🏢 NGO Module

- Register and sign in with a dedicated NGO account.
- Create requirements with item names, categories, priorities, units and required quantities.
- View and manage incoming item and food donation offers.
- Accept or reject offers and confirm receipt of accepted donations.
- Monitor required, reserved, received and outstanding quantities.
- Manage the NGO's public location and profile.
- Communicate with donors through persistent real-time conversations.
- View donation activity and requirement fulfilment statistics.

## ⚙️ Technical Highlights

| Feature | Implementation |
| --- | --- |
| Authentication and role-based navigation | Firebase Authentication, email/password sign-in and user-role-based session routing |
| Real-time data updates | Cloud Firestore snapshot listeners for live requirements, donation history, messages and dashboard metrics |
| Consistent resource allocation | Atomic Firestore transactions validate available quantities before accepting or receiving donations |
| Donation lifecycle | State-based management of pending, accepted, rejected and received offers |
| Real-time messaging | Firestore conversation and message documents, persisted chat history, participant checks and sent/read status indicators |
| Dynamic impact analytics | Client-side aggregation of live donation records and requirement quantities |
| NGO discovery | Searchable Firestore-backed directory and external Maps intents |
| Profile photos | Android image picker, image compression and Base64-encoded image data stored in Firestore |
| Input validation | Form validation, quantity checks and feedback for failed operations |

### 🧩 Architecture

NeedNest uses a native Android client backed by Firebase's managed authentication and NoSQL database services. Activity and panel classes coordinate UI events, application logic, authentication and Firestore operations.

```mermaid
flowchart TD
    A[Android application] --> B[Firebase Authentication]
    B --> C{User role}
    C -->|Donor| D[Donor dashboard]
    C -->|NGO| E[NGO dashboard]
    D --> F[Requirements and donation offers]
    E --> F
    D --> G[Food donations]
    E --> G
    D --> H[Donor-NGO chat]
    E --> H
    D --> I[Directory and impact]
    E --> J[Locations and impact]
    F --> K[(Cloud Firestore)]
    G --> K
    H --> K
    I --> K
    J --> K
    F --> L[Atomic quantity transactions]
    L --> K
```

## 🔄 Donation Workflow

```mermaid
flowchart LR
    A[Donor submits offer] --> B[Pending]
    B -->|NGO accepts| C[Accepted]
    B -->|NGO rejects| D[Rejected]
    C --> E[Chat and coordination]
    E --> F[NGO confirms receipt]
    F --> G[Received]
```

For requirement-based item donations, the application tracks resource quantities using three fields:

- `quantityRequired` — total quantity requested by the NGO.
- `quantityReserved` — accepted quantity that has not yet been received.
- `quantityReceived` — quantity confirmed as received.

The outstanding quantity is calculated as:

```text
Remaining = max(0, Required - Reserved - Received)
```

When an NGO accepts an item donation, a Firestore transaction checks the availability of the requested quantity and atomically reserves it while updating the donation status. Confirming receipt moves the quantity from reserved to received in another transaction. This helps prevent over-allocation when multiple offers are processed concurrently.

For direct food donations, quantity and status are managed independently of item requirements.

## 🗄️ Firestore Data Model

| Collection / path | Purpose |
| --- | --- |
| `users/{uid}` | Registered user information, role and account details |
| `publicProfiles/{uid}` | Public-facing profile details used for communication |
| `profilePhotos/{uid}` | Compressed profile photo data |
| `requirements/{requirementId}` | NGO resource requests, priority, status and quantity tracking |
| `donations/{donationId}` | Requirement-based item donation offers and statuses |
| `foodDonations/{donationId}` | Direct surplus food donation offers |
| `ngoLocations/{ngoId}` | NGO name, city and address |
| `conversations/{conversationId}` | Donor and NGO participant details for donation-linked chat |
| `conversations/{conversationId}/messages/{messageId}` | Stored chat messages and message status |
| `conversations/{conversationId}/contacts/{contactId}` | Conversation contact information |

Firestore listeners update the interface when relevant documents change. Transactional operations protect the consistency of linked donation and requirement documents.

## 🛠️ Technology Stack

| Layer | Technologies |
| --- | --- |
| Language | Java (Java 11 source compatibility) |
| Frontend | XML layouts, Material Components, AndroidX, ConstraintLayout |
| UI components | RecyclerView, CardView and native Android views |
| Backend services | Firebase Authentication, Cloud Firestore |
| Database paradigm | Document-oriented NoSQL |
| Real-time synchronization | Firestore snapshot listeners |
| Data consistency | Firestore transactions |
| External integration | Android Intents, Google Maps search, Android image picker |
| Build tooling | Gradle Wrapper, Android Gradle Plugin, Android Studio |
| Android compatibility | Minimum SDK 24; target SDK 36; compile SDK 36.1 as configured in the project |

## 📂 Project Structure

```text
NeedNest/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/neednest/
│       │   ├── MainActivity.java
│       │   ├── LoginActivity.java
│       │   ├── RegisterActivity.java
│       │   ├── SessionNavigator.java
│       │   ├── DonorDashboardActivity.java
│       │   ├── NgoDashboardActivity.java
│       │   ├── MyRequirementsActivity.java
│       │   ├── DonorFoodPanel.java
│       │   ├── NgoFoodOffersPanel.java
│       │   ├── NgoDirectoryPanel.java
│       │   ├── NgoLocationPanel.java
│       │   ├── ChatActivity.java
│       │   ├── ChatListActivity.java
│       │   ├── DonationHistoryPanel.java
│       │   ├── ImpactPanel.java
│       │   ├── ProfilePanel.java
│       │   └── ... supporting classes
│       └── res/
│           ├── layout/
│           ├── drawable/
│           └── values/
├── gradle/
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## 🚀 Getting Started

### Prerequisites

- Android Studio with support for the Gradle and Android Gradle Plugin versions declared in the project.
- JDK 21 (the Gradle daemon toolchain in the project requests Java 21).
- Android SDK matching the configured compile SDK, plus a device or emulator with Android API 24 or higher.
- A Firebase project with Authentication and Firestore enabled.
- Internet connectivity.

### 1. Obtain the project

Download the repository as a ZIP, extract it, and open the root folder in Android Studio. Alternatively, copy the repository's clone URL from its GitHub **Code** menu and run:

```bash
git clone <YOUR_REPOSITORY_URL>
```

Open the cloned project folder in Android Studio.

### 2. Configure Firebase

1. Create or select a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app using the package name `com.example.neednest`.
3. Download the Firebase configuration file for your own project and place it at `app/google-services.json`, replacing any existing configuration.
4. Enable **Email/Password** in Firebase Authentication.
5. Create a Cloud Firestore database.
6. Configure Firestore security rules and any required indexes for the application's queries. Restrict access to signed-in authorised users, enforce ownership and participant checks, and validate allowed role and state changes. Do not use unrestricted public read/write rules.
7. Sync the Gradle project.

The source archive does not include deployable Firestore security rules. Configure and test them in your Firebase project before using real donor or NGO data. Firebase configuration alone is not a substitute for authorization.

### 3. Build and run

In Android Studio, select an Android emulator or connected device and click **Run**.

Alternatively, build a debug APK from the project root using the Gradle wrapper:

```bash
# macOS / Linux
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

The generated APK is typically located at `app/build/outputs/apk/debug/app-debug.apk`.

### 4. Explore the application

- Register a donor account and a separate NGO account.
- As an NGO, publish a resource requirement and add your location.
- As a donor, browse requirements and submit a donation offer.
- Accept the offer from the NGO dashboard, open the chat and coordinate handover.
- Confirm receipt and check the updated requirement quantities, donation history and impact panels.
- Try the independent food donation workflow.

## 🌍 Social Impact

- **Social:** Connects willing donors with NGOs and improves visibility into needed essentials.
- **Economic:** Encourages efficient use of existing resources and more organised donation coordination.
- **Environmental:** Creates a channel for reusable essentials and surplus food, helping reduce avoidable wastage.

These are the project's intended benefits, not measured impact results.

## 🔮 Future Enhancements

- [ ] AI-powered donor–NGO matching
- [ ] Location-aware recommendations based on donation priorities
- [ ] Live donation and delivery tracking
- [ ] Verified NGO profiles and digital donation receipts
- [ ] Push notifications for urgent requirements and donation updates
- [ ] Predictive analytics for frequently needed resources and donation patterns
- [ ] Multi-city expansion
- [ ] Production-grade security rules and comprehensive automated testing

## 👥 Project Team

- **Swayam Walawalkar**
- **Saloni Gandhi**

Developed as a Computer Engineering academic project at NMIMS Navi Mumbai.

---

**NeedNest** — Built with the belief that technology can make generosity more accessible, organised and meaningful.

If you find the project interesting, consider giving the repository a ⭐.
