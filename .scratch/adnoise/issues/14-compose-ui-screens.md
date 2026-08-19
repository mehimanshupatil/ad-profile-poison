Type: task
Status: open
Blocked by: 10, 11, 13

## Question

Build the three Compose screens: Home (on/off toggle, weekly stats, current GAID + days-since-reset), History (Room-backed list, filterable by category), Settings (noise-frequency adjustment, topic-pool viewer/editor for `topics.json`, foreground/background preference toggle from [ticket 05](05-mode-selection-logic.md)). Needs the scheduler, Room layer, and GAID worker in place first since all three screens read their data/state.
