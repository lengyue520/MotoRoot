# Third-Party Notices

[English](THIRD_PARTY_NOTICES.md) | **简体中文**

MotoRoot 自有代码采用 MIT License（见 [LICENSE](LICENSE)）。以下上游组件/研究代码按各自许可提供，
本项目仅做 Motorola Edge 70 Max（avr / 6.12.58 ga0924fec）适配与集成：

| 组件 | 上游 | 许可 | 说明 |
| --- | --- | --- | --- |
| LaudaRoot exploit | https://github.com/AwesomeHyper/CVE-2026-99491 | MIT / GPL-2.0-only | `liblaudaroot.so` 与 99491 适配 |
| CVE-2026-143204 | https://github.com/AwesomeHyper/CVE-2026-143204 | GPL-2.0-only | `libcve143204_moto.so`、profile |
| CVE-2026-99235 | https://github.com/AwesomeHyper/CVE-2026-99235 | MPL-2.0 | `libcve99235.so`、profile |
| CVE-2026-145930 | https://github.com/AwesomeHyper/CVE-2026-145930 | GPL-2.0-only | `libcve145930_*.so`、payload、`ko_patch` |
| UNNUM-769c88155844 | https://github.com/AwesomeHyper/UNNUM-769c88155844 | MPL-2.0 | `libcve769c.so` |
| COUI-Kit 17.0.3 | https://github.com/ItosEO/COUI-Kit | MPL-2.0 | Compose UI 组件 |
| Stellar-API 1.0.3 | https://github.com/roro2239/Stellar-API | MPL-2.0 / Apache-2.0 | 权限后端 API（修改部分 MPL-2.0，原 Shizuku 部分 Apache-2.0） |
| Shizuku API 13.1.5 | https://github.com/RikkaApps/Shizuku-API | MIT | 权限 API |
| KernelSU | https://github.com/tiann/KernelSU | GPL-3.0 | 用户自行安装的管理器，不随 APK 分发 |
| KernelSU Next | https://github.com/KernelSU-Next/KernelSU-Next | GPL-3.0 | 同上 |
| FinaSU | https://github.com/LyraVoid/FinaSU | GPL-3.0 | 同上 |
| BakaSU | https://github.com/Baka-SU/BakaSU | GPL-3.0 | 同上 |
| SukiSU Ultra | https://github.com/SukiSU-Ultra/SukiSU-Ultra | GPL-3.0 | 同上 |
| YukiSU | https://github.com/Rouyashiki/YukiSU | GPL-3.0 | 145930 fallback LKM 来自已安装的 YukiSU 管理器，版权归上游 |
| SukiSU Nova | https://github.com/SukiSU-Nova/SukiSU-Nova | GPL-3.0 | 用户自行安装的管理器，不随 APK 分发 |

如上游许可或归属有更新，以各上游仓库中的 LICENSE / NOTICE 为准。
