# Google Play Store Policy Risk Assessment — "AdNoise"

**Prepared:** 2026-08-19
**Scope:** Primary-source policy research to inform a distribution-channel decision (Google Play vs. sideload/F-Droid) for a real Android app.

## App concept under assessment

"AdNoise" is conceptually similar to the desktop browser extension AdNauseam, but implemented as a native Android app rather than a browser extension. It (1) fires decoy/noise search queries from the user's own device — plain HTTP requests to search engines and/or WebView page loads — for the sole purpose of diluting the user's *own* ad-interest profile as inferred by search engines/ad networks, and (2) reads the device's own Advertising ID (`AD_ID`/GAID) purely to show the user their current ID and remind/nudge them to reset it via OS Settings. Critically: AdNoise does **not** integrate any ad SDK, does not render, click, or interact with any real ad network's ad inventory or ad impressions, and does not transmit the AD_ID anywhere. This document asks whether Google Play's current policies, in their plain text, reach this behavior, and what precedent exists for comparable apps.

---

## 1. Does the Ads / Ad Fraud & Invalid Traffic policy, or Deceptive Behavior / Mobile Unwanted Software policy, plausibly apply?

### 1.1 Ad Fraud policy — verbatim text

Source: [Ad Fraud — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9969955?hl=en), accessed 2026-08-19.

> **Policy Summary**
> To maintain the mobile ad ecosystem trust, Google Play strictly prohibits Ad Fraud, which is a form of invalid traffic, and defined as any ad interaction that tricks an ad network into believing traffic is from real user interest. This includes showing hidden ads, auto-clicking ads, faking install attributions, showing ads outside the app, or misrepresenting your app's identity (like its package name or device type) to ad networks.

> **Full Policy**
> Ad fraud is strictly prohibited. Ad interactions generated for the purpose of tricking an ad network into believing traffic is from authentic user interest is ad fraud, which is a form of invalid traffic. Ad fraud may be the byproduct of developers implementing ads in disallowed ways, such as showing hidden ads, automatically clicking ads, altering or modifying information and otherwise leveraging non-human actions (spiders, bots, etc.) or human activity designed to produce invalid ad traffic. Invalid traffic and ad fraud is harmful to advertisers, developers, and users, and leads to long-term loss of trust in the mobile Ads ecosystem.
>
> Here are some examples of common violations:
> - An app that renders ads that are not visible to the user.
> - An app that automatically generates clicks on ads without the user's intention or that produces equivalent network traffic to fraudulently give click credits.
> - An app sending fake installation attribution clicks to get paid for installations that did not originate from the sender's network.
> - An app that pops up ads when the user is not within the app interface.
> - False representations of the ad inventory by an app, for example, an app that communicates to ad networks that it is running on an iOS device when it is in fact running on an Android device; an app that misrepresents the package name that is being monetized.
>
> **Key Considerations — Do:** Ensure all ads are visible to users and properly rendered within the app interface. Ensure all ad clicks are a direct result of genuine, intentional user interactions. Accurately represent your app's identity to ad networks. Ensure all traffic, clicks, and installation attributions are the result of authentic user interest.
> **Don't:** Don't render ads that are hidden, off-screen, or invisible to the user. Don't automatically generate clicks or use bots, scripts, or other non-human actions to create ad traffic. Don't implement ads in a way that tricks or incentivizes users into accidental clicks. Don't display ads (like pop-ups) when the user is not actively in your app.

**Reasoning:** Every clause of this policy is scoped to *ads themselves* — it defines ad fraud as tricking "an ad network," fabricating "ad interactions," "clicks on ads," "installation attribution clicks," or "ad inventory." The harmed parties named are "advertisers, developers, and users" of the ads ecosystem specifically. AdNoise never renders an ad, never has an ad SDK, never clicks anything an ad network would count as an ad impression/click, and never claims to be, or interacts with, any ad network's inventory. On the plain text, this policy is written around apps that monetize via, or interact with, real ad placements — which AdNoise structurally cannot do because it has no ad integration at all. **The plain language does not appear to reach AdNoise's decoy-search-query behavior.** The residual risk is that "invalid traffic" is a broader umbrella term Google uses across its ad ecosystem (e.g., for publishers/advertisers on the open web), and a reviewer could try to stretch "producing traffic designed to distort profiling systems" into this bucket by analogy — but the policy as published is anchored to ad-network interactions, not general search engine querying.

### 1.2 Mobile Unwanted Software policy — verbatim text

Source: [Mobile Unwanted Software — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9970222?hl=en), accessed 2026-08-19.

> **Policy Summary**
> ...Your app must deliver its promised value, be transparent about its functions and clearly disclose any bundled software. It must not misrepresent the device's state, impersonate others or generate fake ad traffic. You must handle all user data securely and in compliance with our User Data policies. Apps that interfere with device usability, show disruptive ads or mimic system prompts are prohibited.

> **Full Policy — "Transparent behavior and clear disclosures"**
> All code should deliver on promises made to the user. Apps should provide all communicated functionality. Apps should not confuse users.
> - Apps should be clear about the functionality and objectives.
> - Explicitly and clearly explain to the user what system changes will be made by the app. Allow users to review and approve all significant installation options and changes.
> - Software should not misrepresent the state of the user's device to the user...
> - **Don't utilize invalid activity designed to increase ad traffic and/or conversions.**
> - We don't allow apps that mislead users by impersonating someone else... or another app.

**Reasoning:** The one ads-adjacent clause here ("invalid activity designed to increase ad traffic and/or conversions") targets apps that inflate *ad traffic/conversions* — i.e., revenue-motivated ad fraud, the same fact pattern as §1.1. AdNoise's noise queries are not directed at increasing anyone's ad traffic or conversions; they are directed at a search engine's own profiling signal, for the user's own benefit, with no ad network downstream. The more directly applicable requirement in this policy is the **transparency** obligation: AdNoise must clearly disclose in its Play Store listing and in-app what it actually does (fires background/decoy search queries, reads the local AD_ID) — "apps should be clear about functionality and objectives" and must not contain "hidden, dormant, or undocumented features" (see [Deceptive Behavior](https://support.google.com/googleplay/android-developer/answer/9888077?hl=en), accessed 2026-08-19: *"Google Play prohibits apps from containing any hidden, dormant, or undocumented features. Your app's functionality should be reasonably clear to your users."*). This is a **compliance obligation on disclosure**, not a prohibition on the app's core function — i.e., it's satisfiable by simply describing the behavior accurately in the store listing, permission rationale, and Data Safety form, not a blocker to the concept.

### 1.3 Deceptive Behavior policy — verbatim text

Source: [Deceptive Behavior — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9888077?hl=en), accessed 2026-08-19.

> **Policy Summary**
> To maintain our commitment to a transparent and trustworthy user experience, Google Play prohibits misleading claims or information in apps. This includes misleading information in the description, title, icon and screenshots. Apps must not misrepresent their functionality, or claim impossible features...

> **Full Policy — "Behavior transparency"**
> Your app's functionality should be reasonably clear to users; don't include any hidden, dormant, or undocumented features within your app. Techniques to evade app reviews are not allowed... Don't include undocumented or hidden features that are designed to be activated remotely or after a certain amount of time.

**Reasoning:** As above, this is squarely a disclosure requirement: AdNoise's background/decoy-query behavior and battery/network use must be accurately and prominently described (title, description, in-app disclosure, and ideally a foreground service notification while active, given Android's own foreground-service transparency requirements). If accurately disclosed, this policy is satisfied; if AdNoise tried to *hide* its network activity or disguise it as something else (e.g., claim to be a pure "battery saver" while secretly issuing search queries), that would be a clear violation. The policy is a design constraint on transparency, not a ban on the underlying feature.

### 1.4 Section 1 conclusion

None of the four policies reviewed contain language that, on its face, prohibits self-directed decoy traffic that never touches a real ad network, SDK, or ad placement. The Ad Fraud and "invalid ad traffic" clauses are consistently and specifically anchored to interactions with **ad networks/ad inventory**, which AdNoise structurally excludes by design. The live risk is not "ad fraud" as defined, but (a) a manual reviewer analogizing AdNoise to ad fraud/bot-traffic concepts even though the policy text doesn't name this fact pattern, and (b) a straightforward Deceptive Behavior / Mobile Unwanted Software disclosure violation if the app's background network behavior, AD_ID read, or purpose is not clearly and prominently disclosed to users and in the store listing.

---

## 2. Advertising ID policy — read-only, non-transmitting use

### 2.1 Advertising ID policy — verbatim text

Source: [Advertising ID — Play Console Help](https://support.google.com/googleplay/android-developer/answer/6048248?hl=en), accessed 2026-08-19.

> The advertising ID is a unique, user-resettable, and user-deletable ID for advertising, provided by Google Play services. It gives users better controls and provides developers with a simple, standard system to continue to monetize their apps. It enables users to reset or delete their identifier.
>
> As part of Google Play services update in late 2021, the advertising ID will be removed when a user deletes their advertising ID in Android Settings. Any attempts to access the identifier will receive a string of zeros instead of the identifier.
>
> Additionally, when apps update their target to Android 13 or above will need to declare a Google Play services normal permission in the manifest file as follows:
> `<uses-permission android:name="com.google.android.gms.permission.AD_ID"/>`
> Some SDKs, such as the Google Mobile Ads SDK (play-services-ads) may already declare this permission in the SDK's library manifest... **This permission will be enforced starting from April 1, 2022 for all devices.**
>
> **Get the advertising ID:** To get the advertising ID in your apps, you can use the Advertising ID API. The Google Play Developer Program Policy requires that all updates and new apps uploaded to Google Play use the advertising ID (when available on a device) in place of any other device identifiers for **any advertising purposes**. You're responsible for ensuring that your apps are in compliance with policies regarding its usage, as well as all Play policies.
>
> Apps using a persistent ID other than the advertising ID **may receive a policy violation warning** ... If you receive a warning, you should ensure that any published APKs comply with the advertising ID related guidance in the Developer Program Policy.
>
> **Persistent identifiers:** Persistent identifiers are still available because there are various supported use cases which aren't related to advertising... You can use persistent identifiers as long as you have a privacy policy and handle the data in accordance with the Developer Distribution Agreement and all applicable privacy laws...

**Reasoning:** The entire operative constraint in this policy is phrased conditionally: "use the advertising ID ... **in place of any other device identifiers for any advertising purposes**." The prohibition is on using a *different, non-resettable* identifier (IMEI, MAC address, etc.) **as a substitute for** AD_ID when the purpose is advertising/monetization. AdNoise has no advertising purpose at all — it doesn't monetize, doesn't build an ad profile, doesn't send AD_ID to any server or SDK. It reads its own AD_ID locally and displays it back to the user as a UX nudge. Nothing in the quoted text prohibits an app from reading its own AD_ID for a non-advertising, purely informational/user-empowerment purpose; the "violations" contemplated are about *substituting a worse identifier for advertising tracking*, which is the opposite of what AdNoise does. Declaring the `AD_ID` manifest permission is a mechanical requirement (enforced since April 1, 2022) that applies whenever an app calls the Advertising ID API on Android 13+ targets, regardless of purpose — AdNoise must declare it, but declaring it is not itself a policy violation.

### 2.2 Data Safety form — verbatim text on "collection"

Source: [Provide information for Google Play's Data safety section — Play Console Help](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en), accessed 2026-08-19.

> **Data collection**
> "Collect" means transmitting data from your app off a user's device...
>
> **Not in scope for data collection**
> The following use cases do not need to be disclosed as collected:
> - **On-device access/processing:** User data accessed by your app that is only processed locally on the user's device and not sent off device does not need to be disclosed.
> - **End-to-end encryption:** User data that is sent off device, but that is unreadable by you or anyone other than the sender and recipient as a result of end-to-end encryption does not need to be disclosed.

> Device or other IDs — "Identifiers that relate to an individual device, browser or app. For example, an IMEI number, MAC address, Widevine Device ID, Firebase installation ID, or advertising identifier."

**Reasoning:** This is the single most favorable finding for AdNoise's design in the whole policy corpus. Google's Data Safety form defines "collect" specifically as *transmitting off-device*, and explicitly carves out "on-device access/processing... not sent off device" as **not requiring disclosure as collected data**. Since AdNoise reads AD_ID (a "Device or other IDs" category) purely locally and never transmits it anywhere, the plain text of this policy means AdNoise is **not required** to declare AD_ID collection in the Data Safety section at all (though disclosing it anyway, transparently, as a courtesy/best practice, costs nothing and reduces reviewer friction). This directly supports the "read-only, on-device, no transmission" design as a policy-compliant pattern, distinct from apps that read AD_ID *and* send it to a server or ad SDK for targeting — which would need full Data Safety disclosure and would be squarely inside the Advertising ID policy's monetization framing.

### 2.3 AD_ID manifest permission requirement

Confirmed via the Advertising ID policy page above and cross-checked against developer community threads (e.g., [Play Console Community: "Your app targets Android 13 (API 33) or above..."](https://support.google.com/googleplay/android-developer/thread/238257625/your-app-targets-android-13-api-33-or-above-you-must-declare-the-use-of-advertising-id-in-play-co?hl=en), accessed 2026-08-19). Google's own text: *"apps update their target to Android 13 or above will need to declare a Google Play services normal permission in the manifest file... This permission will be enforced starting from April 1, 2022 for all devices."* This is a mechanical manifest/declaration requirement, separate from, and not itself evidence of, an ads-purpose violation.

### 2.4 Section 2 conclusion

The Advertising ID policy's prohibition is purpose-scoped to *advertising* uses of a substitute identifier; it does not prohibit an app from reading its own AD_ID for a non-advertising, user-facing nudge feature. The Data Safety policy's "collect = transmit off-device" definition, plus its explicit "on-device access/processing... does not need to be disclosed" carve-out, means AdNoise's local-only AD_ID read plausibly does not even require a Data Safety disclosure, let alone violate a prohibition. AdNoise must still declare the `com.google.android.gms.permission.AD_ID` manifest permission (a Play-services-level mechanical requirement, not a policy judgment call).

---

## 3. Precedent: decoy/noise ad-traffic apps on or removed from Google Play

### 3.1 A near-identical Android app exists — and deliberately avoids Google Play for this exact feature

**Fauxx** ("Privacy Through Deception" / "Privacy Through Noise"), by developer *digital-grease*, is functionally very close to AdNoise: it "generates diverse, believable synthetic browsing activity in the background," including "synthetic search queries across Google, Bing, DuckDuckGo, and Yahoo," and an explicit "ad profile pollution" module. It is distributed via F-Droid, GitHub Releases, and sideload/Obtainium — **not** via Google Play.

Source: [Fauxx — F-Droid package page](https://f-droid.org/packages/com.fauxx.full/), accessed 2026-08-19:

> "This is the FULL version distributed via F-Droid and GitHub. It includes all modules, including location spoofing and ad profile pollution, **which are not available in the Play Store version due to Google's policies**."

Source: [digital-grease/fauxx README.md, GitHub](https://github.com/digital-grease/fauxx/blob/main/README.md), accessed 2026-08-19 (verbatim):

> "📦 **Where to get it:** Fauxx ships via **F-Droid**, **GitHub Releases**, and sideload / Obtainium. **The Google Play build is no longer maintained or published.** Play is too restrictive for Fauxx's full feature set (it disallows the location-spoofing and ad-profile-pollution modules), and it is moving toward requiring the age-verification API, which a no-account privacy tool has no business integrating. The `play` build flavor stays in the source in case that ever changes... but it carries no quality gates and is no longer built, shipped, or allowed to block a release."

**Important caveat on evidentiary weight:** this is the *maintainer's own characterization* of why they chose not to ship the full feature set to Play — a proactive, self-imposed restriction to avoid anticipated rejection, not a documented Google rejection notice, suspension email, or Play Console policy-violation strike that we could locate. We found no published Play Console rejection message, no Google statement, and no news coverage of an actual Fauxx Play Store takedown. The maintainer appears to have withdrawn/limited the Play build preemptively rather than fight a rejection. This is still meaningful precedent (a real developer building the closest known analog to AdNoise concluded the "ad profile pollution" module specifically was Play-incompatible), but it is **not** proof that Google would definitely reject AdNoise, nor evidence of what specific policy Google would cite.

### 3.2 No other concrete Play Store removal precedent found for this specific category

We searched for "ad profile obfuscation," "confuse ad trackers," "poison your ad profile," "anti-tracking noise generator," "decoy click app removed," and variants. We found:
- No news coverage or Play Console policy-violation notice describing an app removed *specifically* for decoy/noise ad-profile-dilution behavior with no real ad-network interaction.
- Extensive coverage of a *different* category — apps engaging in genuine ad fraud against real ad networks for revenue (e.g., the 2024–2025 "Konfety" and "SlopAds" campaigns: [The Hacker News, "'Konfety' Ad Fraud Uses 250+ Google Play Decoy Apps to Hide Malicious Twins"](https://thehackernews.com/2024/07/konfety-ad-fraud-uses-250-google-play.html), accessed 2026-08-19; [Malwarebytes, "224 malicious apps removed from the Google Play Store after ad fraud campaign discovered," Sept 2025](https://www.malwarebytes.com/blog/news/2025/09/224-malicious-apps-removed-from-the-google-play-store-after-ad-fraud-campaign-discovered), accessed 2026-08-19). These are structurally different: they load hidden WebViews that click on **real advertisers' ads** to fraudulently collect ad revenue — the "decoy app" terminology there refers to a decoy *app icon/identity* hiding malware, not a decoy-traffic privacy feature. This is the fact pattern the Ad Fraud policy (§1.1) is actually written for, and it is the opposite of AdNoise's non-monetized, no-ad-SDK design.
- No currently live, mainstream Play Store app that markets itself as an "ad profile noise/decoy generator" analogous to AdNauseam/TrackMeNot. TrackMeNot itself was never ported to Android/Play. MockTraffic (a generic DNS/HTTPS noise generator) and Fauxx both live outside Play (F-Droid/GitHub only).

**Conclusion:** we found no documented case of Google removing or rejecting an app for this specific "self-directed decoy traffic, no real ad network involved" category — but the absence of a live example on Play, combined with one real developer (Fauxx) explicitly self-restricting this exact feature "due to Google's policies," is itself a soft signal. We report this honestly as an absence of precedent rather than a confirmed rejection case; do not treat it as proof of either safety or danger.

---

## 4. Why AdNauseam has been kept off the Chrome Web Store

### 4.1 The maintainer's own account (primary source)

Source: [AdNauseam — "AdNauseam banned from the Google Web Store"](https://adnauseam.io/free-adnauseam.html), accessed 2026-08-19:

> Google's stated reason: **"An extension should have a single purpose that is clear to users…"**
> The maintainers report Google gave no further elaboration on what multiple purposes it believed AdNauseam possessed, and Google did not respond to subsequent requests for detail. The ban took effect **January 1, 2017**, communicated to the AdNauseam team only indirectly, via users noticing removal — not by direct notice from Google. Google additionally flagged the extension in a way that blocked installation even via Chrome's developer/unpacked mode.

### 4.2 Cross-check via independent reporting

Source: [The Register, "Google nukes ad-blocker AdNauseam, sweeps remains out of Chrome Web Store," Jan 5, 2017](https://www.theregister.com/2017/01/05/adnauseam_expelled_from_chrome_web_store/), accessed 2026-08-19 (verbatim):

> "Google did not respond to a request to explain its decision to disable AdNauseam. It informed the company, **'An extension should have a single purpose that is clear to users...'**"
>
> The same article notes the separate, earlier precedent for Android specifically: "Google in 2013 banned ad blocking for Android apps in the Google Play Store, for violating its prohibition on interfering with the function of other apps. It conducted another purge in early 2016, banning stand-alone ad blocking apps like Adblock Fast and Crystal."

Source: [BleepingComputer, "Google Bans AdNauseam from Chrome, the Ad Blocker That Clicks on All Ads"](https://www.bleepingcomputer.com/news/google/google-bans-adnauseam-from-chrome-the-ad-blocker-that-clicks-on-all-ads/), accessed 2026-08-19 — corroborates the same "single purpose" rationale and January 2017 date, and notes AdNauseam's core mechanic (auto-clicking every blocked ad) is what makes Google's own ad-fraud-style concerns plausible in *that* case, unlike AdNoise which clicks nothing ad-related.

### 4.3 Chrome Web Store's official policy text (cross-reference, current version)

Source: [Chrome for Developers, "Single Purpose" / Chrome Web Store Program Policies](https://developer.chrome.com/docs/webstore/program-policies/policies), accessed 2026-08-19:

> "Chrome requires extensions to have a single purpose... Extensions that violate this policy are not permitted on the Store, and will be removed."

### 4.4 Reasoning — relevance to AdNoise

Two distinct, separable rationales exist in the AdNauseam history, and it's important not to conflate them for AdNoise:

1. **"Single purpose" (2017 Chrome Web Store ban).** This is a Chrome-extension-specific policy concept (does not exist in this form for Play Console apps) and, per Google's own terse statement, was about AdNauseam appearing to serve as both an ad blocker *and* an ad-clicker/tracker-poisoner simultaneously — two purposes in one extension. AdNoise, as a purpose-built standalone app with one function (decoy queries + AD_ID reset nudge, both serving the same "protect your own ad profile" purpose), is less exposed to this specific rationale, and in any case Google Play does not publish an analogous "single purpose" rule for apps (apps commonly bundle multiple related features).
2. **AdNauseam's actual mechanic — auto-clicking every ad it sees — is precisely the fact pattern the Ad Fraud policy (§1.1) targets** ("automatically generates clicks on ads without the user's intention... to fraudulently give click credits"). AdNauseam clicks real ads served by real ad networks on real publisher pages. **AdNoise does not do this at all** — it never renders, sees, or clicks a real ad; its "decoy" behavior is limited to its own outbound search queries to search engines, not interaction with ad placements. This is the most important distinguishing fact between AdNoise and AdNauseam, and it means the strongest and most obviously-applicable reason Google has ever given for action against an AdNauseam-like tool (real ad-network click generation) does not transfer to AdNoise's design as described.
3. Separately and independently, Google Play banned **standalone ad-blocking Android apps** in 2013 for "interfering with the function of other apps" (a different policy concern — interoperability/interference — not applicable to AdNoise, which doesn't block, modify, or interfere with any other app).

---

## Risk Verdict

**Caveat on certainty:** Google Play policy enforcement is substantially manual, discretionary, and precedent-light for novel app categories. Nothing below is a guarantee; it is a reasoned estimate from the plain policy text and the limited precedent found (§3), most of which is a developer's own preemptive self-restriction rather than a documented Google enforcement action against this exact fact pattern.

### (a) Google Play distribution — **MEDIUM risk**

- **Why not LOW:** No policy quoted above literally prohibits AdNoise's mechanics, but (i) the concept sits close enough to "ad fraud"/"invalid traffic" *terminology* that a manual reviewer could flag it on a surface-level read even though the specific "ad network interaction" element the policy requires is absent (§1.1–1.2); (ii) the only real-world analog we could find (Fauxx) chose to withhold its "ad profile pollution" module from Play specifically "due to Google's policies" (§3.1), which is a signal from someone who actually tried to reason through Play compliance for this feature class, even absent a documented rejection; (iii) app review is not purely textual — reviewers can suspend first and require an appeal, and "decoy network traffic to search engines" is an unusual enough pattern that it may draw manual scrutiny or an Ad Fraud/Invalid Traffic policy-violation warning that then has to be appealed and explained.
- **Why not HIGH:** The Ad Fraud, Deceptive Behavior, and Mobile Unwanted Software policies are all textually anchored to *ad network interaction* or *lack of disclosure* — both avoidable by design (no ad SDK integration, ever) and by practice (transparent store listing, in-app disclosure, foreground-service notification while noise-firing is active, and — per §2.4 — declaring but not necessarily even needing to disclose the local-only AD_ID read in Data Safety). The Advertising ID policy's prohibition is purpose-scoped to advertising uses and does not reach a non-transmitted, informational local read (§2.1–2.2). No confirmed Google rejection notice exists for this exact category (§3.2).
- **Mitigations that would lower this to LOW:** an unambiguous store listing and in-app disclosure describing exactly what network requests are made and why; a visible foreground notification while decoy traffic is active; declaring the AD_ID collection in Data Safety even though the "on-device only" carve-out may not strictly require it, as a goodwill/transparency move; avoiding any language in marketing copy that could be read as "manipulating ad networks" (frame it as "protecting your own profile," not "poisoning ad trackers," to avoid inviting an Ad Fraud-policy analogy on a manual review).

### (b) Sideload-only distribution (direct APK / F-Droid) — **LOW risk**

- Google Play Developer Program Policies do not apply to APKs installed outside Google Play; Play Protect scanning is a security/malware check (looking for malware signatures, not business-model policy violations) and this app, having no malicious payload, is not the kind of app Play Protect is designed to flag. F-Droid's own inclusion policies focus on FOSS licensing, reproducible builds, and its own "anti-features" transparency labels (as seen with Fauxx, which F-Droid lists with an "Anti-Features: depends on non-free network services" tag rather than excluding it) — not Google's ad-network-specific rules. The precedent in §3.1 (Fauxx shipping its full feature set, including "ad profile pollution," via F-Droid/GitHub without issue) directly supports LOW risk for this channel. The main residual risk here is reputational/ToS risk with the search engines themselves (e.g., a search provider's own ToS against automated/non-human queries), which is a separate question from Google Play policy and outside this document's scope.

### Summary table

| Distribution channel | Risk | Primary basis |
|---|------|---|
| Google Play | **MEDIUM** | No policy text literally prohibits the mechanic; but proximity to Ad Fraud/Invalid Traffic terminology, discretionary manual review, and the one close real-world analog (Fauxx) self-restricting this exact feature for Play all argue against treating this as low risk. Mitigated substantially by disclosure and by strictly avoiding any ad-SDK/ad-network interaction. |
| Sideload / F-Droid | **LOW** | Google Play Developer Program Policy does not apply outside Play; the closest real precedent (Fauxx) ships this exact feature class via F-Droid/GitHub without issue. |

**Bottom line:** the plain text of Google's Ads/Ad Fraud/Deceptive Behavior/Mobile Unwanted Software/Advertising ID policies, read literally, does not prohibit AdNoise's described behavior — every operative clause is scoped to real ad-network interaction (which AdNoise avoids entirely) or to off-device data transmission (which AdNoise's AD_ID handling avoids entirely). The residual risk on Google Play is about discretionary manual enforcement and unfamiliar-category friction, not a clear textual violation — and the closest real-world precedent found suggests a cautious developer chose to avoid this exact risk on Play rather than test it, which should be weighed as a meaningful but non-dispositive data point in scoping the decision.

---

## Sources consulted (primary)

1. [Ad Fraud — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9969955?hl=en) (accessed 2026-08-19)
2. [Mobile Unwanted Software — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9970222?hl=en) (accessed 2026-08-19)
3. [Deceptive Behavior — Play Console Help](https://support.google.com/googleplay/android-developer/answer/9888077?hl=en) (accessed 2026-08-19)
4. [Advertising ID — Play Console Help](https://support.google.com/googleplay/android-developer/answer/6048248?hl=en) (accessed 2026-08-19)
5. [Provide information for Google Play's Data safety section — Play Console Help](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) (accessed 2026-08-19)
6. [Fauxx — F-Droid package page](https://f-droid.org/packages/com.fauxx.full/) (accessed 2026-08-19)
7. [digital-grease/fauxx — README.md, GitHub](https://github.com/digital-grease/fauxx/blob/main/README.md) (accessed 2026-08-19)
8. [The Hacker News — "'Konfety' Ad Fraud Uses 250+ Google Play Decoy Apps to Hide Malicious Twins"](https://thehackernews.com/2024/07/konfety-ad-fraud-uses-250-google-play.html) (accessed 2026-08-19)
9. [Malwarebytes — "224 malicious apps removed from the Google Play Store after ad fraud campaign discovered"](https://www.malwarebytes.com/blog/news/2025/09/224-malicious-apps-removed-from-the-google-play-store-after-ad-fraud-campaign-discovered) (accessed 2026-08-19)
10. [AdNauseam — "AdNauseam banned from the Google Web Store"](https://adnauseam.io/free-adnauseam.html) (accessed 2026-08-19)
11. [The Register — "Google nukes ad-blocker AdNauseam, sweeps remains out of Chrome Web Store," Jan 5, 2017](https://www.theregister.com/2017/01/05/adnauseam_expelled_from_chrome_web_store/) (published 2017-01-05, accessed 2026-08-19)
12. [BleepingComputer — "Google Bans AdNauseam from Chrome, the Ad Blocker That Clicks on All Ads"](https://www.bleepingcomputer.com/news/google/google-bans-adnauseam-from-chrome-the-ad-blocker-that-clicks-on-all-ads/) (accessed 2026-08-19)
13. [Chrome for Developers — Chrome Web Store Program Policies ("Single Purpose")](https://developer.chrome.com/docs/webstore/program-policies/policies) (accessed 2026-08-19)
