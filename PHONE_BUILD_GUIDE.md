# Build MY LEGACY from an Android phone

This project includes `.github/workflows/android-apk.yml` for a cloud build.

## Phone-only steps

1. Download and extract `MY_LEGACY_Android_Project.zip` using your phone's Files app.
2. In your mobile browser, sign in to GitHub and create a new repository named `my-legacy-android`.
3. Upload the contents of the extracted `MY_LEGACY_Android` folder to the repository. Make sure hidden files/folders are included, especially `.github/workflows/android-apk.yml`.
4. Open the repository's **Actions** tab.
5. Select **Build MY LEGACY APK** in the workflows list.
6. Tap **Run workflow** and confirm.
7. Wait for the run to finish. Open the successful run and find **Artifacts** near the bottom.
8. Download `MY-LEGACY-debug-apk`, extract it, then tap `app-debug.apk` to install.

If GitHub's mobile page does not show the Actions controls, use your browser menu and enable **Desktop site**.

## Notes

- The app now includes a Document Vault: use Add photo for Android Photo Picker or Add PDF for the system document picker. Imported metadata is stored in Room; Firebase Storage backup is available after Firebase setup and sign-in. Granting persistent URI access lets the app reopen imported files later.

This workflow builds a debug APK in GitHub's hosted Linux environment; it does not require Android Studio on your phone.
- Firebase features remain disabled until you add a valid `app/google-services.json`, enable the required Firebase providers, and configure the Google web client ID.
- Keep Firebase configuration and signing credentials private. Do not upload signing keys or passwords to a public repository.
- The generated debug APK is for testing, not a Play Store release.
