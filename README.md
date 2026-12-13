<p align="center">
  <img src="Android/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="James app icon" width="120" />
</p>

<h1 align="center">James</h1>

<p align="center">
  <em>A diligent butler for your folders — everything in its place, sir.</em><br/>
  <em>Tidy up any folder in seconds: drag a tag onto a folder, hit run, done.</em>
</p>

After a while, your Downloads folder is nothing but an unsorted pile of files.
Tidying up by hand? Far too much effort. This is where **James** steps in.

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android-brightgreen" alt="Android" />
  <img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license" />
  <a href="https://github.com/ptc/james/actions/workflows/release.yml">
    <img src="https://github.com/ptc/james/actions/workflows/release.yml/badge.svg" alt="Release-Build Status" />
  </a>
</p>

---

## What James does

James scans a folder of your choice, groups the files it finds by their extension,
and lets you decide — with a simple drag and drop — where each file type belongs.
One tap on **Run** and every file is moved into its folder, automatically prefixed
with its creation date (`2024-05-17_photo.jpg`), so nothing ever overwrites anything.

## Features

- **Instant overview** — every file extension found in the folder appears as a colorful chip with its file count.
- **Drag & drop assignment** — press and hold a chip and drop it onto a folder. Select several chips at once and assign them together.
- **Expandable folders** — tap a folder to peek at the files inside; the open folder stays pinned at the top while you scroll.
- **Create folders on the fly** — add a new folder or pick any other folder on your device as a target.
- **Date-prefixed moves** — moved files are renamed with their creation date (`yyyy-MM-dd`), with automatic numbering on conflicts (`..._1.jpg`, `..._2.jpg`).
- **Safe by design** — a confirmation dialog shows exactly how many files will be moved before anything happens; files without a tag simply stay where they are.
- **Automatic scanning** — James rescans automatically on start and whenever you change the root folder; a single tap on the refresh icon rescans manually.
- **Phone & tablet** — on a phone, the chips sit on top and the folder list below; on a tablet they sit side by side.
- **Sticky, compact chip bar** — scroll down and the chip list collapses into a slim, always-reachable bar.

## How it works

`Scan folder` → `drag chips onto folders` → `confirm` → `Run`

That's it. James takes care of the rest.

## Guide

Step-by-step instructions: [GUIDE.md](GUIDE.md)

## The `.james` config file

Every assignment you make is also written to a plain-text **`.james` file** in the
root folder — one line per target folder:

```
/storage/emulated/0/Download/Photos;jpg,png
/storage/emulated/0/Download/Docs;pdf
```

When the app starts (or you switch the root folder), James looks for this file and
restores the assignments automatically. So even if the app is uninstalled and
reinstalled, your folder configuration survives — the `.james` file lives in your
folder, not in the app.

---

---

## Disclaimer

**Use at your own risk.** James moves real files on your device. It asks for confirmation
before every run and never overwrites anything (date prefixes + conflict counters), but
moving files is still a destructive operation — check the assignments before you hit Run.

## Building the app

The app is a native Android project (Kotlin + Jetpack Compose) in the `Android/` folder and builds with the Gradle wrapper — no Android Studio required:

```bash
cd Android
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:assembleRelease      # release (prod) APK, unsigned
./gradlew :app:testDebugUnitTest    # run the unit tests
```

Requirements: JDK 17 and the Android SDK (path configured in `Android/local.properties`).
APKs are written to `Android/app/build/outputs/apk/debug/app-debug.apk` and
`Android/app/build/outputs/apk/release/app-release.apk`. The release APK is signed via
`Android/signing.properties` (gitignored) locally, or via GitHub secrets
(`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) in CI — without a
keystore the build stays unsigned and cannot be installed.

---

*James — a diligent butler for your folders. Everything in its place, sir.*
