# Platestack

Backup of the Platestack game (Android package `com.platestack.game`, Google Play).

The game itself is one HTML page (canvas + Web Audio) with every image and sound inlined.
The Android app is a full-screen WebView around it, plus Google Play Games, AdMob, Billing (Remove ads)
and a share helper.

## What is here

| Folder | Contents |
|---|---|
| `game/index-1.32.html`, `game/index-1.33.html` | The built game pages from the published 1.32 bundle and from 1.33 (with music). These are the current game; edit these. |
| `releases/Platestack-1.33.aab` | The latest signed bundle, the starting point for the next release. |
| `android-1.33-decompiled/` | The current Android code, decompiled from the published bundle, for reference. |
| `game/template-1.28.html` | Game source from around version 1.27–1.28 (before the 1.29–1.32 audio, clip and falling-plate changes). Asset placeholders like `{{SCENE}}` are filled in by the build. |
| `game/build-early.py` | An early version of the build script that inlines the assets. |
| `android-1.23/` | Android project as of 1.23 (Nov 2026). Older than the published app: 1.27+ added AdMob, rewarded ads, achievements and the share provider. |
| `music/italianate-waltz-96k.mp3` | Background music, 96 kbps, ready to inline. |
| `tools/music_patch.py` | Adds the music (♪ on/off button, volume slider on the home and pause screens) and halves the crowd volume in a built game page. |
| `tools/SetVersion.java` | Changes versionCode/versionName inside an .aab's manifest, so a new release can be made from a published bundle by swapping only the game page. |

## The signing key is not here

This repository is public, so the upload key (`platestack.keystore`) and its passwords are kept out
(see `.gitignore`). Keep a private copy. Without it you cannot upload new versions,
unless you ask Google Play for an upload-key reset.

## Making a new release from a published bundle

1. Play Console > App bundle explorer > the latest version > Downloads > Original file.
2. Unzip it, replace `base/assets/index.html` with the new game page.
3. `java -cp bundletool.jar:. SetVersion base/manifest/AndroidManifest.xml <newCode> <newName>`
4. Delete `META-INF/`, zip again without folder entries (`zip -r -X -D new.aab BundleConfig.pb BUNDLE-METADATA base`).
5. `jarsigner -keystore platestack.keystore -sigalg SHA256withRSA -digestalg SHA-256 new.aab platestack`
6. `java -jar bundletool.jar validate --bundle=new.aab`, then upload.

## Versions

- 1.32 (code 37) — faster fall landing in front of the waiter, gentle tumble, quicker reaction. Latest published.
- 1.31 (36) — sound fixes (60 ms effect lead, limiter, playback latency), plates shrink 65% as they fall.
- 1.30 (35) — standard MP4 crash clip (WebCodecs + mp4-muxer) for WhatsApp.
- 1.29 (34) — audio lead, separate crowd path.
- 1.28 (33) — live AdMob ads.
- 1.27 (32) — party mode, daily challenge, tips shop, achievements, events, crash sharing, rewarded ads.
- 1.33 (38) — background music (Italianate Waltz) with a ♪ on/off button and volume slider, crowd turned down by half. Built from 1.32; bundle in `releases/`.
