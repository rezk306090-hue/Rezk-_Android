# Rezk Android project

This is an editable Android Studio project scaffold for the Rezk image-reposting app.

## Included
- Arabic dark/teal interface branded **Rezk**.
- The supplied portrait is used in the header/background.
- Template image picker and input/output folder pickers using Android Storage Access Framework.
- Batch processing of images in the selected input folder.
- Green target-color RGB/tolerance controls.
- Processing progress and status.

## Processing behavior in this starter
The app scans the selected template for pixels matching the chosen RGB target (within tolerance), calculates their bounding rectangle, and places each poster image into that rectangle using center-crop. This is a functional first implementation, but it is **not yet verified as pixel-for-pixel identical** to the original Nova app. The exact original algorithm must be validated against sample inputs and outputs.

## Build APK
1. Open this folder in Android Studio (Giraffe or newer).
2. Install Android SDK Platform 35 and accept licenses.
3. Allow Gradle sync to complete.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

Command line (with Android SDK and Gradle available):
```bash
gradle assembleDebug
```

Package/application ID: `com.rezk.app`
Display name: `Rezk`
