# 🛡️ InboxShield1

![Platform](https://img.shields.io/badge/Platform-Android-brightgreen?style=flat-square&logo=android)
![Language](https://img.shields.io/badge/Language-Kotlin-blueviolet?style=flat-square&logo=kotlin)
![Version](https://img.shields.io/badge/Version-v0.1-blue?style=flat-square)
![License](https://img.shields.io/badge/License-Educational%20Use%20Only-red?style=flat-square)
![Status](https://img.shields.io/badge/Status-Active-success?style=flat-square)

> **An offline, privacy-first Android application that automatically detects and filters phishing attempts, scam links, and spam SMS messages in real time — with zero data transmission.**

---

## 📱 What Is InboxShield1?

InboxShield1 is a lightweight mobile security application that runs a **24/7 background SMS monitoring service** on your Android device. Unlike traditional cloud-based spam filters, InboxShield1 performs all analysis **locally on the device** — your personal messages are never sent to any external server.

The application also performs a **Zero-Trust Device Audit** to check if the device environment itself is insecure (e.g., USB Debugging or Developer Options are active), alerting the user to potential hardware-level vulnerabilities.

---

## ✨ Features

| Feature | Description |
|---|---|
| 🔍 **Real-Time SMS Scanning** | Automatically intercepts and analyzes incoming SMS messages for phishing and spam patterns |
| 🚨 **Instant Threat Alerts** | Fires high-importance notifications when a suspicious message is detected |
| 🔒 **Zero-Trust Device Audit** | Scans the device environment to detect active Developer Options or USB Debugging |
| 🗂️ **Forensic Threat Logs** | Stores a clean, timestamped log of all flagged messages with SHA-256 integrity hashing |
| 📤 **Safe Link Routing** | Extracted URLs from messages are routed safely to the default system browser |
| 📵 **100% Offline** | All spam detection and filtering runs locally with zero network dependency |
| 📱 **Responsive UI** | Clean material light-theme layout that adapts to all Android screen sizes |
| 🔐 **Tamper-Resistant Architecture** | Built-in integrity checks to protect the application's core security functions |

---

## 📸 Screenshots

> *(Coming soon — screenshots will be added in the next release)*

---

## 🚀 Getting Started

### Prerequisites
- Android Studio **Hedgehog** or later
- Android SDK **API Level 24** (Android 7.0) or higher
- A physical Android device or emulator

### Installation

1. **Clone the repository:**
   ```bash
   git clone https://github.com/yashrajyguru/InboxShield1.git
   ```

2. **Open in Android Studio:**
   - Launch Android Studio
   - Select **File → Open**
   - Navigate to the cloned `InboxShield1` folder and open it

3. **Build and Run:**
   - Click the **Run ▶** button in Android Studio
   - Select your connected device or emulator

---

## 🔧 Required Permissions

The application will guide you through granting the following permissions on first launch:

| Permission | Reason |
|---|---|
| `READ_SMS` / `RECEIVE_SMS` | Required to intercept and scan incoming messages |
| `POST_NOTIFICATIONS` | Required to fire threat alert notifications |
| `SYSTEM_ALERT_WINDOW` | Required for overlay warning alerts |
| `FOREGROUND_SERVICE` | Required to keep the 24/7 monitor running in the background |

---

## ⚙️ Recommended Setup for Best Performance

To keep the **24/7 background monitor** running reliably on modern Android devices:

1. Go to your phone's **Settings → Apps → InboxShield1 → Battery**
2. Set the battery mode to **"Unrestricted"**

This prevents Android's battery optimization from putting the monitoring service to sleep.

---

## 🛠️ Tech Stack

- **Language:** Kotlin
- **IDE:** Android Studio
- **UI:** XML Layouts with Material Design
- **Architecture:** Service-based background processing
- **Data Storage:** Local SharedPreferences & File System
- **Security:** SHA-256 cryptographic log hashing
- **Minimum SDK:** API 24 (Android 7.0)
- **Target SDK:** API 34 (Android 14)

---


## 👤 Ownership & Authorship

This project — **InboxShield1** — is an original, independently developed application solely conceived, designed, architected, and built by **Yash Rajyguru** ([@yashrajyguru](https://github.com/yashrajyguru)).

All source code, design assets, security architecture, and associated intellectual property contained within this repository are the exclusive property of the author. Unauthorized rebranding, redistribution, or commercial use of this codebase without explicit written permission from the author is strictly prohibited.

---

## ⚠️ Legal Disclaimer

InboxShield1 is developed strictly for **personal cybersecurity, privacy protection, and educational purposes**.

By downloading, installing, or using this application, you agree to the following terms:

- This application is intended solely for **lawful, ethical, and personal use** on devices that you own or have explicit authorization to monitor.
- **Any use of this application for unauthorized interception of communications, surveillance without consent, harassment, fraud, or any activity that violates applicable local, national, or international laws is strictly prohibited.**
- The developer, **Yash Rajyguru**, bears **no liability, responsibility, or accountability** for any misuse, damage, legal consequence, or harm arising from the use of this application in violation of these terms.
- Users are solely and entirely responsible for ensuring their use of this application complies with all applicable laws and regulations in their jurisdiction.

> *This software is provided "as is", without warranty of any kind, express or implied. Use at your own risk.*

---

## 📄 License

This project is governed by the **InboxShield1 Educational Use License (EUL) v4.0** — a comprehensive, custom license authored to protect the intellectual property, integrity, moral rights, and legal standing of the original author under Indian and international law.

### ✅ What You Are Allowed To Do:
- **View** the source code for learning and reference
- **Share** this project with full credit to the original author
- **Use** this project as an academic assignment, college project, or educational demonstration
- **Modify** features strictly for academic or educational purposes, with proper attribution

### ❌ What You Are NOT Allowed To Do:
- Use this project for **commercial or monetary purposes**
- **Rebrand** or claim this project as your own original work
- Use this project for any **criminal, unlawful, or unethical activity**
- **Reverse engineer, decompile, or extract** the compiled APK binary
- **Transfer** your usage rights to any other person or organization
- Violate any **national, international, or local law** while using this project
- Publicly redistribute **modified versions** without written permission from the author

### ⚖️ Legal Protections Include:
- **20 comprehensive legal sections** covering all scenarios
- **Indian Copyright Act 1957** — criminal penalties for infringement
- **IT Act 2000** — cyber law protections against tampering and misuse
- **DPDPA 2023** — data privacy compliance and liability protection
- **Moral Rights (Section 57)** — permanent, inalienable name and integrity protection
- **Full Indemnification** — users must defend the author against any claims arising from misuse
- **Flexible Jurisdiction** — court location chosen solely by the author at the time of dispute (defaulting to the Author's place of residence in India)
- **Survival Clause** — key protections remain active even after license termination

See the full legal text in the [LICENSE](LICENSE) file.

© 2026 **Yash Rajyguru**. All Rights Reserved.

---

## 🙏 Acknowledgements

- Built with ❤️ using **Kotlin** and **Android Studio**
- Powered by **ShieldCore Engine v0.1**

---

<p align="center">
  <b>InboxShield1</b> — Protecting your inbox, privately.
</p>
