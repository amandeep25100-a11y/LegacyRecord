# Google ARCore Integration - Legacy Record

## Overview
ARCore integration enables location-based AR memory viewing. Users can see floating memory cards at the exact GPS coordinates where they were recorded.

## Setup Instructions

### 1. Prerequisites
- Android API 26+ (ARCore requires Android 8.0+)
- ARCore supported device: https://developers.google.com/ar/devices
- Google Play Services for AR installed on device

### 2. Add ARCore Dependencies

Add to `android/app/build.gradle.kts`:
```kotlin
dependencies {
    // ARCore
    implementation("com.google.ar:core:1.41.0")
    
    // ARCore Extensions (optional, for Geospatial API)
    implementation("com.google.ar.sceneform:core:1.17.1")
    
    // Existing dependencies...
}
```

### 3. Update AndroidManifest.xml

Add to `android/app/src/main/AndroidManifest.xml`:
```xml
<manifest>
    <!-- ARCore permissions -->
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    
    <!-- ARCore feature requirement -->
    <uses-feature android:name="android.hardware.camera.ar" android:required="true" />
    
    <application>
        <!-- ARCore metadata -->
        <meta-data
            android:name="com.google.ar.core"
            android:value="required" />
        
        <!-- Existing content... -->
    </application>
</manifest>
```

### 4. Enable Location Services

Request runtime permissions in MainActivity:
```kotlin
val locationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.CAMERA
)
```

## Architecture

### AR Features

#### 1. Location-Based Memory Anchors
- Display memories as AR cards at original GPS coordinates
- Distance-based visibility (show memories within 100m)
- Direction indicators for distant memories

#### 2. AR Camera View
- Real-time camera feed with AR overlays
- Tap to view memory details
- Swipe to navigate between nearby memories

#### 3. Geospatial API
- Precise GPS + compass positioning
- Altitude-aware placement
- Indoor/outdoor detection

### AR Flow
```
User opens AR mode → 
Request location → 
Fetch nearby memories → 
Place AR anchors → 
Render memory cards in 3D space →
User taps card → View full memory
```

## Implementation

### Key Components
- **ARMemoryScreen.kt**: Main AR camera view
- **ARSessionManager.kt**: Manages ARCore session lifecycle
- **MemoryAnchor.kt**: 3D AR card for each memory
- **GeospatialController.kt**: GPS-to-AR coordinate conversion
- **ARViewModel.kt**: AR state management

### Performance Considerations
- Limit visible memories to 20 at a time
- Use occlusion for realistic placement
- Implement distance culling (don't render beyond 500m)
- Optimize 3D models (low-poly cards)

## ARCore Features Used

### Essential
- **Session Management**: Initialize/pause/resume AR session
- **Camera Tracking**: 6DoF head tracking
- **Plane Detection**: Surface detection for placement
- **Anchor Creation**: Persistent memory markers

### Advanced
- **Geospatial API**: GPS-based AR anchors
- **Cloud Anchors**: Share AR experiences between users
- **Environmental HDR**: Realistic lighting
- **Depth API**: Occlusion for immersion

## Testing

### AR Simulator (Unity)
1. Install ARCore Extensions for Unity
2. Use AR Foundation Remote for device streaming
3. Test without physical deployment

### Device Testing
1. Install Google Play Services for AR
2. Test ARCore functionality: `adb shell pm list packages | grep google.ar.core`
3. Run sample ARCore apps to verify device compatibility

## Troubleshooting

### "ARCore not supported"
- Check device compatibility list
- Update Google Play Services
- Install ARCore from Play Store

### Poor tracking
- Ensure good lighting
- Scan environment with camera
- Avoid reflective surfaces

### GPS inaccuracy
- Enable high-accuracy location mode
- Wait for GPS lock (can take 30s)
- Use WiFi for location assistance

## Resources
- [ARCore Developer Guide](https://developers.google.com/ar)
- [ARCore Geospatial API](https://developers.google.com/ar/develop/geospatial)
- [Sceneform SDK](https://github.com/google-ar/sceneform-android-sdk)
