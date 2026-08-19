# AdNoise map

## Destination

A working, sideload-only AdNoise Android app (Kotlin, single-activity + Jetpack Compose) implementing the Noise Scheduler (DuckDuckGo-targeted, background OkHttp + foreground WebView modes) and the GAID Reset Nudge, with Home/History/Settings screens, backed by Room and a bundled `topics.json`. This is an **execution map**: Task tickets produce real scaffold code as they resolve — the map is done when the repo builds and the two core features work end to end, not just when questions are answered.

## Notes

- Domain: Android privacy tooling — a personal ad-profile-noise generator, conceptually related to AdNauseam/TrackMeNot but scoped to search-query decoys + GAID hygiene, not ad-network interaction.
- Every session: consult `/grilling` + `/domain-modeling` for any new open decision. Use `/research` for facts outside this repo (already used twice — see resolved research tickets).
- Standing preference: **Notes override** — this map carries execution, not just decisions. A Task ticket's answer is "the code now exists at path X," not a written spec.
- Standard Android boilerplate (Room schema mechanics, DI/wiring, Compose state hoisting, notification channel setup, package/applicationId naming) does **not** get its own ticket — Task tickets implement it directly against the decisions already on this map.
- Distribution is sideload-only (APK / F-Droid) — no Play Store, no Data Safety form gate. Still worth a one-line AD_ID-usage comment in the manifest as documentation, per the original spec.

## Decisions so far

- [Noise-session scheduling jitter mechanism](issues/01-scheduling-jitter-mechanism.md) — chained `OneTimeWorkRequest` with a random 30–90min `setInitialDelay`, each run schedules the next; not a fixed-period `PeriodicWorkRequest`.
- [Background-mode purpose given low signal fidelity](issues/02-background-mode-fidelity-tradeoff.md) — kept as-is: background trades fidelity for coverage/volume, logged distinctly from foreground so the mix is visible in History/stats.
- [DuckDuckGo endpoint split](issues/03-ddg-endpoint-split.md) — background OkHttp hits `html.duckduckgo.com/html/?q=`; foreground WebView loads the real `duckduckgo.com/?q=`.
- [WebView multi-query session flow](issues/04-webview-query-flow.md) — one WebView instance per noise session, sequential navigations for each of the 2-3 queries, each with its own dwell+scroll cycle.
- [Foreground/background mode selection logic](issues/05-mode-selection-logic.md) — app-open state always wins to WebView regardless of the settings preference; the preference only governs scheduled triggers while backgrounded.
- [GAID reset behavior on modern Android](issues/06-gaid-reset-behavior-research.md) — research ticket, in progress (background agent dispatched).
- [Play Store policy risk for decoy-traffic apps](issues/07-play-store-policy-risk-research.md) — research ticket, in progress (background agent dispatched); distribution is already locked sideload-only, so this now mainly informs the Out-of-scope reasoning and the AD_ID manifest comment.

## Not yet specified

- Exact WorkManager network/battery constraints for the chained noise-session work (e.g. require `NetworkType.CONNECTED`?) — small, will likely just get decided inline in the scaffold Task ticket rather than needing its own ticket.
- Android 13+ `POST_NOTIFICATIONS` runtime-permission request timing/UX (ask at first launch vs. right before the first GAID nudge) — minor UX call, probably folds into the GAID worker Task ticket.
- App icon/branding, exact package/applicationId string — trivial, deferred to whichever Task ticket first touches the manifest.
- Whether the GAID nudge's *language* needs to change from "reset" to "delete/re-enable" — depends entirely on the still-running GAID research ticket; see [GAID nudge notification framing](issues/09-gaid-nudge-framing.md), which is blocked on it rather than fog, since the question is already sharp.

## Out of scope

- **AdNauseam-style ad-click poisoning / real-ad interaction.** Ruled out during destination-setting, not ticketed. Reason: on Android, "clicking" ads embedded in other apps has no browser-extension-shaped equivalent — it requires either an Accessibility Service (Google polices synthetic cross-app input aggressively, and Play-account risk aside, sideloading doesn't remove the underlying harm) or root (already excluded by the brief). More importantly, unlike search-query noise (which only touches the user's own device and own requests), clicking real ads drains real money from real advertisers and breaches real ad-network ToS regardless of distribution channel — a different order of harm than self-directed profile noise, and outside this app's brief.
