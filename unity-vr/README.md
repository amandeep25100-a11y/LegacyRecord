# Legacy Record - Unity VR Integration

## Overview
Unity VR project for immersive memory playback from Legacy Record app.

## Setup Instructions

### 1. Create Unity Project
1. Install **Unity Hub** (latest version recommended)
2. Install **Unity 6000.2.14f1** (Unity 6 LTS) with Android Build Support
3. Create new **3D (URP)** project named "LegacyRecordVR"
4. Import this folder as Assets

### 2. Required Packages
Install via Unity Package Manager:
- **XR Plugin Management** (com.unity.xr.management)
- **OpenXR Plugin** (com.unity.xr.openxr)
- **Google Cardboard XR Plugin** (com.google.xr.cardboard)
- **Universal Render Pipeline** (com.unity.render-pipelines.universal)

### 3. VR SDK Options

#### Option A: Google Cardboard (Budget VR)
```
Add via Package Manager > Add package from git URL:
https://github.com/googlevr/cardboard-xr-plugin.git
```

#### Option B: Oculus/Meta Quest
- Enable OpenXR in Project Settings > XR Plug-in Management
- Add Oculus/Meta Quest support

#### Option C: PICO/Other Android VR
- Follow manufacturer's Unity SDK installation

### 4. Android Build Settings
- File > Build Settings > Android
- Switch Platform
- Player Settings:
  - Package Name: `com.legacyrecord.vr`
  - Minimum API Level: 26 (Android 8.0)
  - Target API Level: 33+
  - Graphics API: Vulkan (remove OpenGL ES)
  - Scripting Backend: IL2CPP
  - ARM64 architecture

### 5. XR Settings
Project Settings > XR Plug-in Management > Android:
- ✓ Initialize XR on Startup
- ✓ OpenXR (or Cardboard)

## Architecture

### Memory Playback Flow
```
Android App → Export Memory JSON → Unity VR Scene → Immersive Playback
     ↓                                      ↓
Server API ←────────────── Fetch Media Files ←────┘
```

### Unity Scene Structure
- **MemoryTheater**: 360° environment for memory viewing
- **MediaSphere**: Spherical projection for images/videos
- **SpatialAudio**: 3D positioned audio from original recording location
- **TimelineController**: Scrub through memories chronologically
- **LocationMarkers**: GPS-based memory positioning

### Communication Protocol
Unity → Backend API:
- `GET /memories/timeline` - Fetch all memories
- `GET /media/{type}/{filename}` - Download media files
- `POST /memories/{id}/view` - Track VR viewing analytics

## Features Roadmap

### Phase 1: Basic VR Viewer
- [x] Unity project setup
- [ ] Load memory JSON from Android
- [ ] 360° image viewer
- [ ] Spatial audio playback
- [ ] Head tracking navigation

### Phase 2: Immersive Experience
- [ ] Timeline scrubbing with hand gestures
- [ ] Multiple memory blending (same location)
- [ ] Volumetric audio based on GPS distance
- [ ] AI-generated scene transitions

### Phase 3: Advanced VR
- [ ] Multi-memory scene reconstruction
- [ ] AI voiceover from transcriptions
- [ ] Shared VR experiences (multiplayer)
- [ ] Emotional tagging and sorting

## File Structure
```
unity-vr/
├── Scripts/
│   ├── MemoryManager.cs          # Fetch & manage memories
│   ├── VRMediaPlayer.cs          # Play images/videos in VR
│   ├── SpatialAudioController.cs # 3D audio positioning
│   ├── TimelineNavigator.cs      # Memory timeline UI
│   └── AndroidBridge.cs          # Communication with Android app
├── Prefabs/
│   ├── MemorySphere.prefab       # 360° media container
│   ├── AudioSource3D.prefab      # Spatial audio emitter
│   └── UICanvas.prefab           # VR UI elements
├── Scenes/
│   └── MemoryTheater.unity       # Main VR scene
└── Resources/
    └── Shaders/
        └── Equirectangular.shader # 360° image mapping
```

## Development Notes

### Performance Optimization
- Target 72fps for smooth VR (90fps for high-end headsets)
- Use texture compression (ASTC for Android)
- Implement foveated rendering if supported
- Async media loading to prevent frame drops

### Testing
- Unity Editor: Use XR Device Simulator
- Android Build: Test on VR headset or Cardboard
- Memory profiling: Keep allocations under 100MB

## Integration with Android App

### Launch VR from Android
```kotlin
// In MemoriesScreen.kt
fun launchVRExperience(memory: Memory) {
    val intent = Intent("com.legacyrecord.vr.LAUNCH")
    intent.putExtra("memory_id", memory.id)
    startActivity(intent)
}
```

### Pass Memory Data
Use shared JSON file or intent extras:
```kotlin
val memoryData = JSONObject().apply {
    put("id", memory.id)
    put("type", memory.type)
    put("filename", memory.filename)
    put("timestamp", memory.timestamp)
    put("transcription", memory.transcription)
    put("latitude", memory.latitude)
    put("longitude", memory.longitude)
}
intent.putExtra("memory_json", memoryData.toString())
```

## Resources
- [Unity XR Documentation](https://docs.unity3d.com/Manual/XR.html)
- [Google Cardboard SDK](https://developers.google.com/cardboard)
- [OpenXR Specification](https://www.khronos.org/openxr/)
