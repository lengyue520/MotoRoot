# MotoRoot

[![Release](https://img.shields.io/badge/Release-1.0.0-blue)](../../releases)
[![GitHub](https://img.shields.io/badge/GitHub-lengyue520%2FMotoRoot-181717?logo=github&logoColor=white)](https://github.com/lengyue520/MotoRoot)
[![Android](https://img.shields.io/badge/Android-17%20%2F%20API%2037-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.09-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

**English** | [简体中文](README.zh-CN.md)

MotoRoot is a temporary root tool for the **Motorola Edge 70 Max (`avr`)**, tailored for kernel
`6.12.58-android16-6-ga0924fec0959-ab16880834-4k` (Android 17 / SDK 37, locked bootloader, user build).
It integrates Motorola-adapted versions of five public exploit chains into a single Android app and executes them
as `shell` through Stellar / Shizuku, loading a KernelSU-family LKM **without flashing or permanently modifying system
partitions**. Root is valid for the current boot only.

> For security research and testing on your own device only. Kernel exploits may panic, reboot, or corrupt data;
> back up important data first.

## Features

- **5 Motorola-specific exploit chains**: default `CVE-2026-145930` (most stable), switchable in the menu.
- **7 installed ksud managers supported**: KernelSU, KernelSU Next, FinaSU, BakaSU, SukiSU Ultra, YukiSU, SukiSU Nova.
- **145930 manager root-status fix**: writes `ksu_manager_appid` before loading (plus BakaSU-specific manager checks),
  then `force-stop`s and launches the selected manager via `resolve-activity` + `am start -n`.
- **145930 without opening Settings UI**: starts the background `com.android.settings/.SettingsService` to spawn a
  `system_app` process; falls back to the Settings activity only if the service trigger fails.
- **Persistent logs**:
  - Run logs are buffered in the background instead of being rendered live; on completion they are shown once in
    `Recent` and saved automatically on success/failure to app-private `files/logs/` and `files/current.log`.
  - Logs page has `Recent` / `History` views; `Recent` shows the latest log (restored after app restart), `History`
    lists saved logs with `MM-DD HH:MM:SS` timestamps.
  - Every run ends with `Total time: xxxx ms` (`总耗时：xxxx ms` in the Chinese UI).
  - Copy, share, and clear actions.
- **COUI-style UI**: home shows the device model read from system Settings (e.g. `motorola edge 70 max`),
  kernel version (tap to copy), `Select manager`, and `Select exploit`.
- **Automatic cleanup**: after successful root, temporary files under `/data/local/tmp` are removed.
- **Temporary root**: reboot restores the original state; no boot/system/vendor partition is modified.
- **Small APK**: R8 code/resource shrinking and stripped exploit binaries reduce the release APK to about 5 MB.

## Supported Device

| Item | Value |
| --- | --- |
| Device | Motorola Edge 70 Max (`avr` / `avr_g`, XT2611-1) |
| Kernel | `6.12.58-android16-6-ga0924fec0959-ab16880834-4k` |
| Android | 17 (SDK 37) |
| Bootloader | Locked (no unlock required) |
| Privilege backend | Stellar (preferred) / Shizuku, `shell` uid 2000 |
| Groups | `uhid`, `readtracefs` (provided by Stellar / Shizuku) |
| Package | `com.motoroot` |
| Version | `1.0.0` (versionCode 1) |

## Exploit Chains

| ID | Chain | Upstream | Upstream License | Motorola adaptation |
| --- | --- | --- | --- | --- |
| `CVE-2026-99491` | LaudaRoot | [AwesomeHyper/CVE-2026-99491](https://github.com/AwesomeHyper/CVE-2026-99491) | MIT / GPL-2.0-only | Adapted to Motorola `6.12.58`, used with manager `late-load` |
| `CVE-2026-143204` | TCP UAR | [AwesomeHyper/CVE-2026-143204](https://github.com/AwesomeHyper/CVE-2026-143204) | GPL-2.0-only | Motorola symbols/profile; parked fd retained to avoid oops |
| `CVE-2026-99235` | tracefs hist | [AwesomeHyper/CVE-2026-99235](https://github.com/AwesomeHyper/CVE-2026-99235) | MPL-2.0 | Motorola 6.12.58 adaptation, KMI `android16-6.12` |
| `CVE-2026-145930` | kTLS Dirty Wrap | [AwesomeHyper/CVE-2026-145930](https://github.com/AwesomeHyper/CVE-2026-145930) | GPL-2.0-only | Page-cache write to `kheaders.ko`, init/modprobe domain load; supports 7 managers |
| `UNNUM-769c88155844` | Synthetic event OOB | [AwesomeHyper/UNNUM-769c88155844](https://github.com/AwesomeHyper/UNNUM-769c88155844) | MPL-2.0 | Self-contained B3 chain: uhid leak → PTE overwrite → static call keys → `ksud late-load`; `spray_b=64` and up to 12 retries |

### 145930 Adaptation Notes

- Uses the kTLS page-cache write primitive on `/system/bin/perfetto`, `/system/lib64/libLLVM_android.so`,
  runtime `libc.so`, `/system/bin/toybox`, and `/system/lib64/libbase.so`.
- A `system_app` process writes the patched `kernelsu.ko` into `/system/lib/modules/kheaders.ko` page cache and
  zeroes the original signature trailer at the end of the file.
- The init hook triggers a modprobe-domain `finit_module(..., "allow_shell=1", 0)`. This kernel has no
  `CONFIG_MODULE_FORCE_LOAD`, so `flags=1` fails with `-ENOEXEC`; the original module signature trailer must be
  removed to avoid `-EKEYREJECTED`.
- Includes a union symbol table covering all 7 managers (448 symbols); YukiSU uses a bundled fallback LKM.
- Writes `ksu_manager_appid` (and for BakaSU also patches `ksu_last_manager_appid` and manager-check functions) to
  fix managers showing "not rooted".

### 769c Adaptation Notes

- Self-contained B3 chain without 99163: uhid kmalloc leak (object size 9248), PTE spray, A1 oracle.
- Motorola offsets: static call keys, `selinux_state` (enforcing offset `0x9a0`), `empty_zero_page`
  (physical `0xc846f000`), `PHYS_OFFSET=0x80000000`, 1 MiB KASLR slide alignment.
- Automatically raises tracefs `buffer_size_kb` from 1410 to 16387 and restores it during cleanup; `spray_b=64`
  improves oracle hit rate, with up to 12 automatic retries (first-hit total time about 1.2 s in testing).

## Supported Managers

| Manager | Package | ksud | Notes |
| --- | --- | --- | --- |
| KernelSU | `me.weishu.kernelsu` | `libksud.so` | Official KernelSU 3.x |
| KernelSU Next | `com.rifsxd.ksunext` | `libksud.so` | KernelSU Next 3.x |
| FinaSU | `me.yuki.fina` | `libksud.so` | FinaSU 2.x |
| BakaSU | `com.resukisu.resukisu` | `libksud.so` | BakaSU 1.x |
| SukiSU Ultra | `com.sukisu.ultra` | `libtqqfthevwb.so` | SukiSU Ultra 4.x |
| YukiSU | `org.rouyashiki.yukisu` | `libksud.so` | YukiSU 1.9.x |
| SukiSU Nova | `com.sukisu.nova` | `liblaapkjdiji.so` | SukiSU Nova 3.x |

> MotoRoot does not bundle manager APKs; install the manager separately. The YukiSU fallback LKM is extracted from
> the currently installed YukiSU manager and is used only when its ksud lacks `debug extract-binary`; its copyright
> belongs to the YukiSU upstream project.

## Usage

1. Install and start Stellar (or Shizuku) and grant permission to MotoRoot. The Stellar service can be started from shell:
   ```sh
   dir=$(dirname $(pm path roro.stellar.manager | cut -d: -f2))/lib/arm64
   nohup $dir/libstellar.so >/dev/null 2>&1 </dev/null &
   ```
2. Open **MotoRoot**, select a manager and exploit (default: `CVE-2026-145930`).
3. Tap **Start Root**. On success the button shows green **Rooted**, temporary files under `/data/local/tmp` are
   cleaned, and the selected manager is launched automatically.
4. Check `Recent` / `History` in the Logs tab. History timestamps use `MM-DD HH:MM:SS`; each run ends with
   `Total time: xxxx ms`.
5. Reboot to remove temporary root; run again after reboot.

> 145930 briefly replaces page-cache contents of `perfetto` / `toybox` / `libbase.so` / runtime `libc.so` and restores
> them afterward. 769c temporarily raises tracefs `buffer_size_kb` from 1410 to 16387 and restores it during cleanup.
> Do not power off or force-stop the app while an exploit is running.

## Build

### Requirements

- JDK 17+ (Termux: `openjdk-21`)
- Android SDK Platform 37, Build-Tools 37.0.0
- Gradle Wrapper included in the repository (`./gradlew`)

### Build APK

```sh
# from repository root
./gradlew :app:assembleRelease
# output: app/build/outputs/apk/release/app-release.apk
```

- `app/stellarroot.jks` is a development signing key bundled in the repository (passwords in `app/build.gradle.kts`)
  to keep update signatures consistent; replace it with your own key for production distribution.
- `local.properties` is not committed. Create it with your SDK path or set `ANDROID_HOME` / `ANDROID_SDK_ROOT`.
- On Termux or non-standard environments, if aapt2 is unavailable, pass
  `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2`.
- Prebuilt `app/src/main/jniLibs/` and `app/src/main/assets/` are included, so building the APK does not require the NDK.
- Release builds enable R8 (`isMinifyEnabled = true` / `isShrinkResources = true`); static exploit binaries in
  `jniLibs` are stripped with `llvm-strip --strip-all` to reduce APK size.

### Rebuilding Exploit Binaries (Optional)

Exploit sources live under `exploit-src/`:

- `cve145930`: `runner.c` / `dwpatch.c` / `ko_patch.c` / `sysapp_copy.c` are built with Zig musl; `domain_pivot` and
  `init_hook` payloads use clang freestanding. Example:
  ```sh
  zig cc -target aarch64-linux-musl -static -O2 -o runner runner.c
  zig cc -target aarch64-linux-musl -static -O2 -o dwpatch dwpatch.c
  zig cc -target aarch64-linux-musl -static -O2 -o ko_patch ko_patch_main.c ko_patch.c
  ```
- `cve769c`: build `b3_769c_moto.c` with Zig musl:
  ```sh
  zig cc -target aarch64-linux-musl -static -O2 -o libcve769c.so b3_769c_moto.c
  ```
- `cve143204` and `cve99235`: see `exploit-src/cve143204` and `exploit-src/cve99235` (Rust part uses Cargo).

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── stellarroot.jks
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/motoroot/          # MainActivity / Model / Runner / Privileged
│       ├── assets/                     # exploit profiles, 145930 payloads, fallback LKM
│       ├── jniLibs/arm64-v8a/          # prebuilt stripped exploit binaries
│       └── res/
├── exploit-src/                        # Motorola-adapted exploit sources
│   ├── cve143204/
│   ├── cve145930/
│   ├── cve769c/
│   └── cve99235/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── LICENSE
├── THIRD_PARTY_NOTICES.md
├── README.md                           # English (default)
└── README.zh-CN.md                     # 简体中文
```

## Changelog

- **1.0.0**: package renamed to `com.motoroot`; version reset to `1.0.0`; default exploit changed to
  `CVE-2026-145930`; R8 code/resource shrinking and stripped static exploit binaries reduce APK size dramatically;
  About/licenses page now has clickable upstream links, duplicate entries removed, and manager licenses/links added;
  GitHub repository rebuilt.
- **1.0.19**: 145930 uses background `SettingsService` trigger (no Settings UI); manager launch uses
  `force-stop` + `resolve-activity` + `am start -n`; 769c `spray_b=64` with up to 12 retries; background log
  buffering, `Recent`/`History`, `MM-DD HH:MM:SS` timestamps, total time in ms; device model from Settings,
  kernel tap-to-copy, `Select exploit` title; cleanup of `/data/local/tmp` after success.
- **1.0.16**: fixed manager showing "not rooted" under 145930 (write manager appid, BakaSU-specific checks,
  force-stop before launch).
- **1.0.14**: added YukiSU fallback LKM, 7-manager support, union symbol table (448 symbols).
- **1.0.10**: added `UNNUM-769c88155844` B3 chain with automatic retries.
- **1.0.8**: added `CVE-2026-145930` kTLS Dirty Wrap chain.
- **1.0.7**: fixed 143204 KASLR race and process-exit oops.

## Upstream & Credits

This project builds on the following public research, tools, and open-source projects. Thanks to all upstream authors:

### Exploit Research

| Project | Link | License |
| --- | --- | --- |
| LaudaRoot exploit | <https://github.com/AwesomeHyper/CVE-2026-99491> | MIT (LaudaRoot) / GPL-2.0-only (CVE-2026-99491 port) |
| CVE-2026-143204 | <https://github.com/AwesomeHyper/CVE-2026-143204> | GPL-2.0-only |
| CVE-2026-99235 | <https://github.com/AwesomeHyper/CVE-2026-99235> | MPL-2.0 |
| CVE-2026-145930 | <https://github.com/AwesomeHyper/CVE-2026-145930> | GPL-2.0-only |
| UNNUM-769c88155844 | <https://github.com/AwesomeHyper/UNNUM-769c88155844> | MPL-2.0 |

### UI, Privilege APIs, and Root Managers

| Project | Link | License |
| --- | --- | --- |
| COUI-Kit 17.0.3 | <https://github.com/ItosEO/COUI-Kit> | MPL-2.0 |
| Stellar-API 1.0.3 | <https://github.com/roro2239/Stellar-API> | MPL-2.0 (modifications) / Apache-2.0 (Shizuku upstream) |
| Shizuku API 13.1.5 | <https://github.com/RikkaApps/Shizuku-API> | MIT |
| KernelSU | <https://github.com/tiann/KernelSU> | GPL-3.0 |
| KernelSU Next | <https://github.com/KernelSU-Next/KernelSU-Next> | GPL-3.0 |
| FinaSU | <https://github.com/LyraVoid/FinaSU> | GPL-3.0 |
| BakaSU | <https://github.com/Baka-SU/BakaSU> | GPL-3.0 |
| SukiSU Ultra | <https://github.com/SukiSU-Ultra/SukiSU-Ultra> | GPL-3.0 |
| YukiSU | <https://github.com/Rouyashiki/YukiSU> | GPL-3.0 |
| SukiSU Nova | <https://github.com/SukiSU-Nova/SukiSU-Nova> | GPL-3.0 |

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the full third-party notice list.

## License

MotoRoot's own code is licensed under the [MIT License](LICENSE). Integrated upstream exploit code, manager
binaries/LKMs, UI libraries, and Shizuku/Stellar components remain subject to their respective upstream licenses.
When redistributing, keep this README, LICENSE, and THIRD_PARTY_NOTICES.md and comply with upstream licenses.

## Disclaimer

This project is for security research, vulnerability validation, and learning on your own devices only. Do not use
it on devices you do not own or for illegal purposes. You are responsible for any device damage, data loss, or legal
risk caused by using this project. Kernel exploits may cause reboots, panics, or temporary instability; back up your
data and keep recovery options available.
