# Bromley Bins · Google Play production

This is the first Android release candidate. The privacy page is live. No Play release has been submitted. The choices below are proposed for the Faff:Naught organisation account.

| Play Console field | Value |
| --- | --- |
| App name | Bromley Bins |
| Package | `com.faffnaught.bromleybins` |
| Release | 1.0.0 (8), Android 8+ (API 26), target Android 16 (API 36) |
| Type and category | App · Tools |
| Language, country and price | English (United Kingdom) · United Kingdom only · Free |
| Publisher | Faff Naught Ltd, trading as Faff:Naught |
| Support and privacy email | hello@faffnaught.com |
| Developer website | https://faffnaught.com/ |
| Privacy policy | https://faffnaught.com/bromley-bins/privacy/ |

## Submission order

1. In the [Play Console](https://play.google.com/console/), check the Faff:Naught organisation account and whether Bromley Bins already exists. Use the values above when setting up the app. Confirm your public support inbox works. Review the declarations and terms as the publisher.
2. Complete the [App content forms](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en) with the [declaration worksheet](declarations.md) and [Data safety review](privacy-review.md). Verify the remaining operator questions before certifying the form. The policy URL is public and appears in the app.
3. Copy [the listing](listing.md) into the English (UK) listing fields without Markdown. Use [the icon](artwork/icon.png), [feature graphic](artwork/feature.png) and three phone screenshots in numerical order. The screenshots use the labelled sample. The council source and independence statement belong in the full description.
4. Select United Kingdom for production. Check the account has production access. Under **Test and release → Production**, create a release, review [Play App Signing](https://developer.android.com/studio/publish/app-signing) and choose a Google-generated app signing key for a new app. Keep the local upload key and its password backed up securely and separately.
5. Upload only `Bromley-Bins-1.0.0-8.aab`. Check package, version, [target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en) and signing identity. Paste [release notes](release-notes.txt) with the en-GB language tag. Review App Bundle Explorer, automated checks and any account-specific tasks.
6. Review the release and changes in Publishing overview before sending for review. The [first production release](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en) has no percentage rollout. Once approved it may go live across the selected market. No tester list is part of this plan.

## Final checks

- Confirm the [published policy](https://faffnaught.com/bromley-bins/privacy/) still opens from a signed-out browser. Address lookup, the confirmation dialog and **Settings → About & privacy** all link to it.
- Review the new permission flow and the [device checklist](tester-notes.md) on a phone. Check one real evening reminder and at least one background refresh. Disable alerts in the earlier debug app if both versions are installed.
- Keep the signed AAB, the generated checksums and the release documentation together. Never upload the debug APK, developer keystore or whole preparation ZIP to Play. A sideloaded release APK uses a different signer from the Google-signed app after enrolment.
