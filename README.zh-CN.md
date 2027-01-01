# MotoRoot

[English](README.md) | **简体中文**

[![Android](https://img.shields.io/badge/Android-17%20%2F%20API%2037-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.09-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Release](https://img.shields.io/badge/Release-1.0.0-blue)](../../releases)
[![GitHub](https://img.shields.io/badge/GitHub-lengyue520%2FMotoRoot-181717?logo=github&logoColor=white)](https://github.com/lengyue520/MotoRoot)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

MotoRoot 是针对 **Motorola Edge 70 Max（avr）** 的临时 Root 工具，适配内核
`6.12.58-android16-6-ga0924fec0959-ab16880834-4k`（Android 17 / SDK 37，锁 Bootloader、user 构建）。
它把多条公开研究链路的 Motorola 适配版集成到一个 App 中，通过 Stellar / Shizuku 以 `shell` 身份执行，
在**不刷机、不持久化修改系统分区**的前提下加载 KernelSU 系列 LKM，获得本次开机有效的 Root。

> 仅限自有设备的研究与学习使用。内核漏洞利用存在导致设备崩溃、重启或数据丢失的风险；请先备份重要数据。

## 功能特性

- **5 条 Motorola 专用漏洞链路**：默认预选 `CVE-2026-145930`（最稳），可在菜单中切换。
- **7 个已安装 ksud 管理器适配**：KernelSU、KernelSU Next、FinaSU、BakaSU、SukiSU Ultra、YukiSU、SukiSU Nova。
- **145930 管理器 Root 状态修复**：加载前写入 `ksu_manager_appid` / BakaSU 管理器判定补丁；成功后先 `force-stop`，再用 `resolve-activity` + `am start -n` 自动打开对应管理器，避免管理器显示“未安装 / 未 Root”或停留在旧状态。
- **145930 不打开设置界面**：使用后台 `com.android.settings/.SettingsService` 拉起 system_app 进程；仅在服务触发失败时回退到 Settings Activity。
- **持久化运行日志**：
  - 运行期间日志在后台缓冲，不实时渲染前台；完成后一次性显示到 `最近` 并自动保存成功/失败日志到 App 私有目录 `files/logs/` 与 `files/current.log`。
  - 日志页提供 `最近` / `历史` 两个视图；`最近` 显示最近一条日志（App 重启后仍可恢复），`历史` 列表显示 `MM-DD HH:MM:SS` 时间。
  - 每次运行末尾输出 `总耗时：xxxx ms`。
  - 支持复制、分享、清空。
- **COUI 风格界面**：主页显示从系统设置读取的设备型号（如 `motorola edge 70 max`）、内核版本（单击复制）、`选择管理器` 与 `选择漏洞`。
- **运行后清理**：Root 成功后自动删除 `/data/local/tmp` 中释放的临时文件。
- **临时 Root**：重启后恢复原状，不修改 boot / system / vendor 分区。

## 支持设备

| 项目 | 值 |
| --- | --- |
| 设备 | Motorola Edge 70 Max（`avr` / `avr_g`，XT2611-1） |
| 内核 | `6.12.58-android16-6-ga0924fec0959-ab16880834-4k` |
| Android | 17（SDK 37） |
| Bootloader | 锁定（无需解锁） |
| 权限后端 | Stellar（优先）/ Shizuku，`shell` uid 2000 |
| 权限组 | `uhid`、`readtracefs`（Stellar / Shizuku 提供） |
| 包名 | `com.motoroot` |

## 漏洞链路

| 编号 | 链路 | 上游 | 上游许可 | Motorola 适配说明 |
| --- | --- | --- | --- | --- |
| `CVE-2026-99491` | LaudaRoot | [LaudaRoot exploit](https://github.com/AwesomeHyper/CVE-2026-99491) | MIT / GPL-2.0-only | 适配 Motorola `6.12.58`，配合管理器 `late-load` |
| `CVE-2026-143204` | TCP UAR | [AwesomeHyper/CVE-2026-143204](https://github.com/AwesomeHyper/CVE-2026-143204) | GPL-2.0-only | 适配 Motorola 符号与 profile，成功后保留 fd 避免 oops |
| `CVE-2026-99235` | tracefs hist | [AwesomeHyper/CVE-2026-99235](https://github.com/AwesomeHyper/CVE-2026-99235) | MPL-2.0 | 适配 Motorola 6.12.58，KMI `android16-6.12` |
| `CVE-2026-145930` | kTLS Dirty Wrap | [AwesomeHyper/CVE-2026-145930](https://github.com/AwesomeHyper/CVE-2026-145930) | GPL-2.0-only | 页缓存写 `kheaders.ko`，init/modprobe 域加载补丁 LKM；支持 7 个管理器 |
| `UNNUM-769c88155844` | 合成事件 OOB | [AwesomeHyper/UNNUM-769c88155844](https://github.com/AwesomeHyper/UNNUM-769c88155844) | MPL-2.0 | B3 自包含链：uhid 泄漏 → PTE 覆盖 → 静态调用键 → `ksud late-load`；`spray_b=64`，oracle 自动重试最多 12 次 |

### 145930 适配要点

- kTLS 页缓存写原语写入 `/system/bin/perfetto`、`/system/lib64/libLLVM_android.so`、运行时 `libc.so`、
  `/system/bin/toybox`、`/system/lib64/libbase.so`。
- system_app 域把补丁后的 `kernelsu.ko` 写入 `/system/lib/modules/kheaders.ko` 页缓存并清零尾页签名尾标；通过 `SettingsService` 后台服务触发，无需打开设置 App。
- init hook → modprobe 域 `finit_module(..., "allow_shell=1", 0)` 加载；该内核无 `CONFIG_MODULE_FORCE_LOAD`，
  因此必须使用 `flags=0`，并移除原模块签名尾标避免 `-EKEYREJECTED`。
- 支持 7 个管理器的并集符号表（448 个符号），YukiSU 使用内置 fallback LKM。
- 写入 `ksu_manager_appid`（BakaSU 额外写入 `ksu_last_manager_appid` 并修补 `is_manager` / `ksu_is_manager_uid` / `ksu_is_manager_appid` / `ksu_has_manager`），修复管理器显示未 Root。

### 769c 适配要点

- B3 自包含链，不依赖 99163 泄漏：uhid kmalloc 泄漏（对象大小 9248）、PTE 喷射、A1 oracle。
- Motorola 偏移：`ksu_manager_appid`/静态调用键、`selinux_state`（enforcing 偏移 `0x9a0`）、`empty_zero_page`（物理 `0xc846f000`）、
  `PHYS_OFFSET=0x80000000`、KASLR slide 1 MiB 对齐。
- 自动把 `buffer_size_kb` 从 1410 提升到 16387 并在清理时恢复；`spray_b=64` 提高 oracle 命中率，未命中时 App 自动重试最多 12 次（实测首次命中总耗时约 1.2 s）。

## 支持的管理器

| 管理器 | 包名 | ksud | 说明 |
| --- | --- | --- | --- |
| KernelSU | `me.weishu.kernelsu` | `libksud.so` | 官方 KernelSU 3.x |
| KernelSU Next | `com.rifsxd.ksunext` | `libksud.so` | KernelSU Next 3.x |
| FinaSU | `me.yuki.fina` | `libksud.so` | FinaSU 2.x |
| BakaSU | `com.resukisu.resukisu` | `libksud.so` | BakaSU 1.x |
| SukiSU Ultra | `com.sukisu.ultra` | `libtqqfthevwb.so` | SukiSU Ultra 4.x |
| YukiSU | `org.rouyashiki.yukisu` | `libksud.so` | YukiSU 1.9.x（新装管理器） |
| SukiSU Nova | `com.sukisu.nova` | `liblaapkjdiji.so` | SukiSU Nova 3.x |

> MotoRoot 不内置管理器 APK；需要先在设备上安装对应管理器。YukiSU 的 fallback LKM 来自当前已安装 YukiSU 管理器，
> 仅用于其 ksud 不支持 `debug extract-binary` 时保持 145930 兼容；其版权归 YukiSU 上游所有。
> 当前真机已验证 145930 下 KernelSU、YukiSU、BakaSU 的管理器 Root 状态，以及 769c 下 BakaSU/KernelSU Next 自动打开管理器；
> 其余管理器均使用相同的 `ksu_manager_appid` / `ksud late-load` 机制，并已检查 ksud 与 `late-load --kmi android16-6.12` 支持。

## 使用方式

1. 安装并启动 Stellar（或 Shizuku），确保 App 获得授权；Stellar 服务可由 shell 启动：
   ```sh
   dir=$(dirname $(pm path roro.stellar.manager | cut -d: -f2))/lib/arm64
   nohup $dir/libstellar.so >/dev/null 2>&1 </dev/null &
   ```
2. 打开 **MotoRoot**，在主页选择管理器与漏洞（默认 `CVE-2026-145930`）。
3. 点击 **开始越狱**，等待执行完成。成功后按钮显示绿色 **已Root**，并自动清理 `/data/local/tmp` 临时文件、启动所选管理器。
4. 在日志页查看 `最近` / `历史` 日志；历史时间格式为 `MM-DD HH:MM:SS`，末尾包含 `总耗时：xxxx ms`。
5. 重启设备后 Root 失效，重新运行即可。

> 注意：145930 会短暂把 `perfetto` / `toybox` / `libbase.so` / 运行时 `libc.so` 的页缓存替换为载荷并在完成后恢复；
> 769c 会临时把 tracefs `buffer_size_kb` 从 1410 提升到 16387 并在清理时恢复。请勿在运行过程中断电或强制结束进程。

## 构建

### 环境

- JDK 17+（Termux 上可用 `openjdk-21`）
- Android SDK Platform 37、Build-Tools 37.0.0
- 项目自带 Gradle Wrapper（`./gradlew`）

### 构建 APK

```sh
# 在仓库根目录执行
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

- `app/stellarroot.jks` 是仓库自带的开发签名密钥（密码见 `app/build.gradle.kts`），用于保持覆盖安装签名一致；正式分发请替换为自己的密钥。
- `local.properties` 不随仓库提交，请按本机 SDK 路径自行创建，或设置 `ANDROID_HOME` / `ANDROID_SDK_ROOT`。
- 在 Termux 等非标准环境构建时，如 aapt2 不可用，可通过 `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2` 指定。
- 仓库已包含预编译的 `app/src/main/jniLibs/` 与 `app/src/main/assets/`，仅构建 APK 不需要 NDK。
- Release 构建开启 R8 (`isMinifyEnabled = true` / `isShrinkResources = true`)；`jniLibs` 中的静态漏洞二进制已剥离符号（`llvm-strip --strip-all`），可显著减小 APK 体积。

### 重新编译漏洞二进制（可选）

漏洞源码位于 `exploit-src/`：

- `cve145930`：`runner.c` / `dwpatch.c` / `ko_patch.c` / `sysapp_copy.c` 使用 Zig musl 静态编译；`domain_pivot`、`init_hook` 使用 clang freestanding 编译。
  示例：
  ```sh
  zig cc -target aarch64-linux-musl -static -O2 -o runner runner.c
  zig cc -target aarch64-linux-musl -static -O2 -o dwpatch dwpatch.c
  zig cc -target aarch64-linux-musl -static -O2 -o ko_patch ko_patch_main.c ko_patch.c
  ```
- `cve769c`：`b3_769c_moto.c` 使用 Zig musl 静态编译：
  ```sh
  zig cc -target aarch64-linux-musl -static -O2 -o libcve769c.so b3_769c_moto.c
  ```
- `cve143204`、`cve99235`：见 `exploit-src/cve143204` 与 `exploit-src/cve99235` 源码（Rust 部分使用 Cargo）。

## 项目结构

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── stellarroot.jks
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/stellar/root/      # MainActivity / Model / Runner / Privileged
│       ├── assets/                     # 漏洞 profile、145930 payload、fallback LKM
│       ├── jniLibs/arm64-v8a/          # 预编译漏洞二进制
│       └── res/
├── exploit-src/                        # 各漏洞链路 Motorola 适配源码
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
└── README.md
```

## 更新日志

- **1.0.0**：包名更换为 `com.motoroot`；版本号重置为 `1.0.0`；默认漏洞改为 `CVE-2026-145930`；开启 R8 代码压缩/资源压缩并剥离静态漏洞二进制符号，APK 体积大幅缩小；关于页开放源代码许可改为可点击上游链接、合并重复条目并补充管理器许可证与链接；GitHub 仓库重建。
- **1.0.19**：145930 改用后台 `SettingsService` 触发（不打开设置界面）；管理器启动改为 `force-stop` + `resolve-activity` + `am start -n`；769c `spray_b=64`、最多 12 次自动重试；日志后台缓冲、`最近`/`历史`、`MM-DD HH:MM:SS`、总耗时 ms；首页读取设置型号、内核单击复制、`选择漏洞` 标题；Root 成功后清理 `/data/local/tmp`。
- **1.0.16**：修复 145930 下管理器显示未 Root（写入 manager appid，BakaSU 特殊判定补丁，force-stop 后启动）。
- **1.0.14**：新增 YukiSU fallback LKM、7 管理器适配与并集符号表（448 个符号）。
- **1.0.10**：新增 `UNNUM-769c88155844` B3 链与自动重试。
- **1.0.8**：新增 `CVE-2026-145930` kTLS Dirty Wrap 链。
- **1.0.7**：修复 143204 KASLR 竞态与进程退出 oops。

## 上游与致谢

本项目建立在以下公开研究、工具和开源项目之上，感谢所有上游作者：

### 漏洞研究

| 项目 | 链接 | 许可 |
| --- | --- | --- |
| LaudaRoot exploit | <https://github.com/AwesomeHyper/CVE-2026-99491> | MIT（LaudaRoot）/ GPL-2.0-only（CVE-2026-99491 移植） |
| CVE-2026-143204 | <https://github.com/AwesomeHyper/CVE-2026-143204> | GPL-2.0-only |
| CVE-2026-99235 | <https://github.com/AwesomeHyper/CVE-2026-99235> | MPL-2.0 |
| CVE-2026-145930 | <https://github.com/AwesomeHyper/CVE-2026-145930> | GPL-2.0-only |
| UNNUM-769c88155844 | <https://github.com/AwesomeHyper/UNNUM-769c88155844> | MPL-2.0 |

### 界面、权限与 Root 管理器

| 项目 | 链接 | 许可 |
| --- | --- | --- |
| COUI-Kit 17.0.3 | <https://github.com/ItosEO/COUI-Kit> | MPL-2.0 |
| Stellar-API 1.0.3 | <https://github.com/roro2239/Stellar-API> | MPL-2.0（修改部分）/ Apache-2.0（Shizuku 上游） |
| Shizuku API 13.1.5 | <https://github.com/RikkaApps/Shizuku-API> | MIT |
| KernelSU | <https://github.com/tiann/KernelSU> | GPL-3.0 |
| KernelSU Next | <https://github.com/KernelSU-Next/KernelSU-Next> | GPL-3.0 |
| FinaSU | <https://github.com/LyraVoid/FinaSU> | GPL-3.0 |
| BakaSU | <https://github.com/Baka-SU/BakaSU> | GPL-3.0 |
| SukiSU Ultra | <https://github.com/SukiSU-Ultra/SukiSU-Ultra> | GPL-3.0 |
| YukiSU | <https://github.com/Rouyashiki/YukiSU> | GPL-3.0 |
| SukiSU Nova | <https://github.com/SukiSU-Nova/SukiSU-Nova> | GPL-3.0 |

更完整的第三方组件与许可说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可

MotoRoot 自有代码采用 [MIT License](LICENSE)。仓库中集成的上游漏洞代码、管理器二进制/LKM、界面库与
Shizuku/Stellar 组件仍受其各自上游许可约束；再分发时请保留本 README、LICENSE 与 THIRD_PARTY_NOTICES.md，
并遵守相应上游许可。

## 免责声明

本项目仅用于安全研究、漏洞验证与自有设备学习。请勿用于未经授权的设备或非法用途。使用本项目造成的任何
设备损坏、数据丢失或法律风险由使用者自行承担。内核漏洞利用可能导致设备重启、panic 或暂时不稳定；
请确保已备份数据并具备恢复手段。
