# Quick Start - Unity VR Setup

## ✅ Step 1: Project Created
You've created the LegacyRecorderVR project in Unity 6000.2.14f1.

## 📦 Step 2: Install Required Packages

1. Open **Window > Package Manager**
2. Click **+** (top-left) → **Add package by name...**
3. Install these packages one by one:

```
com.unity.xr.management
com.unity.xr.openxr
com.unity.render-pipelines.universal
```

**For Google Cardboard (optional):**
- Click **+** → **Add package from git URL...**
- Enter: `https://github.com/googlevr/cardboard-xr-plugin.git`

## 📁 Step 3: Copy Scripts to Unity

1. In Unity, go to **Assets** folder (Project window)
2. Create folder: **Assets/Scripts**
3. Copy these 4 files from your workspace to Unity's Assets/Scripts folder:
   - `unity-vr/Scripts/MemoryManager.cs`
   - `unity-vr/Scripts/VRMediaPlayer.cs`
   - `unity-vr/Scripts/AndroidBridge.cs`
   - `unity-vr/Scripts/TimelineNavigator.cs`

**Quick Copy Method:**
- Drag and drop the `.cs` files from Windows Explorer into Unity's Project window

## 🎬 Step 4: Create the Scene

### A. Setup XR Origin
1. Right-click in Hierarchy → **XR** → **XR Origin (Action-based)**
2. This creates the VR camera rig automatically

### B. Create Memory Manager
1. Right-click in Hierarchy → **Create Empty**
2. Rename to "MemoryManager"
3. In Inspector, click **Add Component** → Search "MemoryManager" → Add script
4. Set **Server Base Url**: `http://10.93.78.91:8000` (your server IP)

### C. Create Media Sphere
1. Right-click in Hierarchy → **3D Object** → **Sphere**
2. Rename to "MediaSphere"
3. In Transform:
   - Position: (0, 0, 0)
   - Scale: (10, 10, 10)
4. Add Component → Search "VRMediaPlayer" → Add script
5. Add Component → Search "Video Player" → Add component
6. In VRMediaPlayer script:
   - Drag the Sphere itself to "Media Sphere" field
   - Check "Invert Sphere"

### D. Create Android Bridge
1. Create Empty GameObject → Rename to "AndroidBridge"
2. Add Component → Search "AndroidBridge" → Add script

### E. Setup Timeline (Optional - for timeline browsing)
1. Create Empty GameObject → Rename to "TimelineContainer"
2. Add Component → Search "TimelineNavigator" → Add script

## ⚙️ Step 5: Configure XR Settings

1. **Edit** → **Project Settings**
2. Go to **XR Plug-in Management**
3. Click **Install XR Plugin Management** (if prompted)
4. Under **Android** tab:
   - ✓ Check **Initialize XR on Startup**
   - ✓ Check **OpenXR**
5. Go to **OpenXR** settings (under XR Plug-in Management)
   - Add **Interaction Profiles** → Select your VR device profile

## 🔧 Step 6: Android Build Settings

1. **File** → **Build Settings**
2. Platform: **Android** → Click "Switch Platform"
3. Click **Player Settings**
4. Configure:

**Other Settings:**
- **Package Name**: `com.legacyrecord.vr`
- **Minimum API Level**: 26 (Android 8.0)
- **Target API Level**: 33
- **Scripting Backend**: IL2CPP
- **Target Architectures**: ✓ ARM64 only

**Graphics:**
- **Graphics APIs**: Remove OpenGL ES, keep only Vulkan

## 🎨 Step 7: Create Material for Media Sphere

1. Right-click in Project → **Create** → **Material**
2. Rename to "MediaSphereMat"
3. **Shader**: Change to **Unlit/Texture**
4. Drag this material onto the MediaSphere in scene

## 💾 Step 8: Save Scene

1. **File** → **Save As...**
2. Name: "MemoryTheater"
3. Save in **Assets/Scenes/**

## 🏗️ Step 9: Add to Build

1. **File** → **Build Settings**
2. Click **Add Open Scenes**
3. Your MemoryTheater scene should appear in "Scenes in Build"

## 🎮 Step 10: Test in Editor

1. Click **Play** button
2. Use keyboard to test:
   - **WASD**: Move camera
   - **Mouse**: Look around
   - Should see a large sphere around you

## 📱 Step 11: Build APK

1. **File** → **Build Settings**
2. Click **Build**
3. Save as: `LegacyRecordVR.apk`
4. Wait for build to complete (may take 5-10 minutes)

## 🚀 Step 12: Install on Device

```powershell
# Connect your phone via USB
adb install LegacyRecordVR.apk
```

## ✨ What's Next?

Once installed, the Unity VR app will:
- Receive memory data from your Android app via Intent
- Fetch media files from your backend server
- Display images/videos in 360° immersive view
- Play spatial audio based on GPS coordinates

## 🐛 Troubleshooting

### "Missing script references"
- Make sure all 4 .cs files are copied to Assets/Scripts

### "Shader not found"
- Check material shader is set to "Unlit/Texture"

### "Black screen in VR"
- Ensure MediaSphere scale is (10, 10, 10)
- Check "Invert Sphere" is enabled in VRMediaPlayer

### "Can't build - errors"
- Check all required packages are installed
- Ensure IL2CPP and ARM64 are selected

## 📚 Need Help?

Refer to:
- `unity-vr/README.md` - Detailed documentation
- `unity-vr/SCENE_SETUP.md` - Complete scene hierarchy guide
