# Third-Party Notices

**English** | [简体中文](THIRD_PARTY_NOTICES.zh-CN.md)

MotoRoot's own code is licensed under the MIT License (see [LICENSE](LICENSE)). The following upstream components
and research code are provided under their respective licenses; this project only adapts and integrates them for the
Motorola Edge 70 Max (avr / 6.12.58 ga0924fec):

| Component | Upstream | License | Notes |
| --- | --- | --- | --- |
| LaudaRoot exploit | https://github.com/AwesomeHyper/CVE-2026-99491 | MIT / GPL-2.0-only | `liblaudaroot.so` and CVE-2026-99491 adaptation |
| CVE-2026-143204 | https://github.com/AwesomeHyper/CVE-2026-143204 | GPL-2.0-only | `libcve143204_moto.so`, profile |
| CVE-2026-99235 | https://github.com/AwesomeHyper/CVE-2026-99235 | MPL-2.0 | `libcve99235.so`, profile |
| CVE-2026-145930 | https://github.com/AwesomeHyper/CVE-2026-145930 | GPL-2.0-only | `libcve145930_*.so`, payloads, `ko_patch` |
| UNNUM-769c88155844 | https://github.com/AwesomeHyper/UNNUM-769c88155844 | MPL-2.0 | `libcve769c.so` |
| COUI-Kit 17.0.3 | https://github.com/ItosEO/COUI-Kit | MPL-2.0 | Compose UI components |
| Stellar-API 1.0.3 | https://github.com/roro2239/Stellar-API | MPL-2.0 / Apache-2.0 | Privilege backend API (modifications MPL-2.0, original Shizuku parts Apache-2.0) |
| Shizuku API 13.1.5 | https://github.com/RikkaApps/Shizuku-API | MIT | Privilege API |
| KernelSU | https://github.com/tiann/KernelSU | GPL-3.0 | User-installed manager, not bundled in APK |
| KernelSU Next | https://github.com/KernelSU-Next/KernelSU-Next | GPL-3.0 | Same as above |
| FinaSU | https://github.com/LyraVoid/FinaSU | GPL-3.0 | Same as above |
| BakaSU | https://github.com/Baka-SU/BakaSU | GPL-3.0 | Same as above |
| SukiSU Ultra | https://github.com/SukiSU-Ultra/SukiSU-Ultra | GPL-3.0 | Same as above |
| YukiSU | https://github.com/Rouyashiki/YukiSU | GPL-3.0 | 145930 fallback LKM comes from the installed YukiSU manager; copyright belongs to upstream |
| SukiSU Nova | https://github.com/SukiSU-Nova/SukiSU-Nova | GPL-3.0 | User-installed manager, not bundled in APK |

If upstream licenses or attribution change, the LICENSE / NOTICE files in each upstream repository prevail.
