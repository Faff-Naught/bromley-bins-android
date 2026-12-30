# Data safety and privacy review · 1.0.0

The Android app sends data directly to external services. The absence of a Faff:Naught backend does not mean there is no collection. See the [live policy](https://faffnaught.com/bromley-bins/privacy/), [Google’s definitions](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) and [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en).

## Data safety worksheet for release reviews

| Question | Proposed response and reasoning |
| --- | --- |
| Collects or shares covered data | Yes. The app transmits the postcode and a property-specific council identifier. |
| Personal info → Address | Collected for app functionality. Treat the postcode and property ID as address data even though the full display label is local. Required because the app’s primary function is to show live dates for a specific property. The offline sample works without an address. |
| Shared | Conservatively declare Address shared for app functionality. The council and Sky No Limit receive different parts of the lookup. Google excludes some expected user-initiated transfers and prominent disclosure with consent. Check the scope of these exceptions for recurring requests before relying on one. Do not assume both are contracted processors. |
| Processed ephemerally | Use **No** for Address. Property schedules may be cached and the property ID appears in the URL. Memory-only processing has not been established. |
| Encrypted in transit | Yes for app traffic. Both endpoints use HTTPS with redirects disabled and cleartext traffic disabled. |
| Accounts | No account creation or sign-in. |
| Data deletion | The policy has instructions and a privacy contact. A local Forget action cannot delete other services’ logs. Only claim a deletion request mechanism for the data the business can actually handle. Verify request routing with the providers before declaring the scope. |
| Independent security assessment | No independent assessment claimed. |

## What leaves the device

- A postcode search sends an HTTPS POST to [Bromley Council](https://www.bromley.gov.uk/privacy). It returns addresses with council IDs. Filtering takes place locally. Leaving the search discards unselected matches.
- After confirmation, the app sends the property ID in the path of an HTTPS GET to api.skynolimit.dev. App opens, manual refreshes and background checks around every six hours can repeat this request. [Sky No Limit’s policy](https://skynolimit.dev/privacy_policy), section 02, covers IP addresses and HTTP details, Hetzner in Finland and Cloudflare’s global network. The separate Train Track UK retention schedule does not apply here.
- Address label, saved response, update status, filters and reminders are in private local storage with backup disabled. The app sends no device push token. The widget and alerts show collection information without the address. Forget removes the property, dates and automatic refreshes and alerts. Clear app storage to remove preferences. The app has no analytics or ads SDK.
- Support emails and the external policy website are separate from app traffic. The Android app does not ask for email addresses. The site uses GitHub Pages, which [logs IP addresses for security](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages).

## Checks before updating the declarations

1. Ask the operators whether they record full request paths, source IPs or derived locations, how long caches and logs last, whether they use them to identify devices, and how deletion requests are handled. No need to send a resident’s details. Revisit Device or other IDs and approximate or precise location if the answers show identification or location inference. A property ID identifies a home, not a phone. No GPS, device identifier or inferred device location was found in the app code.
2. Confirm the public contact and the publisher’s basis for processing. The notice uses legitimate interests for providing requested dates, keeping the app working and dealing with enquiries. Record the business’s assessment using [ICO guidance](https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/lawful-basis/a-guide-to-lawful-basis/legitimate-interests/). The purpose is a requested household schedule. Postcode lookup and an ID allow the live feature without a Faff:Naught address database. The chief risk is linking a home to a network address through repeated requests. The sample, disclosure, explicit confirmation, limited fields, HTTPS and Forget reduce that risk. Reassess if operators use data for other purposes.
3. Review the actual fields on Play Console, including any new declarations. Make any required changes to this worksheet, the app and the policy together. This is a proposed set of answers, not a certification of third-party practices.
