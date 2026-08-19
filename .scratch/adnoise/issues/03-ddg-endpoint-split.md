Type: grilling
Status: resolved

## Question

DuckDuckGo has two relevant surfaces: `duckduckgo.com/?q=` (real JS-rendered results page) and `html.duckduckgo.com/html/?q=` (lightweight non-JS endpoint meant for simple clients). Which should background OkHttp mode target, versus what the foreground WebView loads?

## Answer

Split by mode: background OkHttp GETs hit `https://html.duckduckgo.com/html/?q=<query>` — it's the endpoint DDG actually shaped for non-JS clients, so a plain GET there is the honest target rather than a plain GET against a JS-heavy page it can't render anyway. Foreground WebView mode loads the real `https://duckduckgo.com/?q=<query>`, since it can execute JS and render the real page, matching what a human would actually see.
