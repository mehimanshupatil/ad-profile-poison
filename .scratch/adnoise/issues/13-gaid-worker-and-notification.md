Type: task
Status: open
Blocked by: 06, 09

## Question

Implement the weekly WorkManager job reading GAID via `AdvertisingIdClient`, storing it in Room ([ticket 11](11-room-entities-daos.md)'s GAID-history table), diffing against the previous value, and — per whatever [ticket 09](09-gaid-nudge-framing.md) settles on for framing — showing the notification with the correct deep-link intent to the ad-settings screen, requesting `POST_NOTIFICATIONS` at the right moment on API 33+.
