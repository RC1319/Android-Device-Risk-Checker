# 🛡️ Android Device Risk Checker

An Android security assessment library that scans device security settings and identifies potentially risky applications based on their permissions and system configurations.

The project provides a reusable Kotlin-based Android library along with a sample application demonstrating its functionality.

## 🎥 Project Demo

Watch the Android Device Risk Checker in action:

▶️ **[Watch Project Demo](https://drive.google.com/file/d/18xjFWApIilt61_9RBzc-_PFEilMp03tk/view?usp=drive_link)**

## 📌 Project Overview

Android Device Risk Checker helps users understand potential security risks on their Android devices.

It examines important device security configurations, identifies applications requesting sensitive permissions, and generates an overall risk score based on detected findings.

The project is designed as a reusable Android library that developers can integrate into other Android applications.

## ✨ Key Features

### 1. Device Security Scan
- Detects whether Developer Options are enabled.
- Checks USB Debugging status.
- Checks whether a screen lock is configured.
- Identifies enabled accessibility services.
- Identifies applications with overlay permissions.
- Generates a security report with an overall risk score.

### 2. Permission-Based App Search

Search installed applications using friendly permission labels:

- Camera
- Microphone
- Location
- Contacts
- SMS
- Phone
- Overlay

The application identifies apps requesting the selected permissions.

It also handles unknown search labels with an appropriate message.

### 3. Risk Assessment
- Starts with a default risk score of 100.
- Deducts points according to finding severity.
- Displays findings with severity indicators.
- Ensures the final score never falls below zero.

### 4. App Information Navigation

Users can select an application from the search results and navigate directly to its Android App Info settings.

## 🧮 Risk Scoring System

The risk score starts at 100 and decreases according to the severity of detected findings.

| Severity | Points Deducted |
|---|---:|
| HIGH | 30 |
| MEDIUM | 15 |
| LOW | 5 |

**Risk score formula:**

`Final Score = max(0, 100 - Total Deductions)`

### Security Findings

| Finding ID | Description | Severity |
|---|---|---|
| DEVELOPER_OPTIONS_ON | Developer Options enabled | MEDIUM |
| USB_DEBUGGING_ON | USB Debugging enabled | MEDIUM |
| NO_SCREEN_LOCK | No screen lock configured | MEDIUM |
| ACCESSIBILITY_APPS | Accessibility services detected | HIGH |
| OVERLAY_APPS | Apps with overlay permissions detected | MEDIUM |
| CHECK_FAILED | A security check could not be completed | LOW |

## 🏗️ Project Architecture

The project is organized into two main modules:

```text
Android-Device-Risk-Checker/
│
├── app/
│   └── MainActivity.kt
│       └── Sample application UI
│
├── riskchecker/
│   ├── src/main/
│   │   ├── java/
│   │   │   └── RiskChecker.kt
│   │   │   └── RiskModels.kt
│   │   └── AndroidManifest.xml
│   │
│   └── build.gradle.kts
│
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

### Module Responsibilities

**1. riskchecker (Android Library)**

Contains the core functionality:
- Device security scanning.
- Permission-based application searching.
- Risk score calculation.
- Security findings generation.
- JSON report generation.
- Navigation to application settings.

**2. app (Sample Host Application)**

Demonstrates the library through a user interface:
- Initiates security scans.
- Displays risk scores and findings.
- Provides permission-based app search.
- Displays matching applications.
- Navigates to App Info settings.

## 🛠️ Technologies Used

- **Programming Language:** Kotlin
- **Platform:** Android
- **IDE:** Android Studio
- **UI Framework:** Jetpack Compose
- **Build System:** Gradle
- **Architecture:** Modular Android Library
- **Minimum SDK:** 26
- **Compile SDK:** 36
- **Target SDK:** 36

## ⚙️ Installation and Setup

### Prerequisites

- Android Studio
- Android SDK 36
- Kotlin support
- Android device or emulator running Android 8.0 or later

### Steps to Run

**1. Clone the repository**

```bash
git clone https://github.com/RC1319/Android-Device-Risk-Checker.git
```

**2. Open the project**

Open the cloned project in Android Studio.

**3. Sync Gradle**

Allow Android Studio to download dependencies and synchronize the project.

**4. Build the project**

Select:

`Build → Make Project`

**5. Run the application**

Connect an Android device or start an emulator, select the `app` configuration, and click Run.

## 📚 Library API

The `riskchecker` module exposes the following public methods:

### 1. Scan Device

```kotlin
scan(onResult: (RiskReport) -> Unit)
```

Performs a device security scan in the background and returns the generated report through a callback on the main thread.

### 2. Search Applications by Permissions

```kotlin
getAppsByPermissions(labels: List<String>): PermissionResult
```

Returns applications requesting the permissions corresponding to the supplied friendly labels.

### 3. Open App Settings

```kotlin
openAppSettings(packageName: String): Boolean
```

Navigates to the Android App Info settings page for the specified application.

### 4. JSON Report

```kotlin
RiskReport.toJson()
```

Converts the security report into JSON containing:

- `score`
- `scannedAt`
- `findings`

## 🔒 Privacy and Security

- Does not require the broad `QUERY_ALL_PACKAGES` permission.
- Uses Android package visibility declarations.
- Does not modify device security settings.
- Does not automatically grant or revoke application permissions.
- Reports detected security configurations without making changes to the device.
- Handles unsuccessful security checks without allowing them to crash the application.

**Note:** This application provides a basic security assessment. Its risk score is an indicator of detected configurations, not a guarantee that a device is secure or compromised.

## 🚀 Future Enhancements

- Detailed security recommendations for detected risks.
- Exportable security assessment reports.
- More advanced application permission analysis.
- Historical scan comparison.
- Additional Android security checks.

## 👩‍💻 Author

**Rashi Choukade**

GitHub: [RC1319](https://github.com/RC1319)

Project Repository: [Android Device Risk Checker](https://github.com/RC1319/Android-Device-Risk-Checker)

---

*Developed as an Android security assessment project using Kotlin and Android Studio.*

**AI Assistance:** Antigravity AI
