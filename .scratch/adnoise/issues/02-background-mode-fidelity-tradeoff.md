Type: grilling
Status: resolved

## Question

A background OkHttp GET to a search URl, with no JS execution and no persisted browser-session cookies, doesn't influence ad-personalization the way a real browsing session would. Does background mode still serve a real purpose, or does it need rethinking (e.g. a shared cookie jar with the WebView)?

## Answer

Keep background mode as spec'd — it trades signal fidelity for coverage: it's the mode that can run at all while the app is fully closed, so it adds volume/frequency that foreground-only noise generation couldn't reach. No shared CookieJar/CookieManager sync between OkHttp and WebView — that's real added complexity for a benefit (slightly more "real" background hits) that isn't worth it given foreground mode already exists as the higher-fidelity path. Every noise action logs which mode produced it, so the fidelity mix stays visible in History/stats rather than being hidden.
