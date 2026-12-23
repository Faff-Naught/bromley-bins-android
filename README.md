# Bromley Bins for Android

A native Kotlin and Jetpack Compose app for Android 8.0 and above.
Michael Wagstaff created [Bromley Bins for iOS](https://github.com/mwagstaff/bromley-bins)
and runs the schedule service used with his permission. This community
project is independent of Bromley Council.

First launch offers address lookup or a labelled sample. Back from the
initial lookup returns to the welcome screen. The sample choice persists
until a property is selected. Forgetting a property restores the welcome
screen. An unavailable live schedule never falls back to the sample.

## Try it

Open this folder in Android Studio with Android SDK 36 installed and run
the app module on an emulator or test device. To build from PowerShell,
set ANDROID_HOME to your Android SDK directory or use Android Studio's
local.properties file, then run the Gradle wrapper.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

The debug build is at `app/build/outputs/apk/debug/app-debug.apk`.
Open Settings, hide Food waste, then go back and relaunch to verify your
preference sticks. Hide all visible types to try the empty state.

### macOS development

Install Android Studio and Android SDK Platform 36. Open the cloned folder
in Android Studio, or run the following from the project root in Terminal.
These paths assume the standard Android Studio and SDK locations.

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

For an emulator on Apple Silicon, choose an ARM64 system image. The Mac
generates its own debug key. Use an emulator or a fresh installation if
your phone already has a debug build signed on another computer. The
existing Windows upload key is only needed for signed releases.

### Address lookup

Choose **Find your address** from the home screen or Settings. Enter a
postcode and tap **Find addresses**. The app sends the postcode directly
to [Bromley Council](https://recyclingservices.bromley.gov.uk/waste)
over HTTPS. The address filter runs locally. Tap one result to review
the address and background refresh disclosure. **Agree and get dates**
saves the address label and council property ID in the app's private
preferences. Cancel returns to the list. Other results are discarded
when you leave the picker. The [privacy policy](https://faffnaught.com/bromley-bins/privacy/)
is available before a search, at confirmation and under **Settings → About & privacy**.

The app sends the selected property ID in an HTTPS GET request to
`https://api.skynolimit.dev/bromley-bins/api/bins/{propertyId}/collections`.
The ID identifies a property and should be treated as private. The API
does not receive the typed postcode, full address label, notification
token or reminder preferences from the app. Upgrades from the 0.3 demo
ask before connecting a previously saved property.

To switch properties, use **Settings → Change address**. Cancelling a
search leaves the previous address intact. **Forget** removes the selection
and cached dates and stops collection reminders. Address details stay
off the home screen, widget and notifications.

### Reminders

In Settings, pick a time for the day before collection. Times follow
Europe/London even when the phone is abroad. The default is 19:00.
Turn reminders on after connecting your first property. Android may delay
delivery for battery management. **Sample dates never trigger automatic
alerts.** To try delivery with at least
one bin visible, choose one of the following actions.

- **Test now** posts a sample notification with the next visible bins.
- **Test in background** requests a one-off alarm for about ten seconds
  later. Return to the home screen to see it arrive. Android can delay
  inexact alarms. A second request replaces the first, and the receiver
  ignores a test more than 30 minutes old.

Allow notifications when prompted. Test messages use the same channel as
collection reminders. Neither test requires exact alarm access.

### Home screen widget

Tap **Add home screen widget** in Settings and confirm in the launcher.
You can also long-press an empty area of the home screen and find **Bromley
Bins** in Widgets. The widget shows the next visible collection.
The default size is 2×1. Long-press the widget and drag the handles to resize
it horizontally or vertically, down to 1×1 on launchers that allow it. The
smallest tile prioritises the date. Larger sizes add coloured bin icons and
names. Change a filter to update the widget, or tap it to open the app.

## Schedule refresh

`BromleyLookup` reads the council's HTML address picker. If its structure
changes, update the parser and synthetic test cases in `AddressLookupTest`.
Do not save real address lists as test fixtures.

`ScheduleSync` checks the selected property against the response before
replacing the cache. The app checks on resume when due and WorkManager
requests a network-connected refresh approximately every six hours.
Tap **Refresh** to request an update sooner. The API handles holiday
adjustments and may return cached results. Offline, the app retains the
last successful schedule and uses it for the widget and reminders.
Check the council website if the saved dates look out of date.

## Google Play production

See the [release checklist](play/README.md) for the confirmed release
application ID `com.faffnaught.bromleybins`, Play Console steps, artwork
and declarations. The development ID remains `dev.local.binpreview` for
in-place upgrades. Debug and Play builds have separate data. The Android
implementation and illustrations are original.

From PowerShell on the Windows profile that holds the upload key, run
`.\tools\Build-Internal.ps1` to produce and verify the signed release AAB.
The script name predates the production launch. It does not upload to any track.
Run `.\tools\Check-PlayAssets.ps1` to validate the store listing and PNGs. The build
helper also builds a signed APK for local smoke testing, runs release
unit tests and runs lint. Use `-CreateUploadKey` only once for an entirely
new app. The first key for this project has already been created.

The helper stores the key in `%USERPROFILE%\.android\bromley-bins-upload\upload.p12`.
Its random password is protected by Windows DPAPI in `password.dpapi` in
the same folder. Protect the profile and keep a recoverable backup of
the key and password separately in secure storage. Copying the DPAPI
file alone to another account or computer will not unlock the key.
Keep all signing material out of Git, Play listing files and tester emails.

An alternative build environment can supply `BROMLEY_STORE_FILE` (absolute
path), `BROMLEY_STORE_PASSWORD`, `BROMLEY_KEY_ALIAS` and `BROMLEY_KEY_PASSWORD`
through its secret manager and run `.\gradlew.bat :app:bundleRelease`.
Without signing variables plain Gradle produces an unsigned bundle.
Increment versionCode before uploading another build to the same Play app.
