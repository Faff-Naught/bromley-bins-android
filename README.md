# Bromley Bins for Android

[Download Bromley Bins on Google Play](https://play.google.com/store/apps/details?id=com.faffnaught.bromleybins)
for Android 8.0 and later in the UK. Free, with no ads or sign-in.

See which bins go out next, set an evening reminder and check collection
dates on a resizable home screen widget. Choose **View sample schedule**
to try the app offline without entering an address.

<p>
  <img src="play/artwork/phone-1-welcome.png" width="30%" alt="Welcome screen with address lookup and sample options">
  <img src="play/artwork/phone-2-sample.png" width="30%" alt="Sample schedule with upcoming bin collections">
  <img src="play/artwork/phone-3-settings.png" width="30%" alt="Settings for bin filters and reminders">
</p>

Faff Naught Ltd (Faff:Naught) publishes this native Kotlin and Jetpack
Compose app. Michael Wagstaff created [Bromley Bins for iOS](https://github.com/mwagstaff/bromley-bins)
and runs the Sky No Limit schedule service used here with his permission.
This independent community app does not represent Bromley Council.
Check [the council website](https://recyclingservices.bromley.gov.uk/waste)
for official dates.

[App support](mailto:bromleybins@faffnaught.com) · [Privacy](https://faffnaught.com/bromley-bins/privacy/) · [Report a security issue](SECURITY.md) · [Contribute](CONTRIBUTING.md)

## Developing and forking

Use the sample and local test fixtures during development. Permission for
this app to use the live schedule service does not extend automatically to
forks. Arrange your own access with the operator or use your own backend
before distributing a fork with live schedules.

## Licence and artwork

Faff Naught Ltd licenses its original Android source code, tests and build
scripts under the [MIT Licence](LICENSE). This also covers the original code
in the first Google Play release (tag `v1.0.0`). Keep the copyright and
licence notice with copies or substantial portions of the code.

The MIT grant excludes the Bromley Bins and Faff:Naught names, logos,
branding and artwork. Their respective owners reserve those rights.
The excluded artwork comprises the following files.

- [Google Play graphics and screenshots](play/artwork/)
- The launcher icon in [mipmap-anydpi](app/src/main/res/mipmap-anydpi/ic_launcher.xml)
- The illustrations and icons in [drawable](app/src/main/res/drawable/) named
  `bin_*.xml`, `ic_bin.xml`, `ic_bin_mono.xml`, `ic_notification.xml` and
  `welcome_street.xml`

Use your own branding and artwork for a distributed fork unless you have
permission from the rights holders. The licence grants no rights to the
separate iOS project or access to the live schedule service. Third-party
components retain their own licences, including the Gradle wrapper under
[Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0).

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

Install Android Studio and a JDK 21 distribution. In Android Studio's
**SDK Manager**, install **Android SDK Platform 36**, **Android SDK Build-Tools**
35.0.0 (used by Gradle) and 36.0.0 (used for verification), and **Android SDK
Platform-Tools**. To run the app on Apple Silicon,
install **Android Emulator** and create a virtual device with an ARM64 system
image. Select JDK 21 as Android Studio's Gradle JDK for this project's
Gradle 8.14.5 wrapper, including on Studio versions that bundle JBR 25.

In zsh, run the following from the project root. If Android Studio lists a
different SDK location, use that path for `ANDROID_HOME`.

```zsh
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$HOME/.local/bin:$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

To keep these settings, add the exports to your zsh profile outside the
checkout. Keep SDK paths in local.properties and IDE-specific Gradle settings
in .gradle/config.properties if needed. Both files are ignored by Git.
The Mac generates its own debug key. Use an emulator or a fresh installation
if your phone already has a debug build signed on another computer.

### Address lookup

Back from the initial lookup returns to the welcome screen. The sample
choice persists until a property is selected. An unavailable live schedule
never falls back to the sample.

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
alerts.**

Only debug builds show the reminder tests. With at least one bin visible,
choose one of the following actions in Settings.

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

Version **1.0.0 (build 9)** is the first Google Play release. Release builds
use R8 for code optimisation and resource shrinking. The reminder test
controls are available only in debug builds.

See the [release checklist](play/README.md) for the production
application ID `com.faffnaught.bromleybins`, Play Console steps, artwork
and declarations. The development ID remains `dev.local.binpreview` for
in-place upgrades. Debug and Play builds have separate data. The Android
implementation and illustrations are original.

Only run the signing helpers from a trusted checkout after reviewing changes
to the scripts, Gradle wrapper and build logic. Contributors can build and
test both variants without signing credentials.

### Windows release build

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

### macOS release build

Download the standalone `bundletool-all-*.jar` from
[Google's bundletool releases](https://github.com/google/bundletool/releases).
For example, save version 1.18.3 as
`$HOME/.local/share/bundletool/bundletool-1.18.3.jar` and place the
following launcher at `$HOME/.local/bin/bundletool`. Create the two folders
if needed.

```sh
#!/bin/sh
exec "$JAVA_HOME/bin/java" -jar "$HOME/.local/share/bundletool/bundletool-1.18.3.jar" "$@"
```

In the zsh session configured above, make the launcher executable and verify
it is on `PATH`. The release helper uses it to check the bundle manifest.

```zsh
chmod 755 "$HOME/.local/bin/bundletool"
bundletool version
```

Use the existing upload keystore at
`$HOME/.android/bromley-bins-upload/mac-upload.p12`. Keep the folder at mode
`700` and the file at mode `600`.

```zsh
chmod 700 "$HOME/.android/bromley-bins-upload"
chmod 600 "$HOME/.android/bromley-bins-upload/mac-upload.p12"
```

Keep the existing keystore in place. If it is missing, restore the existing
upload key from your secure backup. Store the keystore password in the
macOS Keychain once by running this command in Terminal. Leave `-w` last
with no value and enter the password at the hidden prompt.

```zsh
/usr/bin/security add-generic-password -a bromley-bins-upload -s com.faffnaught.bromleybins.upload -l 'Bromley Bins Android upload' -w
```

From the project root, run the local release helper.

```zsh
./tools/Build-Internal.sh
```

The helper reads the shared store and key password from Keychain at build
time. Keep all four `BROMLEY_*` signing variables unset in your shell.
After the first successful online build, use `./tools/Build-Internal.sh --offline`
to build with Gradle's cached dependencies while travelling.

The helper runs release unit tests and lint, checks the APK and AAB signatures
and verifies the package ID `com.faffnaught.bromleybins`. It compares the
signing certificate with the Windows upload key's SHA-256 fingerprint
`5B:B0:16:06:E2:E5:A0:8F:AA:49:D8:4A:CB:18:D0:8E:BA:A7:02:17:CD:BA:7B:11:7B:EF:68:FE:42:61:64:55`.

- Signed AAB at `app/build/outputs/bundle/release/app-release.aab`
- Signed APK for local testing at `app/build/outputs/apk/release/app-release.apk`

The helper prints SHA-256 file checksums. Save the verified AAB outside the
build directory as `Bromley-Bins-<versionName>-<versionCode>.aab` alongside
its checksum before running a clean build. Both artifacts stay local.
Upload and publishing are separate Play Console steps.
