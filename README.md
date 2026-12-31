# ☢️ S.T.A.L.K.E.R.: Shadow of Chernobyl — Native Android Port (ARM64)

**100% Native C++ ARM64 port of S.T.A.L.K.E.R.: Shadow of Chernobyl powered by OpenXRay (`xray-16`), tuned for mobile GPUs (Mali-G57 / Adreno) with custom RPG Glass tactical touch controls.**

> **⚠️ Legal Disclaimer:** This repository contains **engine source code and UI overlays only** — zero copyrighted game assets. You must supply your own legally owned PC copy of *S.T.A.L.K.E.R.: Shadow of Chernobyl* (`gamedata.db0`–`gamedata.dbd`).

---

## ✨ Highlights

- **100% Native ARM64 C++ (`arm64-v8a`)**: Built with Clang NDK + **ThinLTO**, **`-ffp-contract=fast`** FMA, LuaJIT, and **16 KB page-size alignment**.
- **Mobile Engine Optimizations**:
  - **3-Tier big.LITTLE CPU Affinity** (`cpu_capacity` → `cpufreq` → `midr_el1`/`/proc/cpuinfo`) pinning main render & parallel frame threads to performance cores.
  - **Android ADPF (`APerformanceHintManager`)** dynamic session reporting per-frame nanosecond work duration to prevent big-core downclocking and micro-stutters.
  - Mobile-friendly Shadow of Chernobyl defaults (static sun lighting, fast DXT textures, `-nointro`, GLES3 / optional ANGLE Vulkan backend).
- **RPG Glass Tactical Touch HUD**:
  - Translucent obsidian-glass filigree circular buttons with **18 custom generated S.T.A.L.K.E.R. tactical icons** (Fire, Scope ADS, Reload, Interact, Bolt, Weapon Swap, Jump, Sprint, Crouch, Lean Q/E, Flashlight, Medkit, Bandage, Backpack, PDA, Menu, Quick Save/Load).
  - Ultra-translucent **RPG Analog Stick** with 4 cardinal diamonds, dynamic directional glow arc, frosted-glass floating orb, smoothed touch aiming, and built-in **Control Layout Editor**.
- **Zero-Friction Shadow of Chernobyl Setup**:
  - Place `gamedata.db0`..`gamedata.dbd` into `/storage/emulated/0/STALKER/` (or `/storage/emulated/0/OpenXRay/soc/`).
  - Bundled `res/soc/` shaders, configs, and `fsgame.ltx` auto-extract on launch.

---

## 🙏 Credits
- **OpenXRay Team (`OpenXRay/xray-16`)** & **TmLev** (Shadow of Chernobyl support)
- **Eternal-Entropia & lesad710** (`Eternal-Entropia/openxray-android` base Android port)
- **GSC Game World** — Original creators of *S.T.A.L.K.E.R.: Shadow of Chernobyl*
