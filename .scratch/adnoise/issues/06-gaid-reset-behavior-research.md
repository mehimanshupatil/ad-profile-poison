Type: research
Status: claimed

## Question

On modern Android (12/13/14/15): does `AdvertisingIdClient` still support a repeatable "reset to a new random ID" flow, or did Android 12+ replace it with a one-way "delete ad ID" opt-out? What's the current Settings deep-link Intent to the ad ID screen? Is the `AD_ID` manifest permission required at API 33+? What does `getId()`/`getAdvertisingIdInfo()` return after the user has deleted their ad ID?

Background agent dispatched to write findings to `docs/research/gaid-reset-behavior.md`.
