# 🎮 Legacy Record V2 - UI Preview

## 📱 Main Screen Layout

```
╔═══════════════════════════════════════════╗
║                                           ║
║          [●] ONLINE      <- Status Badge  ║
║                                           ║
║        ╔═════════════════════╗            ║
║        ║  LEGACY RECORD  ║  (glow)       ║
║        ║  LEGACY RECORD  ║               ║
║        ╚═════════════════════╝            ║
║      Neural Memory Archive V2             ║
║                                           ║
║   ┌─────────┬─────────┬─────────┐        ║
║   │  🎙️     │  🖼️     │  🎥     │        ║
║   │  AUDIO  │  IMAGE  │  VIDEO  │        ║
║   └─────────┴─────────┴─────────┘        ║
║       ↑ Selected (glowing cyan border)   ║
║                                           ║
║              ┌─────┐                      ║
║            ╱ ╱ ◉ ╲ ╲ <- Pulsing rings   ║
║          ╱  ╱     ╲  ╲   (when recording)║
║         ╱  │  REC  │  ╲                  ║
║        ╱    ╲     ╱    ╲                 ║
║         ╲    ╲   ╱    ╱                  ║
║           ╲   ◉   ╱                      ║
║             └───┘                        ║
║        (120dp circle button)             ║
║                                           ║
║   ┌──────────────────────────────────┐   ║
║   │ >> Transcription will appear...│   ║
║   │                                  │   ║
║   │   [Transcribed text shows here] │   ║
║   └──────────────────────────────────┘   ║
║   (Neon cyan border, dark background)   ║
╚═══════════════════════════════════════════╝
```

## 🎨 Audio Mode (Default)

### Visual Elements:
- **Top**: Glowing "LEGACY RECORD" title with blur effect
- **Subtitle**: "Neural Memory Archive V2" in magenta
- **Status**: Green/Red dot with "ONLINE/OFFLINE"
- **Tabs**: AUDIO (selected, cyan glow) | IMAGE | VIDEO
- **Center**: Large circular REC button (120dp)
  - Idle: Cyan background, black "REC" text
  - Recording: Magenta background, black "STOP" text
  - Animated: 3 pulsing rings expanding outward
- **Bottom**: Transcription panel with cyan border

### Animation States:

**Idle (Ready to Record)**:
```
        ┌───────┐
        │       │
        │  REC  │  <- Cyan button
        │       │
        └───────┘
```

**Recording (Active)**:
```
      ╱─────────╲
    ╱   ╱─────╲   ╲  <- 3 expanding rings
   │  ╱  ╱───╲  ╲  │    (magenta, fading)
   │ │  │STOP│  │ │ <- Magenta button
   │  ╲  ╲───╱  ╱  │
    ╲   ╲─────╱   ╱
      ╲─────────╱
```

## 📸 Image Mode

### Visual Elements:
- **Tabs**: AUDIO | IMAGE (selected, cyan glow) | VIDEO
- **Center**: Large icon button with gradient
  ```
  ┌─────────────────────────────┐
  │    Gradient border (cyan→   │
  │       magenta shimmer)      │
  │                             │
  │          🖼️                 │
  │      (64dp icon)            │
  │                             │
  │    SELECT IMAGE             │
  │   (16sp bold, 2sp spacing)  │
  │                             │
  └─────────────────────────────┘
  ```
- **Bottom**: Status panel
  - "No image selected" (gray) OR
  - "Image selected: Ready to upload" (cyan)

## 🎥 Video Mode

### Visual Elements:
- **Tabs**: AUDIO | IMAGE | VIDEO (selected, cyan glow)
- **Center**: Large icon button with gradient
  ```
  ┌─────────────────────────────┐
  │    Gradient border (cyan→   │
  │       magenta shimmer)      │
  │                             │
  │          🎥                 │
  │      (64dp icon)            │
  │                             │
  │    SELECT VIDEO             │
  │   (16sp bold, 2sp spacing)  │
  │                             │
  └─────────────────────────────┘
  ```
- **Bottom**: Status panel
  - "No video selected" (gray) OR
  - "Video selected: Ready to upload" (magenta)

## ⚡ Interactive Animations

### 1. Tab Selection
```
Normal tab:
┌──────────┐
│  🎙️      │
│  AUDIO   │  (50% opacity)
└──────────┘

Selected tab:
┌──────────┐  <- 2dp cyan border
│  🎙️      │  <- Gradient background
│  AUDIO   │  (100% opacity, glowing)
└──────────┘
```

### 2. Button Press
```
Frame 1 (rest):     Frame 2 (pressed):   Frame 3 (release):
    100%                  95%                   100%
    scale               scale                 scale
  ┌─────┐             ┌────┐               ┌─────┐
  │ REC │  →  tap →   │REC │  →  release → │ REC │
  └─────┘             └────┘               └─────┘
        ↓                 ↓                     ↓
   Spring bounce animation (DampingRatioMediumBouncy)
```

### 3. Recording Rings Animation
```
Ring 1:  ◯         ──○        ────◯      (fade out)
Ring 2:    ◯         ──○        ────◯    (delay 666ms)
Ring 3:      ◯         ──○        ────◯  (delay 1332ms)
         t=0ms      t=1000ms     t=2000ms  → loop
```

### 4. Grid Background
```
║ │ │ │ │     ║ │ │ │ │     ║ │ │ │ │
─ ─ ─ ─ ─  →  ─ ─ ─ ─ ─  →  ─ ─ ─ ─ ─
║ │ │ │ │     ║ │ │ │ │     ║ │ │ │ │
t=0ms         t=1000ms       t=2000ms → loop
(scrolling downward, infinite)
```

## 🎨 Color Transitions

### Recording State Change:
```
IDLE:
Button: #00F0FF (cyan)
Text: #000000 (black)
Rings: None

RECORDING:
Button: #FF0080 (magenta)
Text: #000000 (black)  
Rings: #FF0080 50% opacity, expanding
```

### Tab State Change:
```
UNSELECTED:
Border: #00F0FF 30% opacity (1dp)
Background: #1A1F3A 50% opacity
Icon/Text: #00F0FF 50% opacity

SELECTED:
Border: #00F0FF 100% opacity (2dp)
Background: Gradient (cyan→magenta, 30%→20%)
Icon/Text: #00F0FF 100% opacity (glowing)
```

## 📐 Layout Specifications

### Spacing & Sizing:
- **Screen Padding**: 24dp all sides
- **Header Spacing**: 32dp top margin
- **Tab Height**: 56dp (icon 28dp + text 10sp + padding)
- **Button Size**: 120dp diameter (recording)
- **Icon Button**: 180dp × 180dp (image/video)
- **Panel Height**: 120dp (transcription/status)
- **Grid Spacing**: 50dp between lines
- **Ring Expansion**: 60dp → 160dp radius

### Typography:
- **Main Title**: 32sp, Bold, 4sp letter spacing
- **Subtitle**: 14sp, Normal, 2sp letter spacing
- **Tab Label**: 10sp, Bold, 1sp letter spacing
- **Button Text**: 24sp, Bold, 0sp letter spacing
- **Icon Button**: 16sp, Bold, 2sp letter spacing
- **Transcription**: 14sp, Normal, 0.5sp letter spacing
- **Status Indicator**: 12sp, Bold, 1sp letter spacing

## 🌟 Special Effects

### Text Glow:
```
Layer 1 (blur):   LEGACY RECORD  (8dp blur)
Layer 2 (sharp):  LEGACY RECORD  (no blur)
Result: Neon glow effect
```

### Gradient Borders:
```
┌──────────────────┐
│ ↓ Cyan           │
│                  │
│         Magenta ↓│
└──────────────────┘
(LinearGradient diagonal)
```

### Translucent Panels:
```
Background: Gradient
  - Top: #1A1F3A 60% opacity
  - Bottom: #0A0E27 80% opacity
Border: #00F0FF 50% opacity
```

This creates the futuristic cyberpunk aesthetic you requested!
