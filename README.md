# Health Passport - Hackathon Project "Ten"

## Concept
Dial a code (`111*<Number>`) -> Get Medical Data via SMS.

## Setup Instructions

1. **Open Android Studio**.
2. **New Project** -> **Import Project** (or open existing).
3. Select the `Ten` folder (or the parent folder of `app` if you move it).
4. Ensure your `build.gradle` (Module: app) includes minimal dependencies if you are setting this up manually. 
   *(Note: This codebase contains the source files. You may need to generate a standard Gradle project wrapper if starting from absolute scratch, or copy these files into a new "Empty Activity" project).*

## Files Created
- **Manifest**: `src/main/AndroidManifest.xml` (Permissions & Component registration)
- **Profile UI**: `src/main/java/.../MainActivity.java` & `src/main/res/layout/activity_main.xml`
- **Logic**: `src/main/java/.../CallReceiver.java`

## How to Demo
1. Run the app on a physical device (Emulator often fails sending SMS).
2. Accept Permissions (SMS, Phone calls).
3. Fill in the profile (Name, Blood, Allergies...).
4. Click "Save".
5. Close the app (or lock phone).
6. Open **Phone Dialer**.
7. Dial `111*<Friend's Number>`.
8. Press Call.
9. Verify the call is **immediately ended**.
10. Check Friend's phone for the SMS.
