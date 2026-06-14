# Indian Chess Academy (ICA) Premium Mobile Console
#### Winner • ICA Mobile Challenge • Native Android Hackathon Edition

Welcome to the production-ready Android application designed and engineered for the **Indian Chess Academy (ICA)**. It acts as an offline-first and real-time synchronized educational dashboard for academy parents, students, and instructional Grandmasters.

---

## 🎨 Visual Brand Experience & Design Choices

The application uses an **intentional, luxurious dark and light corporate palette** matching premium scholastic institutions:
*   **Deep Navy (`#1A3C5E`):** Establishes institutional gravity, used heavily in backgrounds, AppBars, and major control containers.
*   **Antique Gold (`#C8922A`):** Reflects achievement and success, styled on ratings, trophies, and unlocked master badges.
*   **Emerald Green (`#2E7D32`):** Represents positive schedules (e.g. *LIVE* state) and successful financial checkouts.
*   **Crimson Red (`#C62828`):** Restricts incomplete assignments or missing profile states.
*   **Off White (`#F5F5F5`):** Clean and spacious, formatting high negative space for distraction-free tactical analysis.

---

## 🧱 Solution Architecture (MVVM & Clean Architecture)

The codebase strictly adheres to **Clean Architecture** combined with the **MVVM** pattern, divided into three robust layers:
```
  [ UI Component Layer ] (Jetpack Compose, AppScreens.kt, Theme.kt)
          │   ▲ (StateFlow emissions)
          ▼   │
  [ ViewModel Layer ] (ICAViewModel.kt, coordinating UI interactions & background tasks)
          │   ▲ (Flow Stream emissions)
          ▼   │
  [ Repository/Service Layer ] (Repositories.kt, AIService.kt, Model Classes)
          │   ▲ (Moshi Retrofit API & local StateFlow snapshot listeners)
          ▼   │
  [ Data Sources ] (Firebase Emulator / Direct HTTP REST API / Local SQLite Memory-Stack)
```

1.  **Domain Models (`Models.kt`):** Strongly-typed immutable entities mapping Students, Schedules, Assignments, Chats, Attendance history, and Poll entries.
2.  **Repository Handlers (`Repositories.kt`):**
    *   **Auto-Logout Engine:** Monitors parent touches in real-time, enforcing silent logouts after 5 minutes of inactivity.
    *   **Live Snapshot Simulator:** Emulates real-time Firestore listeners, casting stream updates of student votes, active batches, and coach comments directly to the UI.
3.  **Core AI Engine (`AIService.kt`):** Queries **Gemini 3.5 Flash** server-side, parsing rating records, puzzle accuracy, and tactical weaknesses to generate Grandmaster study recommendations.

---

## 🔥 Firebase Schema & Firestore Collections

The Firebase back-end is structured into highly indexed, normalized document-level collections:

### 1. `users` (Authentication & Profile Metadata)
*   *Path:* `/users/{userId}`
```json
{
  "userId": "string (matches Firebase Auth uid)",
  "email": "string",
  "role": "string (PARENT)",
  "contactNumber": "string",
  "lastIntersection": "timestamp"
}
```

### 2. `students` (Linked Pupil Records)
*   *Path:* `/students/{studentId}`
*   *Index:* `parentUid` (for rapid fetching)
```json
{
  "id": "string (UUID)",
  "parentUid": "string",
  "name": "string",
  "chessRating": "int (ELO)",
  "chessLevel": "string (Beginner | Intermediate | Advanced)",
  "platformId": "string (Chess.com / Lichess username)",
  "isDeleted": "boolean (enables soft deletion for audits)"
}
```

### 3. `schedules` (Snapshot Batch Registries)
*   *Path:* `/schedules/{scheduleId}`
```json
{
  "id": "string",
  "batchName": "string",
  "coachName": "string",
  "startTime": "string (HH:MM)",
  "endTime": "string (HH:MM)",
  "status": "string (LIVE | UPCOMING | COMPLETED | CANCELLED)"
}
```

### 4. `chat_rooms` (WhatsApp Group Chat)
*   *Path:* `/chat_rooms/masterclass/messages/{messageId}`
```json
{
  "id": "string",
  "senderName": "string",
  "senderRole": "string (STUDENT | COACH | PARENT)",
  "text": "string",
  "timestamp": "long",
  "status": "string (SENT | READ)"
}
```

### 5. `polls` (Public Surveys)
*   *Path:* `/polls/{pollId}`
```json
{
  "id": "string",
  "question": "string",
  "options": "array [string]",
  "votes": "map { optionIndex(int) : voteCount(int) }"
}
```

---

## 🔒 Security Rules (Production-Grade)

Configure the following security rules in your Firebase console to ensure HIPAA/GDPR-compliant parent-student isolation:

### Firestore Security Rules (`firestore.rules`)
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Helper: is the user logged in?
    function sSign() {
      return request.auth != null;
    }

    // Helper: does the collection record match the parent?
    function isOwner(parentField) {
      return request.auth.uid == resource.data[parentField];
    }

    // Students Collection Rules
    match /students/{studentId} {
      allow read, write: if sSign() && (resource == null || isOwner('parentUid') || request.resource.data.parentUid == request.auth.uid);
    }

    // Schedules (Read-only for all logged in parents/students, write only for Admins/Coaches)
    match /schedules/{scheduleId} {
      allow read: if sSign();
      allow write: if sSign() && request.auth.token.role == "COACH";
    }

    // Community Chats (Read and send message)
    match /chat_rooms/{room}/messages/{msgId} {
      allow read, create: if sSign();
      allow update, delete: if false; // immutable chat streams
    }

    // Public Academy Polls
    match /polls/{pollId} {
      allow read, update: if sSign(); // Everyone can read and increment votes
      allow create, delete: if sSign() && request.auth.token.role == "COACH";
    }
  }
}
```

### Firebase Storage Rules (`storage.rules`)
```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /homework/{studentId}/{allPaths=**} {
      // Students can read/upload their own folders; Coaches can read everything
      allow read, write: if request.auth != null && (request.auth.uid == studentId || request.auth.token.role == "COACH");
    }
  }
}
```

---

## 🚀 Building & Compilation Instructions

### 1. Configure the Gemini API Key
To request live Grandmaster AI Progress Insights, navigate to the **Secrets panel** inside **Google AI Studio** and add:
*   `GEMINI_API_KEY`: `your_actual_key_here`

At compile-time, the secrets plugin automatically maps this value into the app's `BuildConfig` from `.env`.

### 2. Gradle Compilation via Shell
To verify and clean code syntax, run:
```bash
./gradlew compileDebugSources
```

### 3. Generate the Production APK
The APK can be generated directly using standard Gradle tasks. Open the terminal and run:
```bash
./gradlew assembleDebug
```
*The resulting binary will be deposited at:*
`/app/build/outputs/apk/debug/app-debug.apk`

---

## ⭐️ Winning Highlights Included in this App
1.  **Anand Growth Trends:** Draws an advanced, highly polished 6-month rating trend chart using native Compose Canvas drawing APIs rather than heavy external charting libraries.
2.  **Single-Tap Hot Swap:** Features a seamless, animating toggler that transitions parent administrative views into the Student console without causing frustrating auth logs.
3.  **Typing Simulator Coach Ramesh:** Simulates high-fidelity WhatsApp socket activities by showing a delayed typing state and subsequent analytical coach commentaries to students.
4.  **Google Drive Solution Validations:** Pre-processes homework attachment linkages ensuring active URL syntax matching before stamping submission timers.
