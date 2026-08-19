Type: grilling
Status: resolved

## Question

Settings has a foreground-vs-background mode preference per the original spec. Operationally, is that preference a hard override, or does actual app-open state take precedence?

## Answer

App-open state always wins: if the app is in the foreground when a noise action fires, it always uses the real WebView (best fidelity, and the WebView needs an Activity/View anyway — a hard "background" override would be impossible to honor while foregrounded, or a wasted opportunity if honored). The settings preference only applies to scheduled triggers that land while the app is backgrounded — it doesn't force foreground behavior into being background, and vice versa isn't technically possible.
