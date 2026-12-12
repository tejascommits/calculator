# Calculator

A native Android calculator by [Tejas Londhe](https://github.com/tejascommits). Do everyday arithmetic, reuse past results, and convert units from the same app.

**[Download Calculator v1.0 APK](https://github.com/tejascommits/calculator/releases/download/v1.0/Calculator-v1.0.apk)**

Debug build for Android 8.0 or newer. Sign in to GitHub with access to this private repository to download it.

<p>
  <img src="docs/screenshots/calculator.png" width="260" alt="Calculator showing 1,234.5 plus 6,000 on the keypad screen">
  <img src="docs/screenshots/converter.png" width="260" alt="Unit converter showing all ten categories with color-coded icons">
</p>

## Features

- **Calculator** supports decimals, percentages, a double-zero key, and press-and-hold Backspace. It groups thousands as you type and shows the completed expression above the answer. Chained operations run left to right.
- **History** saves calculations on the device. Tap an entry to reuse its answer.
- **Unit converter** covers currency, length, area, volume, weight, temperature, speed, pressure, power, and number systems. Currency needs internet access and checks [Coinbase reference rates](https://docs.cdp.coinbase.com/coinbase-app/track-apis/exchange-rates) every 30 seconds while its screen is open. The other nine categories work offline.
- **Appearance and feedback** settings include Dark, White, and System modes, plus controls for animations, keypad sounds, and vibration intensity.
- **Website shortcut** lets you save a web address in Settings and open it by entering `1+` and tapping `=`.

## Build and run

Open the project in Android Studio with the Android 35 SDK installed. Select the **app** run configuration and choose an emulator or phone running Android 8.0 (API 26) or newer.

From the project root, build the debug APK and run the unit tests.

**Windows PowerShell**

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

**macOS and Linux**

```sh
./gradlew assembleDebug testDebugUnitTest
```

The build writes the APK to `app/build/outputs/apk/debug/app-debug.apk`.
