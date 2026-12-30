<div align="center">

# NotiCap Next

**The experimental NotiCap line — AI writing help and power features, built on the same foundation as the original.**

[![Release](https://img.shields.io/github/v/release/tonyhoopsMAX/Noticap_Next?style=flat-square)](https://github.com/tonyhoopsMAX/Noticap_Next/releases/tag/next-dev-v0.9.0-next-b57)
[![Downloads](https://img.shields.io/github/downloads/tonyhoopsMAX/Noticap_Next/total?style=flat-square)](https://github.com/tonyhoopsMAX/Noticap_Next/releases)
[![Edition](https://img.shields.io/badge/Edition-Next_%C2%B7_Experimental-orange?style=flat-square)](#edition-notice)
[![Platform](https://img.shields.io/badge/Platform-Android-7.0%2B-green?style=flat-square)](#releases--downloads)
[![License](https://img.shields.io/badge/License-PolyForm_Noncommercial-lightgrey?style=flat-square)](./app/LICENSE)

<br />

[![Download APK](https://img.shields.io/badge/Download_APK-GitHub_Releases-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_Next/releases)
[![Get NotiCap Lite](https://img.shields.io/badge/Get_NotiCap_Lite-GitHub-1f6feb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_Lite)
[![Report an Issue](https://img.shields.io/badge/Report_an_Issue-GitHub_Issues-24292e?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_Next/issues)
[![View Source](https://img.shields.io/badge/View_Source-GitHub-6f42c1?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_Next)

</div>

---

> [!IMPORTANT]
> **This is the experimental edition.** The original privacy-first NotiCap and the lightweight Lite edition live in separate repos:
>
> - 🛡️ **NotiCap (OG)** — privacy-first classic → [github.com/tonyhoopsMAX/Noticap_OG-Remix](https://github.com/tonyhoopsMAX/Noticap_OG-Remix)
> - 🪶 **NotiCap Lite** — lightweight, no AI, no IAP → [github.com/tonyhoopsMAX/Noticap_Lite](https://github.com/tonyhoopsMAX/Noticap_Lite)
> - 🧪 **NotiCap Next** — you are here
>
> If you arrived expecting the classic app, you probably want OG or Lite instead. Next is where unfinished ideas land first.

---

## What is Next?

NotiCap Next carries the experimental features that are **not** in the classic or Lite editions. Everything below is in this build as of `v0.9.0-next`.

### Everything in core NotiCap

- **Per-app allowances** — daily or hourly caps per app; extra alerts are held, bundled, or dismissed
- **Private Held Inbox** — read full captured text, copy codes with one tap, open the original notification
- **Smart exceptions** — incoming calls, alarms, SMS OTP codes, 2FA/authenticator apps, VIP contacts, and custom priority keywords are **designed** to bypass caps and Focus sessions
- **Focus sessions** — 15-, 30-, or 60-minute sessions, plus scheduled per-app quiet hours
- **Presets** — one-tap Work, Student, and Minimal rules
- **OEM battery guides** — keep-alive checklists for Xiaomi/HyperOS, Samsung One UI, OnePlus/OPPO, Vivo/Honor, and stock Android
- **Local backup** — manual JSON backup and restore to a local folder

### Next-only features

- ✨ **AI assistant (experimental)** — runs only when you tap ✨ or the floating button. It reads a snapshot of your caps and usage and can explain what is happening, suggest fixes, and generate a custom home-screen widget. Requires internet.
- 🧪 **Widget studio** — build a custom home-screen widget from a plain-language description
- 💳 **Sandbox in-app purchases** — an emulation layer for testing future support models. **No real money is charged, and none can be** — there is no payment integration. The dev build lets you switch plans freely for testing; the production build blocks paid plans rather than pretending to sell them. This section can be ignored entirely.
- 🎨 **New launcher icon and themed UI** — refreshed icon set and colour system

---

## AI assistant — honest availability

Read this before relying on the AI features.

- The AI assistant depends on **Google/Firebase backend services**. Those are outside this repository's control.
- It **may become unavailable, rate-limited, or paused in the future** — by Google, by Firebase quota limits, or by me. It is experimental and I am not promising it will keep working.
- The rest of the app **keeps working without it**. Caps, the Held Inbox, Focus, presets, and backup are all local. When the AI call fails, the app falls back to a locally generated plan instead of erroring out.
- **Never paste passwords, PINs, or 2FA codes into the AI assistant.** It sends what you give it to Google's servers.

---

## Releases & downloads

**Latest APK:** [github.com/tonyhoopsMAX/Noticap_Next/releases](https://github.com/tonyhoopsMAX/Noticap_Next/releases)

> [!NOTE]
> Every release from this repo is published as a **pre-release**. That is deliberate: this is the experimental edition, not a finished product. Do not treat it as the stable build.

**Install steps**

1. Download the APK from the Releases tab
2. Allow **Install unknown apps** for your browser or file manager
3. If Play Protect warns you: **More details → Install anyway**. This is normal for apps distributed outside the Play Store
4. Grant **Notification Access** when the app asks — the app cannot cap notifications without it
5. Open the app and set a cap for one app to confirm it is working

**Verifying the download**

A SHA-256 checksum is published in each release's notes. Compare it before installing if you want to be sure the file arrived intact.

**Automatic updates with Obtainium**

Add this repository URL to Obtainium and it will track new releases for you:

```
https://github.com/tonyhoopsMAX/Noticap_Next
```

Download counts are visible on the Releases tab, per asset.

---

## NotiCap Lite

Want the lightweight classic experience — no AI, no purchases, low clutter? Lite is maintained separately:

[![Get NotiCap Lite](https://img.shields.io/badge/Get_NotiCap_Lite-tonyhoopsMAX%2FNoticap_Lite-1f6feb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_Lite)

It is the same core idea with the experimental layer removed, and it runs better on older or low-end phones.

---

## Privacy & data (Next)

This section is written from the actual dependency list in [`app/build.gradle.kts`](./app/build.gradle.kts), not from the version catalog. Several libraries are declared in the catalog but commented out in the app module — they are **not** compiled into this build.

**SDKs that touch the network**

| SDK | What it does |
| :--- | :--- |
| `firebase-ai` | The AI assistant. Sends your prompt plus a snapshot of caps and usage to Google's Gemini API. Only when you tap ✨. |
| `firebase-appcheck-recaptcha` | App Check attestation, so Firebase can tell genuine installs from scripted ones. |

That is the complete list. There is one `INTERNET` permission in the manifest, and those two SDKs are what use it.

**Analytics and crash reporting: none.** There is no `firebase-analytics`, no `firebase-crashlytics`, no `firebase-perf`, and no third-party tracking SDK. Nothing in this app reports your usage, your installed apps, or your notification contents to me or anyone else.

**Everything else is local.** Caps, the Held Inbox, Focus sessions, presets, and backup all run on your device. Room and DataStore are the storage layer; neither has network access.

**Not compiled into this build**, despite appearing in the version catalog: Firestore, Firebase Auth, Google Sign-In, Retrofit, OkHttp, Moshi, Coil, Play Services Location, Biometric, WorkManager, and CameraX.

Full policy: [`PRIVACY.md`](./PRIVACY.md).

This repository is public for auditing — check the code yourself.

---

## Which edition should I use?

| You want… | Use |
| :--- | :--- |
| Privacy-first daily driver | [**NotiCap OG**](https://github.com/tonyhoopsMAX/Noticap_OG-Remix) |
| Lightweight, older or low-end phones | [**NotiCap Lite**](https://github.com/tonyhoopsMAX/Noticap_Lite) |
| To test experimental AI features | **NotiCap Next** — you are here |

---

## License

Released under the **PolyForm Noncommercial License 1.0.0** — see [`app/LICENSE`](./app/LICENSE).

In short: you may use, study, modify, and redistribute this software for **noncommercial** purposes. Commercial use requires written permission. The code is public so you can audit it.

## Feedback

Found a bug or have a suggestion? [Open an issue](https://github.com/tonyhoopsMAX/Noticap_Next/issues).

NotiCap is a solo indie project, built in Google AI Studio.
