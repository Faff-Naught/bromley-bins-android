# Contributing to Bromley Bins

For app support, email [bromleybins@faffnaught.com](mailto:bromleybins@faffnaught.com).
For vulnerabilities, follow the [private reporting process](SECURITY.md).

## Reproduce a problem

Start with **View sample schedule** on a debug build. Include the app version,
Android version, device model and steps to reproduce. For widget issues,
include the launcher and widget size. For date problems, include the bin type,
dates and time zone.

Keep postcodes, addresses, property IDs, request URLs and unredacted logs out
of issues, screenshots and pull requests. Use invented data in tests. Check
with the maintainers before changing the data flow, service endpoints or
permissions.

## Test a change

Use the [development setup](README.md#try-it) and the checked-in Gradle wrapper.
No production key or live address is needed.

```sh
./gradlew :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease
```

On Windows, replace `./gradlew` with `.\gradlew.bat`. Run only reviewed code on a
machine with access to production credentials. For UI changes, check the sample
schedule, Settings and a resized widget. See the [device checklist](play/tester-notes.md).

## Send a change

Keep each pull request focused. Describe the user-visible change and how you
tested it. Attach sample-only screenshots for visual changes. Leave release
versioning and signing to the maintainers. Include the source and licence of
any third-party material. Review the [code licence and artwork exclusions](README.md#licence-and-artwork)
before proposing changes to code or graphics.

The [iOS project](https://github.com/mwagstaff/bromley-bins) and the live
schedule service are maintained separately. Use the offline sample for
development. Arrange permission with the service operator or provide your
own service before distributing a fork that uses live schedules. Do not run
automated tests against residents' properties or production endpoints.
