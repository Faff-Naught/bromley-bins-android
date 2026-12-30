# Bromley Bins · Google Play production

[Bromley Bins is live on Google Play](https://play.google.com/store/apps/details?id=com.faffnaught.bromleybins)
in the United Kingdom. Version 1.0.0 (build 9) was the first production
release. The files here document that release and provide a starting point
for updates.

| Play Console field | Value |
| --- | --- |
| App name | Bromley Bins |
| Package | `com.faffnaught.bromleybins` |
| Release | 1.0.0 (9), Android 8+ (API 26), target Android 16 (API 36) |
| Type and category | App · Tools |
| Language, country and price | English (United Kingdom) · United Kingdom only · Free |
| Publisher | Faff Naught Ltd, trading as Faff:Naught |
| App support email | bromleybins@faffnaught.com |
| Privacy contact | hello@faffnaught.com |
| Developer website | https://faffnaught.com/ |
| Privacy policy | https://faffnaught.com/bromley-bins/privacy/ |

## Preparing the next update

1. Open the existing Bromley Bins app in [Play Console](https://play.google.com/console/).
   Check the package and the latest version code across all tracks. Use a new,
   higher code for the next upload. Build 9 is already in use.
2. Review the [declarations](declarations.md), [Data safety worksheet](privacy-review.md)
   and [privacy policy](https://faffnaught.com/bromley-bins/privacy/) against the
   actual app and current console forms. The worksheets are guidance for the
   publisher. Play Console holds the submitted answers.
3. Check the [UK listing](listing.md), [icon](artwork/icon.png),
   [feature graphic](artwork/feature.png) and phone screenshots
   ([welcome](artwork/phone-1-welcome.png), [sample](artwork/phone-2-sample.png),
   [settings](artwork/phone-3-settings.png)). Use the labelled sample and keep
   the council source and independence statement in the full description.
   Update the [release notes](release-notes.txt) for the new version.
4. Run the [development checks](../CONTRIBUTING.md#test-a-change) and the
   [device checklist](tester-notes.md). Build with the existing upload key using
   the [release instructions](../README.md#google-play-production).
5. Verify the package, version and signing certificate. Archive the signed
   bundle, APK, checksums, store materials and matching R8 mapping file
   (`app/build/outputs/mapping/release/mapping.txt`) together outside Git.
   Retain the mapping from that exact build for crash reports.
6. Upload only the new signed AAB to the intended track. Check the bundle
   details, country selection, release notes and automated checks. Review all
   pending changes in Publishing overview before submission. Check the
   publication settings separately before rollout.

## Final checks

- Open the published policy from a signed-out browser and from the app.
- Check an evening reminder and a background refresh on a phone. Disable
  alerts in any debug installation first.
- Keep the upload key and password separate from the release archive.
  Google Play signs distributed APKs with the app signing key. A locally
  signed APK uses the upload key and cannot update a Play installation
  signed with a different key.
