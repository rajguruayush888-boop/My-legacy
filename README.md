# MY LEGACY — Android starter project

Native Android application starter built with Kotlin, Jetpack Compose, Room, Firebase Authentication, Firestore and Firebase Storage dependencies.

## Included
- Premium black-and-gold Compose UI
- Dashboard statistics
- Add and browse Academic, Certificate, Skill, Portfolio, Milestone and Goal records
- Search and category filtering
- Goal progress
- Local Room persistence
- Email/password registration and sign-in
- Google sign-in flow using Android Credential Manager
- Basic Firestore upload of pending records after authentication

## Open and build
1. Install Android Studio (current stable) and Android SDK 35.
2. Open this folder in Android Studio and allow Gradle sync.
3. For an offline/local-only demo, run the app without Firebase configuration. Room records are stored on the device.
4. To enable cloud authentication and sync, create a Firebase project and add an Android app with package name `com.mylegacy.app`.
5. Download the Firebase `google-services.json` file into `app/`.
6. In Firebase Console enable Email/Password and Google providers under Authentication.
7. Add the Firebase project's Web client ID to `app/src/main/res/values/strings.xml` as `default_web_client_id`.
8. Create a Cloud Firestore database and apply `firebase/firestore.rules`.
9. Enable Firebase Storage and apply `firebase/storage.rules`.
10. Sync Gradle, then choose Build > Build Bundle(s) / APK(s) > Build APK(s).

APK output after a successful Android Studio build:
`app/build/outputs/apk/debug/app-debug.apk`

## Important implementation notes
- The app stores records locally first. When a signed-in Firebase user is present, pending records are uploaded to that user's Firestore path.
- This starter does not yet download/merge remote changes from Firestore, implement a WorkManager retry worker, or upload selected certificate files to Firebase Storage. Those are sensible next implementation steps before production release.
- Certificate/photo/PDF picker UI and per-record attachment upload are not yet wired into the screens.
- Before public release, add account deletion/export, stronger validation, automated tests, crash reporting, backup policy review, and production security review.
- Never commit `google-services.json` or signing keys to a public repository.
