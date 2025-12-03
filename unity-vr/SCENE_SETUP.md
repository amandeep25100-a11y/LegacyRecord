# Unity VR Scene Setup Guide

## Creating the Memory Theater Scene

### 1. Setup New Unity Project

1. Open **Unity Hub**
2. Create new project:
   - Name: `LegacyRecordVR`
   - Template: **3D (URP)**
   - Editor Version: **Unity 6000.2.14f1** (Unity 6 LTS)
   - Location: Copy scripts from `unity-vr/` folder
3. Import required packages (see main README.md)

### 2. Scene Structure

Create the following GameObjects in your scene:

```
MemoryTheater (Scene)
├── Main Camera (XR Origin)
│   ├── Camera Offset
│   │   └── Main Camera
├── XR Interaction Manager
├── Memory Manager (Empty GameObject)
│   └── MemoryManager.cs script
├── Media Sphere
│   ├── Sphere (3D Object - Radius: 10)
│   ├── MeshRenderer
│   ├── VideoPlayer component
│   └── VRMediaPlayer.cs script
├── Timeline Container (Empty GameObject)
│   └── TimelineNavigator.cs script
├── Android Bridge (Empty GameObject)
│   └── AndroidBridge.cs script
├── Lighting
│   ├── Directional Light
│   └── Volume (Global)
└── Event System
```

### 3. Configure XR Origin

1. GameObject > XR > XR Origin (Action-based)
2. This creates camera rig with hand controllers
3. Tag Main Camera as "MainCamera"

### 4. Setup Media Sphere

1. Create > 3D Object > Sphere
2. Scale: (10, 10, 10)
3. Transform position: (0, 0, 0)
4. Add Material:
   - Create new Material: `MediaSphereMat`
   - Shader: Unlit/Texture
   - Tiling: (1, 1)
5. Add VideoPlayer component
6. Add VRMediaPlayer.cs script
7. **IMPORTANT**: Invert sphere normals (handled by script)

### 5. Configure Memory Manager

1. Create empty GameObject: "MemoryManager"
2. Add MemoryManager.cs script
3. Set server URL in inspector: `http://YOUR_SERVER_IP:8000`

### 6. Setup Timeline

1. Create empty GameObject: "TimelineContainer"
2. Add TimelineNavigator.cs script
3. Create Memory Card Prefab:

```
MemoryCard (Prefab)
├── Quad (for thumbnail)
├── TextMesh (Title)
├── TextMesh (Date)
└── MemoryCard.cs script
```

4. Assign prefab to TimelineNavigator's "Memory Card Prefab" field

### 7. Add Android Bridge

1. Create empty GameObject: "AndroidBridge"
2. Add AndroidBridge.cs script
3. DontDestroyOnLoad is handled in script

### 8. Lighting & Post-Processing

1. Create Global Volume:
   - GameObject > Volume > Global Volume
   - Add Override: Bloom (for cyberpunk glow)
   - Add Override: Color Adjustments (darker ambient)
2. Configure Directional Light:
   - Color: Cyan (#00F0FF)
   - Intensity: 0.5

### 9. Build Settings

1. File > Build Settings
2. Add current scene to "Scenes in Build"
3. Platform: Android
4. Switch Platform

### 10. Player Settings

Configure for Android VR:

**Other Settings:**
- Package Name: `com.legacyrecord.vr`
- Minimum API Level: 26
- Target API Level: 33
- Graphics API: Vulkan (remove OpenGL ES)
- Scripting Backend: IL2CPP
- Target Architectures: ARM64

**XR Settings:**
- Project Settings > XR Plug-in Management > Android
- ✓ Initialize XR on Startup
- ✓ OpenXR (or Cardboard)
- OpenXR Feature Groups: Select your VR device

**Quality Settings:**
- Anti Aliasing: 2x Multi Sampling
- Texture Quality: Full Res
- Shadow Resolution: Medium Res
- VSync Count: Every V Blank

## Testing in Editor

### XR Device Simulator
1. Install: Window > Package Manager > XR Device Simulator
2. Window > XR > XR Device Simulator
3. Use keyboard/mouse to simulate VR headset

### Play Mode
1. Press Play
2. Use WASD to move camera
3. Arrow keys to rotate timeline
4. Space to select memory

## Building APK

### Build Process
1. File > Build Settings
2. Android platform selected
3. Click "Build" or "Build and Run"
4. Save APK: `LegacyRecordVR.apk`

### Install on Device
```bash
adb install LegacyRecordVR.apk
```

## Integration with Android App

### Launch VR from Android

The Android app can launch Unity VR using Intent:

```kotlin
// In MemoriesScreen.kt
import com.legacyrecord.app.unity.UnityLauncher

// Launch VR for specific memory
UnityLauncher.launchVRExperience(activity, memory)

// Or launch timeline mode
UnityLauncher.launchVRTimeline(activity)
```

### Unity receives data via Intent extras
The MemoryManager.cs script automatically reads memory data from Android intent.

## Troubleshooting

### "ARCore not available"
- Check device compatibility
- Install Google Play Services for AR

### Black screen in VR
- Check sphere normals are inverted
- Verify camera is inside sphere
- Check material shader is Unlit/Texture

### No media loading
- Verify server URL is correct
- Check network connectivity
- Ensure server is running on same network

### Performance issues
- Reduce texture resolution
- Disable bloom effect
- Lower shadow quality
- Use texture compression (ASTC)

## Next Steps

1. ✅ Import C# scripts to Unity project
2. ✅ Create scene hierarchy
3. ✅ Configure XR settings
4. ✅ Create memory card prefab
5. ✅ Build APK
6. ✅ Test on VR device
7. 🔄 Integrate with Android app
8. 🔄 Add advanced features (spatial audio, hand tracking)

## Advanced Features (Optional)

### Hand Tracking
- Install: XR Hands package
- Add XR Hand component to controllers
- Gesture-based timeline navigation

### Spatial Audio
- Add Audio Listener to Main Camera
- Use 3D audio sources
- HRTF for realistic positioning

### Passthrough AR (Quest)
- Enable passthrough in OpenXR
- Blend virtual memories with real world
- Location-based memory anchors

### Cloud Anchors
- Google Cloud Anchors SDK
- Share AR experiences between users
- Persistent memory locations
