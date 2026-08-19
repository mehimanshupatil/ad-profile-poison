Type: grilling
Status: resolved

## Question

WorkManager's `PeriodicWorkRequest` has a 15-minute minimum interval and fires at a fixed period — it doesn't natively support a randomized 30-90min interval per run. How should the spec's "randomized jitter" actually be implemented?

## Answer

Use a chained `OneTimeWorkRequest`, not a `PeriodicWorkRequest`. Each noise-scheduler run, on completion, enqueues the *next* run with `setInitialDelay(randomMinutesBetween(30, 90), TimeUnit.MINUTES)`. This gives true per-run jitter (each gap independently randomized) rather than a fixed period with an approximated randomness layered on top. The chain is (re-)seeded on app start / boot-completed receiver in case it was ever cleared.
