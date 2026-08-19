# How AdNauseam Actually Detects and "Clicks" Ads — Source-Level Mechanism and the Extension-Only Portability Question

**Date:** 2026-08-19

**Repo state:** [dhowe/AdNauseam](https://github.com/dhowe/AdNauseam), `master` branch, commit `ed23453d15384e2945efa3dd7094f0301dc03d4b` (2026-08-05T16:35:49Z), fetched 2026-08-19 via `raw.githubusercontent.com` and the GitHub REST API (`gh api`, authenticated).

## Executive summary

AdNauseam's ad-detection pipeline and its "click" mechanism are two separate systems, and neither works the way the popular one-line description ("silently simulates clicks on every blocked ad") implies at face value. **Detection** happens per-frame, inside a content script that AdNauseam injects into *every single frame of every page* — including cross-origin third-party ad iframes — because the extension's manifest declares `"content_scripts"` with `"matches": ["http://*/*","https://*/*"]`, `"all_frames": true`, and `"match_about_blank": true` (verified verbatim in `manifest.json`, root of the repo). Inside each frame, that script (`src/js/contentscript.js`) correlates DOM elements (`img`, `iframe`, `object`, `embed`, `audio`, `video`) against uBlock Origin's own compiled EasyList/EasyPrivacy network-filter match results (via a `getCollapsibleBlockedRequests` message to the background) and against cosmetic (element-hiding) filter selectors, then hands matched nodes to `vAPI.adCheck()`, which is implemented by `src/js/adn/parser.js` and `src/js/adn/textads.js` — per-ad-network heuristic scrapers (Google/DoubleClick, Bing, YouTube, generic image/text patterns) that read `href`/`onclick`/`data-*` attributes already present in that frame's own DOM to recover a click-through target URL, with no click ever performed to discover it. The **"click"**, contrary to the common narrative, is not a synthetic `MouseEvent`/`element.click()` dispatched on the ad and does not open a background browser tab: the discovered ad object (including its target URL) is sent up through the extension's internal messaging bus (`vAPI.messaging.send('adnauseam', {what:'registerAd', ad})`) to the background page, where `src/js/adn/core.js`'s `visitAd()` function calls `sendXhr()` — a plain credentialed `XMLHttpRequest` **GET** request issued from the extension's privileged background context, with the two DOM-click alternatives (`openAdInNewTab`, `popUnderAd`) present only as dead, commented-out code. The MV3 rewrite (`platform/mv3/extension/js/adn/offscreen-visitor.js`) does the identical thing in an `offscreen` document, with the code comment stating outright: "Uses XMLHttpRequest with credentials in a real DOM context to simulate ad clicks. This is the MV3 equivalent of the MV2 background-page XHR approach." The project's own FAQ confirms this design choice directly: "AdNauseam 'clicks' Ads by issuing an HTTP request to the URL to which they lead... without opening any additional windows or pages on your computer." Because there is never a real click event or a real navigation, AdNauseam has no "navigation-handling" logic to speak of — the design sidesteps that problem entirely by substituting an out-of-band HTTP fetch for a click, rather than performing a click and then suppressing its side effects. **For portability:** the click-emulation half (fire a credentialed GET to a known URL) requires no browser-extension privilege and has straightforward Android equivalents. The ad-*identification* half is the part that is extension-privileged: reading `href`/`onclick`/`data-*` attributes out of a cross-origin ad iframe's own DOM depends on `all_frames: true` content-script injection, a capability that is exempt from the Same-Origin Policy specifically because the browser's extension platform grants it that exemption — Android's `WebView.evaluateJavascript()` is documented only to run "in the context of the currently displayed page," and no public WebView API was found (in this research) that lets a hosting app inject script directly into an arbitrary cross-origin sub-frame the way an extension manifest can. So AdNauseam's mechanism is only *partly* portable to a plain WebView app: the fetch-a-URL step transfers cleanly; the read-the-ad's-own-cross-origin-DOM step does not have a documented WebView equivalent.

---

## 1. Ad Detection Mechanism — How AdNauseam Decides a DOM Element Is an Ad

**Direct answer:** AdNauseam does not maintain its own independent list of "what is an ad" — it piggybacks on uBlock Origin's core filter-matching engine (EasyList/EasyPrivacy-compiled network and cosmetic filters), asking the background page which resource URLs on the page were actually blocked/hidden, then runs its own per-ad-network heuristic DOM parsers only on the nodes that matched. This entire pipeline (survey → correlate → parse) runs independently inside every single frame of the page, including cross-origin third-party iframes, because it is implemented as a content script.

- [`src/js/contentscript.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/contentscript.js) (lines ~668–823, `vAPI.domCollapser` block) — accessed via `raw.githubusercontent.com` + local grep. This is uBO's own resource-collapsing logic: for every `img`/`iframe`/`object`/`embed`/`audio`/`video` element found via `add()`/`addIFrames()`, its resolved `src` is queued in `toFilter` and sent to the background:
  ```js
  const send = function() {
      processTimer = undefined;
      toCollapse.set(requestIdGenerator, toProcess);
      messaging.send('contentscript', {
          what: 'getCollapsibleBlockedRequests',
          id: requestIdGenerator,
          frameURL: window.location.href,
          resources: toFilter,
          hash: cachedBlockedSetHash,
      }).then(response => { onProcessed(response); });
      ...
  };
  ```
  The background's response contains `response.blockedResources`, a set of `"<type> <url>"` strings drawn from uBO's static network-filtering engine (the actual EasyList/EasyPrivacy match results) — `onProcessed()` checks each queued element's `src` against that set (`cachedBlockedSet.has(tagToTypeMap[tag] + ' ' + src)`) before treating the element as blocked/collapsible.
- [`src/js/contentscript.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/contentscript.js) (lines ~1117–1159, `processSurveyResults`) — AdNauseam's own addition on top of the above: after uBO's cosmetic-filtering survey returns which CSS selectors match hide/element-hiding filter rules for this frame, AdNauseam concatenates them and re-queries the DOM directly:
  ```js
  // Adn
  let nodes;
  if (allSelectors != "") {
    nodes = document.querySelectorAll(allSelectors);
    for ( const node of nodes ) {
        vAPI.adCheck && vAPI.adCheck(node);
    }
  }
  // end of Adn
  ```
  and separately, in the DOM-mutation handler (`onDOMChanged`, lines ~913–943), whenever an already-processed container's contents change:
  ```js
  ancestor.removeAttribute('process-adn');
  vAPI.adCheck && vAPI.adCheck(ancestor);
  ```
  Both call sites feed matched DOM elements into AdNauseam's own classifier, `vAPI.adCheck`.
- [`src/js/adn/parser.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/parser.js) (lines 22–35) — defines the classifier entry point itself:
  ```js
  (function () {
    'use strict';
    if (typeof vAPI !== 'object') return; // injection failed
    if (typeof vAPI.adCheck === 'function') return;
    vAPI.adCheck = function (elem) {
      if (typeof vAPI.adParser === 'undefined') {
        vAPI.adParser = createParser();
      }
      elem && vAPI.adParser.process(elem);
    }
  ```
  `createParser()` (same file) implements per-network heuristic detectors — e.g. `findGoogleResponsiveDisplayAd`, `findYoutubeTextAd`, generic `findImageAds`/`findVideoAds` against a long list of image-lazy-load selectors (`imgSelectors`, lines 22–43) — each of which inspects the *already-blocked* element's local subtree/attributes to build an ad record.
- [`src/js/adn/textads.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/textads.js) (lines 22–60) — a sibling, search-engine-specific parser (`vAPI.textAdParser`), e.g. `bingText()` scrapes Bing's own SERP markup (`div.sb_add`, `div.b_attribution cite`, `div.b_caption p`) to build ad records for text ads that never trigger a blocked-resource event at all (they are same-origin markup, not a blocked sub-resource).
- [`manifest.json`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/manifest.json) (repo root) — confirms `parser.js` and `textads.js` are loaded as content scripts alongside `contentscript.js` in the very first `content_scripts` entry (quoted in full in §2 below), i.e. the detection code described above runs in *every* frame the manifest matches, not just the top frame.

**Reasoning:** Detection is a two-stage correlation, not a single self-contained algorithm: stage 1 asks "did uBO's own filter-matching engine actually block or cosmetically hide this element?" (leveraging the full EasyList/EasyPrivacy ruleset uBO already maintains), and only for elements that pass that gate does stage 2 run AdNauseam's own network-specific DOM/regex heuristics to extract a human-readable ad (image, title, text) and a click-through URL. Both stages run per-frame — a direct consequence of `all_frames: true` — which is what lets AdNauseam parse ad creative markup that lives *inside* a third-party ad network's own cross-origin iframe (e.g., a DoubleClick or Google-syndicated iframe), something ordinary in-page JavaScript on the publisher's own page cannot do, because that would violate the Same-Origin Policy.

---

## 2. Click Dispatch Mechanism — What Actually Happens to "Click" an Ad

**Direct answer:** There is no synthetic mouse click on the ad element in AdNauseam's actual visit path, and no background browser tab is opened. The "click" is a credentialed `XMLHttpRequest` GET request to the ad's previously-extracted target URL, fired from a privileged extension context (the background page in MV2, an `offscreen` document in MV3) — never inside the visible tab, never touching the ad's DOM. This is stated explicitly in the MV3 source comments and in the project's own FAQ, and is directly visible in the MV2 code, where the two DOM/tab-based alternatives exist only as commented-out dead code.

Manifest `content_scripts` block (verbatim, from [`manifest.json`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/manifest.json), repo root — this is the current, live, canonical manifest referencing AdNauseam's own `js/adn/*` files, as distinct from the older/legacy `platform/chromium/manifest.json` which does not reference them):

```json
"content_scripts": [
    {
      "matches": [
        "http://*/*",
        "https://*/*"
      ],
      "js": [
        "js/vapi.js",
        "js/vapi-client.js",
        "js/adn/textads.js",
        "js/adn/parser.js",
        "js/contentscript.js"
      ],
      "run_at": "document_start",
      "all_frames": true,
      "match_about_blank": true
    },
    ...
],
"permissions": [
    "alarms",
    "contextMenus",
    "privacy",
    "storage",
    "tabs",
    "unlimitedStorage",
    "webNavigation",
    "webRequest",
    "webRequestBlocking",
    "<all_urls>",
    "management"
]
```

- [`manifest.json`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/manifest.json) — accessed via `raw.githubusercontent.com` + `curl`/`gh api contents`. Confirms `"all_frames": true` and `"match_about_blank": true` on the entry that loads AdNauseam's own detection code (`js/adn/textads.js`, `js/adn/parser.js`) into `http(s)://*/*` — i.e., every HTTP(S) frame on every page, cross-origin or not — plus the `<all_urls>`, `webRequest`, `webRequestBlocking`, and `tabs` host/API permissions.
- [`src/js/adn/core.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/core.js) (lines 623–665, `visitAd`) — the MV2 background-page dispatcher:
  ```js
  const visitAd = function (ad) {
    ...
    ad.attempts++;
    ad.attemptedTs = now;
    if (!validateTarget(ad)) return deleteAd(ad);
    return sendXhr(ad);
    // return openAdInNewTab(ad);
    // return popUnderAd(ad)
  };
  ```
  `openAdInNewTab` and `popUnderAd` — the two paths that *would* involve an actual tab or DOM click — are present only as comments; neither function is defined anywhere else in the fetched source tree (confirmed by grep across all fetched `js/adn/*` files: zero definitions found).
- [`src/js/adn/core.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/core.js) (lines 667–689, `sendXhr`) — the actual "click":
  ```js
  const sendXhr = function (ad) {
    const target = ad.parsedTargetUrl || ad.targetUrl;
    log('[TRYING] ' + adinfo(ad), ad.targetUrl);
    xhr = new XMLHttpRequest();
    try {
      xhr.open('get', target, true);
      xhr.withCredentials = true;
      xhr.delegate = ad;
      xhr.timeout = visitTimeout;
      xhr.onload = onVisitResponse;
      xhr.onerror = onVisitError;
      xhr.ontimeout = onVisitError;
      xhr.responseType = '';
      xhr.send();
    } catch (e) {
      onVisitError.call(xhr, e);
    }
  }
  ```
- [`src/js/adn/parser.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/parser.js) (lines 1011–1019, `notifyAddon`) — how a discovered ad crosses from content-script (per-frame) context into the background:
  ```js
  const notifyAddon = function (ad) {
    vAPI.messaging.send('adnauseam', {
      what: 'registerAd',
      ad: ad
    });
    return true;
  };
  ```
  and [`src/js/adn/core.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/core.js) (line 1742, `exports.registerAd`) receives it in the background and eventually queues it for `visitAd`. This messaging channel is the extension's own privileged runtime-messaging bus (`vAPI.messaging`/`chrome.runtime`), which is how per-frame content-script instances — including ones running inside cross-origin ad iframes — report their findings back to a single background page; it is not a `postMessage` call a normal web page script could intercept or forge.
- [`platform/mv3/extension/js/adn/offscreen-visitor.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/mv3/extension/js/adn/offscreen-visitor.js) (lines 1–14, 30–45) — the MV3 rewrite, with its intent stated directly in the file's own header comment:
  ```js
  /*******************************************************************************
      AdNauseam MV3 - Offscreen document for ad visits

      Uses XMLHttpRequest with credentials in a real DOM context to simulate
      ad clicks. This is the MV3 equivalent of the MV2 background-page XHR
      approach.
      ...
  *******************************************************************************/
  ...
  const xhr = new XMLHttpRequest();
  try {
    xhr.open('GET', target, true);
    xhr.withCredentials = true;
    xhr.timeout = visitTimeout;
    xhr.responseType = '';
    ...
    xhr.send();
  ```
- [`platform/mv3/extension/js/adn/visitor.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/mv3/extension/js/adn/visitor.js) (lines 27–52) — shows *why* MV3 needs an `offscreen` document at all instead of a plain background `fetch()`: `chrome.offscreen.createDocument({ url: '/offscreen.html', reasons: ['DOM_SCRAPING'], justification: 'AdNauseam needs a DOM context to visit ad URLs with credentials' })`. AdNauseam relies on a real (if invisible) DOM/`XMLHttpRequest` context specifically to get the browser's normal cookie-jar/credential behavior on the request, which a bare service-worker `fetch()` would not identically replicate.
- [AdNauseam Wiki — FAQ](https://github.com/dhowe/AdNauseam/wiki/FAQ), "How does AdNauseam 'Click Ads'?" — accessed via WebFetch, 2026-08-19 (author-maintained documentation, quoted verbatim): *"AdNauseam 'clicks' Ads by issuing an HTTP request to the URL to which they lead. In current versions this is done via an XMLHttpRequest (or AJAX request) issued in a background process... This lightweight request signals a 'click' on the server... without opening any additional windows or pages on your computer... Further it allows AdNauseam to safely receive and discard the resulting response data, rather than executing it in the browser."* This is the maintainers' own plain-language confirmation of exactly what the source code shows.
- A genuine `dispatchEvent`/synthetic-click call *does* exist in the codebase, but it is not the ad-visit mechanism: [`src/js/adn/parser.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/parser.js) (lines 924–930), inside `findGoogleResponsiveDisplayAd`, fires a synthetic `mousedown` on an image element purely as a DOM-scraping trick to try to surface a target URL that has no `href` attribute at all:
  ```js
  const clickableElement = img;
  // if no href, fake click event
  if (document.createEvent) {
    const ev = document.createEvent('HTMLEvents');
    ev.initEvent('mousedown', true, false);
    clickableElement.dispatchEvent(ev);
  }
  ```
  This runs during *detection* (inside `createParser()`), entirely separately from the *visit* code path in `core.js`/`offscreen-visitor.js`, and its purpose is target-URL discovery, not the "click" that registers with the ad network.

**Reasoning:** The manifest's `all_frames: true` + `<all_urls>`/`http(s)://*/*` combination is what makes detection possible inside a cross-origin ad iframe in the first place — this is a browser-extension-platform privilege, not something ordinary page JavaScript (or, by extension, code injected by a hosting app into only the top document) can do, because it deliberately bypasses the Same-Origin Policy that would otherwise wall off the ad network's own iframe content from the publisher page. But the actual "click" step downstream of that detection is, by the maintainers' own explicit design choice, *not* a DOM operation at all — it is a plain HTTP GET issued from a privileged, invisible extension context, chosen specifically so that no window/tab/navigation is created and no third-party JavaScript from the ad's landing page ever executes.

---

## 3. Navigation Handling — What Happens After the "Click"

**Direct answer:** There is no navigation to handle, because no navigation is ever triggered. AdNauseam does not call `chrome.tabs.create()`, does not call `preventDefault()`/`stopPropagation()` on a click event, and does not otherwise intercept or redirect a real browser navigation — because its visit mechanism (§2) is a background/offscreen `XMLHttpRequest`, which by construction never causes the browser to navigate anywhere, open any tab, or execute any of the response HTML/JS.

- [`src/js/adn/core.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/core.js) (lines 566–608, `onVisitResponse`) — the XHR's `onload` handler parses only the `<title>` tag out of `xhr.responseText` via a regex (`/<title[^>]*>([^<]+)<\/title>/i`) for display purposes in the vault UI; the response body is otherwise discarded, never rendered, never given a document context, never navigated to.
- [`platform/mv3/extension/js/adn/offscreen-visitor.js`](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/mv3/extension/js/adn/offscreen-visitor.js) (lines 30–45) — comment explicitly calling out that normal navigation-only headers cannot even be set: *"Note: Referer, Upgrade-Insecure-Requests, etc. are forbidden headers and cannot be set here — the browser ignores them. Setting a real Referer requires a DNR modifyHeaders rule..."* — i.e., the maintainers are aware this XHR does not behave identically to a real navigation and have documented that gap in the code itself rather than trying to simulate a full navigation.
- [AdNauseam Wiki — FAQ](https://github.com/dhowe/AdNauseam/wiki/FAQ) — accessed via WebFetch, 2026-08-19: *"...without opening any additional windows or pages on your computer."* This is the maintainers stating outright that no tab/window management step exists, consistent with the absence of any `chrome.tabs.create` call in the visit path (confirmed by grep across all fetched `js/adn/*.js` files — the only `tabs`-related call found, `vAPI.tabs.getCurrent()` in `core.js` line 509, is used solely to animate the *existing, currently active* toolbar icon after a successful visit, not to open a new tab).
- `openAdInNewTab` / `popUnderAd` (§2) — the two commented-out alternatives in `core.js` line 663–664 are the closest evidence in the source tree that a tab-based approach was *considered* at some point, but grep across all fetched files found no definition for either function anywhere in the current tree — they are inert placeholders, not a live or fallback code path.

**Reasoning:** "Navigation handling" as a distinct engineering problem (suppress or redirect the side effects of a real click) simply does not exist in AdNauseam's shipped design, because the design was built from the outset to avoid triggering a real navigation at all. This is a deliberate architectural choice, not an oversight — the FAQ frames it as a feature ("without opening any additional windows or pages"), and the response-handling code in `core.js`/`offscreen-visitor.js` is written specifically to *not* execute or render the fetched page.

---

## 4. Design Philosophy / Documentation (author-owned sources — distinguished from source-code findings above)

**Direct answer:** The project's own framing, consistently repeated across its README, the standalone `adnauseam.io` site, and its wiki FAQ, describes the mechanism at a conceptual level ("silently simulate clicks," "quietly clicks on every blocked ad") without technical detail in the marketing-facing pages, but the wiki FAQ — also maintainer-authored — is explicit and matches the source code exactly.

- [README.md](https://raw.githubusercontent.com/dhowe/AdNauseam/master/README.md), repo root — accessed via `raw.githubusercontent.com`, 2026-08-19. Verbatim: *"AdNauseam works like an ad-blocker (it is built atop uBlock Origin) to silently simulate clicks on each blocked ad, confusing trackers as to one's real interests."* It also cites Howe & Nissenbaum's own prior work as the philosophical precedent: *"the software thus represents a similar approach to that of [TrackMeNot](https://rednoise.org/daniel/res/pdfs/trackmenot2009.pdf), relocating power in the hands of individual users, rather than vast commercial entities."* (Note: the fetched `master` README currently contains an unresolved git merge-conflict marker, `<<<<<<< HEAD` / `=======`, around this passage — the quoted text is from the `HEAD` side of that conflict, which is the currently-rendered production description on the repo's own front page.)
- [adnauseam.io](https://adnauseam.io) — accessed via WebFetch, 2026-08-19 (the developers' own dedicated project site). Verbatim: *"Built atop uBlock Origin, AdNauseam quietly clicks on every blocked ad, registering a visit on ad networks' databases,"* and *"AdNauseam works to complete the cycle by automating ad clicks universally and blindly on behalf its users."* This framing is consistent with, but less technically specific than, the wiki FAQ and source code in §§1–3.
- [AdNauseam Wiki — FAQ](https://github.com/dhowe/AdNauseam/wiki/FAQ) — accessed via WebFetch, 2026-08-19. This page is the one piece of author-owned documentation that states the mechanism at the same level of specificity as the source code (quoted in full in §2): HTTP request via `XMLHttpRequest`/AJAX from a background process, no window/tab opened, response discarded rather than executed. It also directly acknowledges AdNauseam's own detectability: *"Various parties may be able to detect AdNauseam, including websites (with Ads) that you visit, advertisers, and Ad-networks."*
- [TrackMeNot (2009 paper), rednoise.org](https://rednoise.org/daniel/res/pdfs/trackmenot2009.pdf) — linked directly from the README as the philosophical precedent for AdNauseam's "obfuscation instead of pure blocking" strategy; not independently re-verified in full here (out of scope — this research is about AdNauseam's mechanism, not TrackMeNot's), but the link itself is a primary, author-endorsed pointer to the design lineage.

**Reasoning:** All three author-owned sources agree with each other and with the source code on the mechanism's *outcome* (no visible browser disruption, an HTTP-level signal sent to the ad network) — the README and adnauseam.io pages are pitched at a general audience and use the word "click" loosely/metaphorically, while the wiki FAQ is the one place the maintainers spell out, in plain English, that this is literally an HTTP request rather than a UI-level click — which is exactly what §§1–3 verified independently in the source.

---

## 5. Answer to the Portability Question

Based strictly on the facts established in §§1–4, the mechanism splits cleanly into two halves with very different portability characteristics for a plain Android WebView app (i.e., an app with no browser-extension privileges, no `webRequest`/`webRequestBlocking`, and no manifest-level content-script injection API):

**The "click" half (§2–§3) is generic HTTP and is portable.** AdNauseam's actual visit step is a same-process, credentialed `XMLHttpRequest` GET to a known URL, issued from a hidden/background execution context, with the response body parsed only for a `<title>` and otherwise discarded — never rendered, never navigated to, never given a script-execution context. Nothing about this step depends on any browser-extension-only API: `chrome.tabs`, `chrome.webRequest`, and `chrome.offscreen` appear only as the *plumbing* AdNauseam uses to route a discovered URL into a background/offscreen context and get a normal cookie jar — not as something the HTTP GET itself structurally requires. An Android app can issue an equivalent credentialed GET request to a discovered URL using ordinary, fully-documented platform facilities (e.g., an HTTP client sharing a cookie store with `android.webkit.CookieManager`, or a hidden `WebView`/`loadUrl` whose response is never surfaced to the user) without needing any extension-equivalent privilege. This part of AdNauseam's design has no browser-extension-only dependency.

**The "detection" half (§1) is the part that rests on an extension-only capability, specifically for ads whose markup lives inside a cross-origin iframe.** AdNauseam's parser code (`parser.js`, `textads.js`) reads `href`/`onclick`/`data-*` attributes and local DOM structure *from inside whatever frame the ad's own markup is in* — and it can do this inside a third-party, cross-origin ad iframe (e.g., a syndicated DoubleClick/Google ad frame) specifically because the manifest declares `content_scripts` with `"all_frames": true` and `"matches": ["http://*/*","https://*/*"]` (quoted in full in §2). Browser extensions are a deliberate, platform-level exception to the Same-Origin Policy: the browser itself injects an isolated-world script into every frame the manifest matches, cross-origin or not, as a matter of extension-platform privilege — this is not something a web page's own JavaScript, or JavaScript injected into only the top document by a hosting app, can do to reach into a *different* origin's iframe.
  - Android's `WebView.evaluateJavascript()` is documented (per `developer.android.com/reference/android/webkit/WebView`, accessed 2026-08-19 via direct HTML fetch) to "asynchronously evaluate JavaScript in the context of the currently displayed page" — no parameter or mode is documented for targeting a specific sub-frame, and no public API was found in this research that lets a hosting Android app inject script into an arbitrary cross-origin iframe loaded inside its own `WebView` the way an extension's `all_frames: true` content script can. If the ad's target URL or creative metadata is only readable from inside that cross-origin iframe's own DOM, a plain WebView app has no documented equivalent capability to reach it from outside that frame.
  - Separately, `WebViewClient.shouldInterceptRequest()` (per `developer.android.com/reference/android/webkit/WebViewClient`, accessed 2026-08-19) *is* a documented, official mechanism for observing/intercepting individual resource loads made by the WebView, and `WebResourceRequest.isForMainFrame()` (per `developer.android.com/reference/android/webkit/WebResourceRequest`, accessed 2026-08-19: "Gets whether the request was made in order to fetch the main frame's document") implies that this callback is invoked for both main-frame and non-main-frame (i.e., iframe-originated) requests within a single WebView instance. This means the *network-level* half of AdNauseam's detection stage (correlating a resource URL against a block-list, the uBO-filter-matching part of §1) has a documented, closer WebView analog than the *DOM-reading* half does — but observing that a sub-frame's resource URL matched a filter is not the same capability as reading that sub-frame's own `href`/`onclick`/`data-*` attributes to recover a click-through target, which is what AdNauseam's parser actually does once an element is flagged.

**Net statement:** AdNauseam's mechanism, as verified against its own source, is not a single monolithic "extension-only trick" — it is two loosely-coupled stages, and only one of them (reading ad markup out of a cross-origin iframe's own DOM) depends on a capability specific to the browser-extension platform (`all_frames: true` content-script injection, exempt from the Same-Origin Policy). The other stage (firing a credentialed HTTP GET to a discovered URL from a background context, with the response discarded) is generic and has straightforward Android/WebView equivalents. Whether a WebView-based clone can reach full fidelity therefore depends on how much of the ad ecosystem it targets actually keeps the click-through URL or ad metadata reachable from the top frame or a same-origin frame versus buried only inside a genuinely cross-origin ad iframe — a question this research did not attempt to answer, since it would require auditing specific ad networks' current markup rather than AdNauseam's own source.

---

## Sources

1. [dhowe/AdNauseam — repository](https://github.com/dhowe/AdNauseam), commit `ed23453d15384e2945efa3dd7094f0301dc03d4b` (2026-08-05), tree listing obtained via `gh api repos/dhowe/AdNauseam/git/trees/master?recursive=1` — used to enumerate all `js/adn/*` source paths and locate the current top-level `manifest.json`.
2. [manifest.json (repo root)](https://raw.githubusercontent.com/dhowe/AdNauseam/master/manifest.json) — fetched via `gh api repos/dhowe/AdNauseam/contents/manifest.json` (base64-decoded). Verified the live `content_scripts` block (`all_frames: true`, `match_about_blank: true`, `matches: ["http://*/*","https://*/*"]`, loading `js/adn/textads.js` and `js/adn/parser.js`) and the `permissions` array (`webRequest`, `webRequestBlocking`, `tabs`, `<all_urls>`, etc.).
3. [platform/chromium/manifest.json](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/chromium/manifest.json) — fetched via `curl`. Cross-checked as an older/parallel manifest variant; not used as the primary quote because it does not reference AdNauseam's own `js/adn/*` files (superseded by the root `manifest.json` for citation purposes).
4. [src/js/adn/parser.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/parser.js) — fetched via `curl`. Source of `vAPI.adCheck`, `createParser()`, per-network ad detectors (`findGoogleResponsiveDisplayAd`, `findYoutubeTextAd`, etc.), `getTargetUrl`/`getTargetUrlFromClickable` (target-URL extraction from `href`/`onclick`/`data-*` attributes), and `notifyAddon` (`vAPI.messaging.send('adnauseam', {what:'registerAd', ad})`).
5. [src/js/adn/textads.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/textads.js) — fetched via `curl`. Source of `vAPI.textAdParser` and per-search-engine text-ad scrapers (e.g. `bingText`).
6. [src/js/contentscript.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/contentscript.js) — fetched via `curl`. Source of the `vAPI.domCollapser` block (`getCollapsibleBlockedRequests` messaging, correlating element `src` against uBO's blocked-resource set), `domWatcherInterface.onDOMChanged`/`onDOMCreated` (calling `vAPI.adCheck`), and `processSurveyResults` (querying cosmetic-filter-matched selectors and feeding matched nodes to `vAPI.adCheck`).
7. [src/js/adn/core.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/core.js) — fetched via `curl`. Source of `visitAd`, `sendXhr` (the actual credentialed `XMLHttpRequest` visit), `onVisitResponse`/`onVisitError`, and `exports.registerAd` (background-side handler for ads reported by content scripts).
8. [src/js/adn/dnt.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/dnt.js) — fetched via `curl`. Reviewed for Do-Not-Track-based visit-suppression logic (`mustNotVisit`); referenced but not separately detailed above as out of scope for the click/navigation/detection questions.
9. [src/js/adn/adn-utils.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/src/js/adn/adn-utils.js) — fetched via `curl`. Reviewed as a general utility module used by the above files.
10. [platform/mv3/extension/js/adn/visitor.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/mv3/extension/js/adn/visitor.js) — fetched via `curl`. Source of the MV3 visit-queue manager and its `chrome.offscreen.createDocument({reasons:['DOM_SCRAPING'], justification:'AdNauseam needs a DOM context to visit ad URLs with credentials'})` call.
11. [platform/mv3/extension/js/adn/offscreen-visitor.js](https://raw.githubusercontent.com/dhowe/AdNauseam/master/platform/mv3/extension/js/adn/offscreen-visitor.js) — fetched via `curl`. Source of the MV3 credentialed `XMLHttpRequest` GET and its explicit header comment: *"Uses XMLHttpRequest with credentials in a real DOM context to simulate ad clicks. This is the MV3 equivalent of the MV2 background-page XHR approach."*
12. [README.md (repo root)](https://raw.githubusercontent.com/dhowe/AdNauseam/master/README.md) — fetched via `curl`. Source of the "silently simulate clicks on each blocked ad" description and the TrackMeNot lineage reference.
13. [adnauseam.io](https://adnauseam.io) — accessed via WebFetch, 2026-08-19. The developers' own project site; source of "quietly clicks on every blocked ad, registering a visit on ad networks' databases."
14. [AdNauseam Wiki — FAQ](https://github.com/dhowe/AdNauseam/wiki/FAQ) — accessed via WebFetch, 2026-08-19. Source of the maintainers' explicit technical description of the click mechanism ("issuing an HTTP request... via an XMLHttpRequest... without opening any additional windows or pages"), performance claims, and the AdNauseam-detectability answer.
15. [AdNauseam Wiki — home page](https://github.com/dhowe/AdNauseam/wiki) — accessed via WebFetch, 2026-08-19. Used to enumerate available wiki pages and confirm the FAQ page's existence and title.
16. [TrackMeNot (2009 paper) — rednoise.org](https://rednoise.org/daniel/res/pdfs/trackmenot2009.pdf) — linked from README.md as the philosophical precedent; not independently re-verified in this research (out of scope).
17. [android.webkit.WebView — Android Developers reference](https://developer.android.com/reference/android/webkit/WebView) — accessed via direct HTML fetch (`curl`) + local parsing, 2026-08-19. Source of the `evaluateJavascript()` description: "Asynchronously evaluates JavaScript in the context of the currently displayed page."
18. [android.webkit.WebViewClient — Android Developers reference](https://developer.android.com/reference/android/webkit/WebViewClient) — accessed via direct HTML fetch (`curl`) + local parsing, 2026-08-19. Source of the `shouldInterceptRequest()` description (resource-request interception semantics).
19. [android.webkit.WebResourceRequest — Android Developers reference](https://developer.android.com/reference/android/webkit/WebResourceRequest) — accessed via direct HTML fetch (`curl`) + local parsing, 2026-08-19. Source of `isForMainFrame()`: "Gets whether the request was made in order to fetch the main frame's document" — used as indirect evidence that `shouldInterceptRequest` fires for both main-frame and non-main-frame (iframe) resource requests.

## Open questions / caveats

- **The README's provenance is slightly irregular:** the fetched `master` copy of `README.md` contains a literal, unresolved git merge-conflict marker (`<<<<<<< HEAD` / `=======`) around the descriptive paragraph quoted in §4. The quoted text is from the `HEAD` side, which renders as the live description on the repo's GitHub page, but this indicates the file itself is not in a fully clean state on `master` as of the fetch date.
- **`platform/chromium/manifest.json` and the root `manifest.json` disagree** on version number, extension `name` (`"uBlock Origin"` vs. `"AdNauseam"`), and which `js/adn/*` files are loaded as content scripts — the root manifest is clearly the current/live one for AdNauseam-specific behavior (it is the only one referencing `js/adn/textads.js`/`js/adn/parser.js`), but this research did not fully trace the repo's build tooling (`Makefile`) to confirm exactly which manifest ships in which distributed build (Chromium, Firefox, MV3, etc.) — a reader building a byte-for-byte picture of every platform target should treat the root `manifest.json` as authoritative for the *logic* described here, not necessarily for every platform-specific manifest variant.
- **No official Android documentation was found (in this research) stating explicitly whether `WebView.evaluateJavascript()` can or cannot reach into a cross-origin iframe's DOM.** The absence of any documented parameter/mode for frame-targeting is treated here as evidence there is no supported way to do so, consistent with the general WebView/JavaScript same-origin model — but this is an argument from documentation silence, not a positive statement from Google that it is impossible. This mirrors the honest-gap pattern flagged in this repo's other research docs (e.g., `gaid-reset-behavior.md`'s treatment of the undocumented `AdsSettingsActivity`): treat the WebView cross-origin-injection limitation as "no documented capability exists," not as an exhaustively proven negative.
- **This research did not audit any live ad network's current markup** to determine, in practice, how often a real ad's click-through URL is recoverable from the top frame/publisher page alone versus only from inside a genuinely cross-origin ad iframe. That determination is necessary to know how much real-world fidelity a WebView-only clone would lose, and is explicitly out of scope for this document (per the task's instruction to state facts, not make the design call).
