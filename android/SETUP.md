# Android App Setup Instructions

## Prerequisites

- **Android Studio:** Hedgehog (2023.1.1) or newer
- **JDK:** Version 17
- **Android SDK:** API 26+ (Android 8.0) minimum
- **Device/Emulator:** Android 8.0+ with microphone

---

## Installation Steps

### 1. Open Project in Android Studio

```powershell
cd android
```

Open the `android` folder in Android Studio:
- File → Open → Select `android` folder
- Wait for Gradle sync to complete

### 2. Configure Server IP Address

**CRITICAL:** Update the backend server IP before running.

Open: `app/src/main/java/com/legacyrecord/app/network/NetworkModule.kt`

Find line 16:
```kotlin
private const val BASE_URL = "http://192.168.137.1:8000/"
```

Replace `192.168.137.1` with your PC's actual IP address.

**How to find your IP:**
On your PC, run:
```powershell
ipconfig | Select-String "IPv4"
```

Example IPs:
- Hotspot: `192.168.137.1`
- Wi-Fi: `192.168.1.100` (varies by router)

### 3. Sync Gradle Dependencies

If Gradle doesn't sync automatically:
- File → Sync Project with Gradle Files
- Or click the "Sync Now" banner at the top

Expected sync time: 2-5 minutes (first time)

---

## Running the App

### Option 1: Physical Android Device

#### Step 1: Enable Developer Mode
1. Settings → About Phone
2. Tap "Build Number" 7 times
3. Go back → System → Developer Options
4. Enable "USB Debugging"

#### Step 2: Connect Device
1. Connect phone via USB
2. Allow USB debugging when prompted
3. Select device in Android Studio toolbar
4. Click ▶️ Run button

### Option 2: Android Emulator

#### Step 1: Create Virtual Device
1. Tools → Device Manager
2. Click "Create Device"
3. Select: Pixel 6 or newer
4. System Image: API 34 (Android 14)
5. Click Finish

#### Step 2: Run on Emulator
1. Start the emulator
2. Wait for boot (~30 seconds)
3. Click ▶️ Run button

**Note for Emulator:** Audio recording may not work on all emulators. Use a physical device for full functionality.

### Option 3: Wireless Debugging (Android 11+)

#### Step 1: Enable Wireless Debugging
1. Settings → Developer Options → Wireless Debugging → ON
2. Tap "Pair device with pairing code"
3. Note the IP address and port

#### Step 2: Connect from Android Studio
1. Run → Run Configurations → Edit Configurations
2. Or use ADB command:
```powershell
adb pair <IP>:<PORT>
# Enter pairing code from phone
adb connect <IP>:<PORT>
```

---

## Network Configuration

### Using PC Hotspot (Recommended)

This is the easiest method for local server connection.

#### On PC:
1. Settings → Network & Internet → Mobile Hotspot
2. Turn ON
3. Note the network name and password

#### On Android:
1. Connect to PC's hotspot
2. Your PC IP will typically be: `192.168.137.1`

#### Update NetworkModule.kt:
```kotlin
private const val BASE_URL = "http://192.168.137.1:8000/"
```

### Using Same Wi-Fi Network

#### On PC:
```powershell
ipconfig
```
Find your Wi-Fi IPv4 Address (e.g., `192.168.1.100`)

#### On Android:
1. Connect to same Wi-Fi network as PC
2. Ensure network allows peer-to-peer communication

#### Update NetworkModule.kt:
```kotlin
private const val BASE_URL = "http://192.168.1.100:8000/"
```

---

## Permissions Setup

Permissions are requested at runtime. On first launch:

1. **Audio Recording:** Tap "Allow" when prompted
2. If denied, go to Settings → Apps → Legacy Record → Permissions → Enable Microphone

---

## Testing the App

### 1. Check Server Status

On app launch, look at the top-right corner:
- 🟢 **ONLINE** (cyan) = Server reachable
- 🔴 **OFFLINE** (magenta) = Cannot connect to server

### 2. Record Audio

1. Tap the central glowing button (cyan/magenta)
2. Speak into microphone
3. Animated rings should pulse while recording
4. Tap again to stop and upload

### 3. View Transcription

After upload completes:
- Transcribed text appears in bottom panel
- If empty: "// Awaiting neural input..."

---

## Troubleshooting

### Issue: Gradle Sync Failed

**Solution 1:** Update Gradle wrapper
```powershell
cd android
.\gradlew wrapper --gradle-version=8.2
```

**Solution 2:** Clear cache
- File → Invalidate Caches / Restart
- Select "Invalidate and Restart"

### Issue: "SDK Location Not Found"

**Solution:**
1. File → Project Structure
2. SDK Location tab
3. Set JDK location to Java 17
4. Set Android SDK location (usually `C:\Users\<YourName>\AppData\Local\Android\Sdk`)

### Issue: Server Status Shows "OFFLINE"

**Checklist:**
1. ✅ Backend server is running (`python server.py`)
2. ✅ Phone connected to same network/hotspot
3. ✅ Firewall allows port 8000
4. ✅ Correct IP in `NetworkModule.kt`

**Test connectivity:**
Open browser on Android: `http://YOUR_PC_IP:8000/`

Expected: JSON response with server status

### Issue: "java.net.ConnectException: Failed to connect"

**Solution:** Clear text traffic is enabled in manifest, but verify:

`AndroidManifest.xml` should have:
```xml
android:usesCleartextTraffic="true"
```

### Issue: Audio Recording Permission Denied

**Solution:**
1. Go to Android Settings
2. Apps → Legacy Record → Permissions
3. Enable Microphone
4. Restart app

### Issue: Build Failed - Compose Compiler Error

**Solution:** Ensure Kotlin and Compose plugin versions match

`build.gradle.kts` (project level):
```kotlin
plugins {
    id("org.jetbrains.kotlin.android") version "2.0.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" apply false
}
```

### Issue: App Crashes on Launch

**Check Logcat:**
1. View → Tool Windows → Logcat
2. Filter by "LegacyRecord" or "AndroidRuntime"
3. Look for stack traces

Common causes:
- Missing internet permission (check manifest)
- Network configuration error
- Compose version mismatch

---

## UI Customization

### Change Theme Colors

Edit `app/src/main/java/com/legacyrecord/app/ui/FuturisticUI.kt`:

```kotlin
object FuturisticTheme {
    val NeonCyan = Color(0xFF00F0FF)      // Change primary color
    val NeonMagenta = Color(0xFFFF0055)   // Change accent color
    val BackgroundDark = Color(0xFF050505) // Change background
}
```

### Adjust Animation Speed

```kotlin
// In AnimatedNeonRings composable
animation = tween(8000, easing = LinearEasing)  // Change 8000 to speed up/down
```

### Modify Text Font

```kotlin
Text(
    text = "LEGACY RECORD",
    fontFamily = FontFamily.Monospace,  // Change to FontFamily.Serif, etc.
    fontSize = 32.sp  // Adjust size
)
```

---

## Performance Optimization

### Reduce APK Size

In `app/build.gradle.kts`:
```kotlin
buildTypes {
    release {
        isMinifyEnabled = true  // Enable ProGuard
        isShrinkResources = true  // Remove unused resources
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}
```

### Enable R8 Optimization

In `gradle.properties`:
```properties
android.enableR8.fullMode=true
```

---

## Building Release APK

### Step 1: Generate Signing Key

```powershell
cd android/app
keytool -genkey -v -keystore legacy-record.keystore -alias legacy_key -keyalg RSA -keysize 2048 -validity 10000
```

### Step 2: Configure Signing

Create `keystore.properties` in `android/`:
```properties
storePassword=YOUR_PASSWORD
keyPassword=YOUR_PASSWORD
keyAlias=legacy_key
storeFile=app/legacy-record.keystore
```

### Step 3: Build Release APK

```powershell
.\gradlew assembleRelease
```

APK location: `app/build/outputs/apk/release/app-release.apk`

---

## Debugging Tools

### Enable Network Logging

Already enabled via OkHttp interceptor. View in Logcat:
```
Filter: "OkHttp"
```

Shows all HTTP requests/responses.

### Test API Without Backend

Mock the API response in `NetworkModule.kt`:

```kotlin
// For testing UI only
val testInterceptor = Interceptor { chain ->
    val request = chain.request()
    if (request.url.encodedPath.endsWith("/upload-memory/")) {
        // Return fake response
        Response.Builder()
            .code(200)
            .message("OK")
            .body("""{"status":"success","transcription":"Test transcription"}""".toResponseBody())
            .build()
    } else {
        chain.proceed(request)
    }
}
```

### UI Preview in Android Studio

Compose previews work but may not show animations. To test:
1. Build → Make Project
2. Split view shows preview
3. Or use Interactive Mode (⚡️ icon)

---

## Useful Android Studio Shortcuts

| Action | Windows Shortcut |
|--------|------------------|
| Run App | Shift + F10 |
| Debug | Shift + F9 |
| Open Logcat | Alt + 6 |
| Sync Gradle | Ctrl + Shift + O |
| Find File | Ctrl + Shift + N |
| Reformat Code | Ctrl + Alt + L |

---

## Updating Dependencies

Check for updates:
```powershell
.\gradlew dependencyUpdates
```

Or in Android Studio:
- Tools → AGP Upgrade Assistant

---

## Emulator Tips

### Simulate Audio Input (for testing without mic):
1. Emulator → More (...) → Microphone
2. Select "Virtual microphone uses host audio input"

### Speed Up Emulator:
1. Tools → Device Manager → Edit Device
2. Advanced Settings → Boot option → Cold boot
3. Enable "Hardware - GLES 2.0"

---

## Next Steps

1. ✅ Ensure backend server is running
2. ✅ Update IP address in NetworkModule.kt
3. ✅ Run app on device
4. ✅ Grant microphone permission
5. ✅ Test recording and transcription
6. 🎉 Enjoy your futuristic memory capture system!

---

**For more help, check Logcat or review README.md**
