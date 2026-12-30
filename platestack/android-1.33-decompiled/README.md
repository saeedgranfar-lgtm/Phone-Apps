# Android code of 1.32/1.33 (decompiled)

The hand-written Android sources for 1.27–1.32 were lost when a build workspace was reset, so this folder holds
the Java decompiled (jadx) from the published bundle: `Ads.java` (AdMob interstitial + rewarded, UMP consent),
`MainActivity.java` (WebView, sensors, Play Games, ads bridge, share), `ShareProvider.java`, `Shop.java`
(Billing: Remove ads), `App.java`. `app-strings-1.33.xml` has the app's AdMob and Play Games IDs.
`AndroidManifest.xml` is the merged manifest.

New releases don't need this code rebuilt: take the previous bundle in `../releases/`, swap
`base/assets/index.html`, bump the version and sign (see `../README.md`).
