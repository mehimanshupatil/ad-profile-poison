Type: task
Status: open
Blocked by: 08

## Question

Stand up the Gradle project scaffold (Kotlin, single-activity + Compose, minSdk 26, targetSdk latest stable, work-runtime-ktx, Room, play-services-ads-identifier, OkHttp dependencies wired in `build.gradle.kts`) and the WorkManager noise-scheduler class implementing the chained-`OneTimeWorkRequest` jitter from [ticket 01](01-scheduling-jitter-mechanism.md): pick one category from `topics.json`, run 2-3 queries from it, dispatch to background (OkHttp, [ticket 03](03-ddg-endpoint-split.md)'s lite endpoint) or foreground (WebView) per [ticket 05](05-mode-selection-logic.md)'s mode-selection logic — this is the first slice per the original brief ("start with the Gradle scaffold and the WorkManager noise scheduler class first, then build outward").
