#!/bin/bash
# Local production build only. The Windows helper continues to use DPAPI.
set +x
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."

fail() { printf 'Error: %s\n' "$*" >&2; exit 1; }
[[ "$(uname -s)" == Darwin ]] || fail "This workflow requires macOS Keychain."
[[ $# == 0 || ( $# == 1 && $1 == --offline ) ]] || fail "Usage: $0 [--offline]"
for name in BROMLEY_STORE_FILE BROMLEY_KEY_ALIAS BROMLEY_STORE_PASSWORD BROMLEY_KEY_PASSWORD; do
    [[ -z "${!name-}" ]] || fail "Unset $name before using the Keychain workflow."
done
: "${JAVA_HOME:?Set JAVA_HOME to a compatible JDK (see README.md)}"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/36.0.0:$PATH"
for tool in keytool jarsigner apksigner aapt2 bundletool; do
    command -v "$tool" >/dev/null || fail "Missing $tool. See README.md."
done

expected_cert=5bb01606e2e5a08faa49d84acb18d08ebaa70217cdba7b117bef68fe42616455
expected_id=com.faffnaught.bromleybins
export BROMLEY_STORE_FILE="$HOME/.android/bromley-bins-upload/mac-upload.p12"
export BROMLEY_KEY_ALIAS=bromley-bins-upload
[[ -f "$BROMLEY_STORE_FILE" && -O "$BROMLEY_STORE_FILE" && ! -L "$BROMLEY_STORE_FILE" ]] ||
    fail "Restore your existing upload keystore at $BROMLEY_STORE_FILE."
[[ "$(stat -f '%Lp' "$BROMLEY_STORE_FILE")" == 600 ]] ||
    fail "Restrict the keystore to its owner with chmod 600."
apk=app/build/outputs/apk/release/app-release.apk
aab=app/build/outputs/bundle/release/app-release.aab

# Limit secret lifetime to this subshell. Never pass the password on a command line.
(
    BROMLEY_STORE_PASSWORD="$(/usr/bin/security find-generic-password \
        -s com.faffnaught.bromleybins.upload -a "$BROMLEY_KEY_ALIAS" -w)" ||
        fail "Cannot read the upload password from Keychain."
    [[ -n "$BROMLEY_STORE_PASSWORD" ]] || fail "The Keychain password is empty."
    export BROMLEY_STORE_PASSWORD
    store_args=(-keystore "$BROMLEY_STORE_FILE" -storetype PKCS12 -storepass:env BROMLEY_STORE_PASSWORD)
    cert="$(keytool -exportcert "${store_args[@]}" -alias "$BROMLEY_KEY_ALIAS" |
        shasum -a 256 | awk '{print $1}')" || fail "Cannot read the upload certificate."
    [[ "$cert" == "$expected_cert" ]] || fail "Upload certificate differs from the Windows build."
    printf 'Verified upload certificate SHA-256 %s\n' "$cert"
    BROMLEY_KEY_PASSWORD="$BROMLEY_STORE_PASSWORD" ./gradlew "$@" \
        --no-daemon --no-configuration-cache --console=plain \
        :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease :app:bundleRelease
    # Trust only the expected alias in this keystore, including for a self-signed upload certificate.
    result="$(jarsigner -J-Duser.language=en -verify -strict "${store_args[@]}" "$aab" "$BROMLEY_KEY_ALIAS")" ||
        fail "AAB signature verification failed."
    [[ "$result" == *"jar verified."* ]] || fail "AAB was not verified."
)

apk_cert="$(apksigner verify --print-certs "$apk" |
    awk '/^Signer #[0-9]+ certificate SHA-256 digest:/ {print tolower($NF)}')"
[[ "$apk_cert" == "$expected_cert" ]] || fail "APK signer differs from the Windows build."
aab_cert="$(keytool -J-Duser.language=en -printcert -jarfile "$aab" |
    awk '/SHA256:/ {gsub(/:/, "", $2); print tolower($2)}')"
[[ "$aab_cert" == "$expected_cert" ]] || fail "AAB signer differs from the Windows build."
apk_id="$(aapt2 dump packagename "$apk")"
aab_id="$(bundletool dump manifest --bundle="$aab" --xpath='/manifest/@package')"
[[ "$apk_id" == "$expected_id" && "$aab_id" == "$expected_id" ]] ||
    fail "Unexpected application ID (APK $apk_id, AAB $aab_id)."
bundletool validate --bundle="$aab" >/dev/null
printf 'Verified release APK and AAB for %s. SHA-256 file checksums follow.\n' "$expected_id"
shasum -a 256 "$apk" "$aab"
