# Play Console declaration worksheet

Review these suggested responses against the live console and the intended audience. Faff Naught Ltd makes the final declarations.

| Section | Proposed response for 1.0.0 |
| --- | --- |
| Privacy policy | https://faffnaught.com/bromley-bins/privacy/ |
| App access | All features available without login, subscription, paid membership or special access. A live schedule depends on finding a supported Bromley property. Use the sample for a walkthrough. |
| Ads and advertising ID | No ads. No advertising ID permission or advertising SDK. |
| Government apps | Independent community utility. No official affiliation or authorisation claimed. It displays council information and does not submit government forms or reports. Source https://recyclingservices.bromley.gov.uk/waste |
| Target audience | Proposed 18 and over, for adult householders managing bin collections. Confirm this describes the intended audience before selecting it. Do not treat it as the app’s content rating. |
| Content rating | Use the IARC questionnaire for a utility, typically All other app types. Provide a monitored email. No violence, sexual content, profanity, gambling, controlled substances, user chat, public uploads, purchases or unrestricted web browsing. The app opens specific external pages in a browser. Use the rating calculated by IARC. |
| Financial features | No financial features or payments. |
| Health apps | No health or medical features. |
| News or magazine | No. This is a household collection calendar. |
| Accounts and deletion | Account creation is unavailable. No account-deletion URL. On-device data can be removed with Forget or by clearing app storage. See the separate data-deletion question in the privacy worksheet. |
| Permissions | Notifications are optional. No exact alarms, device location, contacts, photos, storage or advertising ID. WorkManager contributes network checks, wake lock, boot handling and the base foreground service permission. The periodic worker is ordinary background work and declares no foreground service type. |

The [government information guidance](https://support.google.com/googleplay/android-developer/answer/9514050?hl=en) calls for a clear source and an independence statement. Keep both in the listing and the app. Review any new or conditional forms Play presents for this account or artifact.

## Reviewer walkthrough

No credentials are required. Tap **View sample schedule** to explore dates, filters, the home screen widget and test notifications. Sample dates never trigger automatic reminders. For live information, choose **Find your address**, enter a supported London Borough of Bromley postcode and choose a property. The app asks before sending its property ID to Sky No Limit. Cancel returns to the results. **Agree and get dates** loads the schedule. Automatic reminders require a live address and notification permission. **Settings → Forget** removes the saved property.
