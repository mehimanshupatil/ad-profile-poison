Type: grilling
Status: resolved

## Question

Within one foreground WebView noise session running 2-3 queries from a single category, how should the queries play out — one shared WebView doing sequential navigations, or a fresh WebView per query?

## Answer

One WebView instance per noise session, reused across all 2-3 queries: load query 1 → dwell 5-40s with randomized `scrollBy` calls → navigate the same WebView to query 2 → dwell+scroll → etc. Simpler lifecycle (one WebView create/destroy per session, not per query) and closer to how a real person would browse a burst of related searches in one tab.
