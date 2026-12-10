<div align="center">
  <img src="docs/images/app_icon.jpg" alt="Cloak Vault App Icon" width="110" style="border-radius: 24px;" />
  <h1>Cloak Vault</h1>
  <p><strong>ব্যক্তিগত অ্যাপ হাইডার, ক্যালকুলেটর ছদ্মবেশ, রিয়েল-টাইম অ্যাপ গার্ড ও পারমিশন হেল্পার</strong></p>
  <p><em>A privacy-first Android App Hider, Real-Time App Guard & Developer Permission Helper built with Kotlin, Jetpack Compose, and Material Design 3.</em></p>
</div>

<p align="center">
  <img src="docs/images/vault_hero_banner.jpg" alt="Cloak Vault Banner" width="100%" />
</p>

---

## পরিচিতি (Overview)

**Cloak Vault** হলো একটি আধুনিক ও শক্তিশালী অ্যান্ড্রয়েড প্রাইভেসি অ্যাপ, যা আপনার ব্যক্তিগত অ্যাপগুলোকে ক্যালকুলেটর ছদ্মবেশ এবং ৪-ডিজিট পিন লকের আড়ালে সুরক্ষিত রাখে। ডিফল্ট লঞ্চার বদলানো ছাড়াই আপনার আসল হোম স্ক্রিন থেকে অ্যাপ লুকানো বা লক করা, ফোনে রিস্টার্টের পরও সুরক্ষা সচল রাখা এবং আপনার নিজের তৈরি অ্যাপের পারমিশন পরীক্ষা করার সব আধুনিক সুবিধা এতে যুক্ত রয়েছে।

**Cloak Vault** conceals sensitive apps behind a working **Calculator Disguise**, protects stock-launcher apps with a **Real-Time App Lock Guard** (or **Fake "App Unavailable" Camouflage**), supports **Shizuku** wireless hiding and **Device Owner** OS hiding, and includes a **1-Tap Permission Setup Wizard** plus an **App Tester & Permission Helper** for developers.

---

## অ্যাপের প্রিভিউ ও মূল বৈশিষ্ট্য (Visual Showcase & Features)

<p align="center">
  <img src="docs/images/calculator_and_vault_preview.jpg" alt="Calculator Disguise and Secret Vault Preview" width="92%" />
</p>

| বৈশিষ্ট্য (Feature) | বিবরণ (Description) |
| :--- | :--- |
| **ক্যালকুলেটর ছদ্মবেশ (Calculator Disguise)** | অ্যাপটি খুললে সাধারণ ক্যালকুলেটরের মতো কাজ করে। ৪-ডিজিটের গোপন পিন লিখে `=` চাপলেই ভল্ট আনলক হয়। |
| **রিয়েল-টাইম অ্যাপ গার্ড (Real-Time App Guard)** | `UsageStatsManager`, `Overlay` ও ঐচ্ছিক `AccessibilityService`-এর মাধ্যমে লুকানো অ্যাপ বাইরে থেকে খুললেই তাৎক্ষণিক লক হয়। |
| **ভুয়া ত্রুটি ছদ্মবেশ (Fake Camouflage Screen)** | পিন স্ক্রিনের বদলে নকল *"App isn't available"* ডায়ালগ দেখায়—**Close** বোতামে চেপে ধরলে গোপনে আনলক হয়। |
| **Shizuku মোড (Stock-Launcher Hide)** | রুট বা পিসি ছাড়াই Wireless Debugging + **Shizuku** দিয়ে আসল ফোনের লঞ্চার থেকেই যেকোনো অ্যাপ সম্পূর্ণ হাইড করা যায়। |
| **১-ট্যাপ পারমিশন উইজার্ড ও Restricted হেল্পার** | Usage Access, Overlay, Accessibility, Notifications ও Android 13–15 Restricted Settings এক জায়গা থেকে সহজ গাইডে অন করা যায়। |
| **ব্যাটারি সেভার ছাড় ও Boot অটো-স্টার্ট** | Xiaomi, Realme, Vivo ও Samsung ফোনে ব্যাকগ্রাউন্ড সুরক্ষা টিকিয়ে রাখতে Unrestricted Battery গাইড এবং ফোন রিস্টার্টের পর অটো-স্টার্ট। |
| **Quick Settings টাইল (`Cloak Guard`)** | ফোনের নোটিফিকেশন শেড নিচে টেনেই ১ ক্লিকে রিয়েল-টাইম অ্যাপ গার্ড চালু বা বন্ধ করার সুবিধা। |
| **অ্যাপ টেস্টার ও পারমিশন হেল্পার** | ইনস্টল করা বা আপনার নিজের বানানো অ্যাপের Usage Access, Overlay, Accessibility, Battery ও Notification পরীক্ষা ও সেটআপ করার টুল। |
| **ডিফল্ট লঞ্চার ও Device Owner মোড** | ঐচ্ছিক `Cloak Home` সিস্টেম লঞ্চার এবং এন্টারপ্রাইজ-লেভেল `DevicePolicyManager` অ্যাপ হাইডিং সাপোর্ট। |
| **বাংলা ও ইংরেজি (Bilingual M3 UI)** | তাৎক্ষণিক `বাংলা / English` ভাষা পরিবর্তন এবং Obsidian Dark / Light / System থিম। |

---

## কীভাবে কাজ করে (How App Hiding & Protection Work)

<p align="center">
  <img src="docs/images/vault_shield_3d.jpg" alt="Cloak Vault Security Shield" width="68%" />
</p>

Cloak Vault ব্যবহারকারীর চাহিদা ও ডিভাইস অনুযায়ী একাধিক স্তরে কাজ করে:

1. **ক্যালকুলেটর ভল্ট ও রিয়েল-টাইম অ্যাপ গার্ড (Calculator Vault + Real-Time Guard)**  
   ভল্টে অ্যাপ হাইড করুন এবং সেটিংস থেকে **১-ট্যাপ পারমিশন গাইড** দিয়ে Usage Access ও Overlay চালু করুন। এরপর ফোনের আসল হোম স্ক্রিন থেকেও কেউ লুকানো অ্যাপ খুলতে চাইলে ক্যালকুলেটর/পিন লক অথবা ভুয়া *"App isn't available"* স্ক্রিন সামনে চলে আসবে।
2. **Shizuku মোড — লঞ্চার ছাড়াই আসল হোম স্ক্রিন থেকে হাইড (True Wireless Hide)**  
   ডিফল্ট লঞ্চার পরিবর্তন না করেই আসল হোম স্ক্রিন থেকে অ্যাপের আইকন গায়েব করতে **Shizuku** চালু করে ভল্টে অ্যাপ হাইড করুন (`pm disable-user`)। ভল্টের ভেতর থেকে অ্যাপ ওপেন করলে সাময়িকভাবে আনহাইড হয়ে চালু হবে এবং অ্যাপে ফিরে এলেই আবার লুকিয়ে যাবে।
3. **অ্যাপ টেস্টার ও পারমিশন হেল্পার (Developer App Tester & Helper)**  
   **সেটিংস > অ্যাপ টেস্টার ও হেল্পার** (অথবা যেকোনো অ্যাপের মেনু > *সার্ভিস ও পারমিশন টেস্ট করুন*) থেকে নিজের বানানো বা অন্য যেকোনো অ্যাপ নির্বাচন করে তার ডিক্লেয়ার্ড সার্ভিস/পারমিশন যাচাই, সরাসরি সেটিংস ওপেন এবং Shizuku থাকলে ১ ক্লিকেই অ্যাক্টিভেট করে টেস্ট করতে পারবেন।
4. **ডিভাইস কন্ট্রোল ও ক্লোক হোম (Device Owner & Cloak Home Mode)**  
   কর্পোরেট/ডেভেলপার ডিভাইসে `DevicePolicyManager` ব্যবহার করে ADB কমান্ডে Device Owner সেট করা যায়:
   ```bash
   adb shell dpm set-device-owner com.aistudio.cloakvault.rkmxqp/com.example.VaultDeviceAdminReceiver
   ```
   অথবা কোনো ADB ছাড়াই **হোম মোড** থেকে `Cloak Home` ডিফল্ট লঞ্চার হিসেবে ব্যবহার করে লুকানো অ্যাপ ড্রয়ার থেকে সরিয়ে রাখা যায়।

---

## প্রযুক্তি ও আর্কিটেকচার (Tech Stack)

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose + Material Design 3 (`CloakVaultTheme`)
- **Architecture:** MVVM (`CloakVaultViewModel` + Repository layer + `StateFlow`)
- **Persistence:** Jetpack DataStore Preferences (SHA-256 salted PIN hash & hidden packages)
- **Navigation:** Navigation Compose with adaptive `NavigationBar` / `NavigationRail`
- **Background & System Integration:**
  - `AppGuardService` (Foreground Service `specialUse`) + `UsageStatsManager` + `AppLockGateActivity`
  - `VaultAccessibilityService` (optional instant foreground window detector; `canRetrieveWindowContent="false"`)
  - `BootCompletedReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`)
  - `VaultQuickTileService` (Android Quick Settings `TileService`)
  - `ShizukuBridge` & `ShizukuPackageHiderService` (`dev.rikka.shizuku` Binder `UserService`)
  - `PackageManager` (`<queries>`), `RoleManager` (`ROLE_HOME`), `DevicePolicyManager`, `PowerManager`
- **Typography:** Plus Jakarta Sans, Noto Sans Bengali, JetBrains Mono (bundled locally in `res/font/`)

---

## প্রজেক্ট স্ট্রাকচার (Project Structure)

```text
.github/workflows/
├── ci.yml                           # Auto test & Debug APK build on push/PR
└── release-apk.yml                  # Automated GitHub Release APK & AAB publisher

app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge entry point, Shizuku listener & auto-lock lifecycle
├── PrivacyLauncherActivity.kt       # Optional Cloak Home system launcher activity
├── AppLockGateActivity.kt           # Calculator, PIN & Fake Unavailable lock gate overlay
├── VaultDeviceAdminReceiver.kt      # Device Admin / Device Owner receiver
├── data/
│   ├── AppModels.kt                 # UI state, permissions health, external app diagnostics & models
│   ├── DeviceAppsRepository.kt      # PackageManager, Shizuku, RoleManager, Battery & App Inspector
│   ├── LocalizedStrings.kt          # Bangla & English UI translations
│   └── VaultPreferencesRepository.kt# DataStore persistence & SHA-256 PIN hashing
├── guard/
│   ├── AppGuardService.kt           # Background UsageEvents guard & screen-off auto-relock
│   ├── AppGuardSessionManager.kt    # Thread-safe temporary unlock & policy state
│   ├── VaultAccessibilityService.kt # Optional zero-delay window-state guard
│   ├── BootCompletedReceiver.kt     # Auto-restart guard & re-cloak after device reboot
│   ├── VaultQuickTileService.kt     # Quick Settings shade 'Cloak Guard' toggle tile
│   ├── ShizukuBridge.kt             # Shizuku binder connection & user-service RPC client
│   └── ShizukuPackageHiderService.kt# Shizuku privileged Binder for pm hide & developer permission helper
└── ui/
    ├── CloakVaultApp.kt             # Root routing, adaptive NavigationBar/NavigationRail & App Helper route
    ├── CloakVaultViewModel.kt       # State management, guard controls & external app diagnostics
    ├── components/
    │   ├── AppRowComponents.kt      # App cards, action bottom sheet & PIN dialog
    │   └── PermissionWizardSheet.kt # 1-Tap guided permissions, Battery Exemption, AutoStart & Restricted guide
    ├── screens/
    │   ├── OnboardingScreen.kt      # Initial PIN & Calculator Disguise setup
    │   ├── CalculatorDisguiseScreen.kt # Working calculator with secret PIN unlock
    │   ├── PinLockScreen.kt         # 4-digit numeric PIN lock screen
    │   ├── VaultScreen.kt           # Hidden apps vault & quick launch grid
    │   ├── AppPickerScreen.kt       # Searchable & filterable installed apps list
    │   ├── StealthHomeScreen.kt     # Privacy home drawer hiding cloaked apps
    │   ├── SettingsScreen.kt        # Security, Guard, Quick Tile, Shizuku, Device Control & Theme
    │   └── AppHelperScreen.kt       # Developer App Tester & Permission Helper screen
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```

---

## গিটহাব থেকে APK রিলিজ (GitHub APK Release)

এই প্রজেক্টে সরাসরি **GitHub Actions** ওয়ার্কফ্লো যুক্ত করা আছে, যা স্বয়ংক্রিয়ভাবে টেস্ট চালিয়ে **GitHub Releases**-এ APK প্রকাশ করে:

### ১. সরাসরি APK রিলিজ (কোনো সেটআপ ছাড়াই)
- **ট্যাগ পুশ করে:**
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
- অথবা GitHub-এর **Actions > Release APK > Run workflow** বোতামে গিয়ে `release_tag` (যেমন `v1.0.0`) লিখে চালান। কয়েক মিনিটের মধ্যেই **Releases** পেজে `CloakVault-v1.0.0-debug.apk` ডাউনলোডের জন্য তৈরি হয়ে যাবে।

### ২. প্রোডাকশন Signed Release APK ও AAB (ঐচ্ছিক)
আপনার নিজস্ব রিলিজ কীস্টোর দিয়ে Signed Release `.apk` এবং Play Store `.aab` রিলিজ করতে:
1. একটি upload keystore তৈরি করুন (alias অবশ্যই `upload` রাখতে হবে):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   base64 -w 0 my-upload-key.jks
   ```
2. GitHub রিপোজিটরির **Settings > Secrets and variables > Actions**-এ নিচের ৩টি Secret যোগ করুন:
   - `RELEASE_KEYSTORE_BASE64`: উপরের base64 টেক্সট
   - `STORE_PASSWORD`: কীস্টোরের পাসওয়ার্ড
   - `KEY_PASSWORD`: কী পাসওয়ার্ড

---

## বিল্ড ও টেস্ট (Local Build & Testing)

```bash
# Debug APK তৈরি করতে
./gradlew assembleDebug

# Robolectric ও Unit টেস্ট চালাতে
./gradlew :app:testDebugUnitTest
```
