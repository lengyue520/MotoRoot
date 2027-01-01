package com.motoroot

enum class ManagerKind(val label: String, val pkg: String, val manager: String, val note: String) {
    KERNELSU("KernelSU", "me.weishu.kernelsu", "kernelsu", "官方 KernelSU"),
    FINASU("FinaSU", "me.yuki.fina", "finasu", "FinaSU（ksud: libsud.so）"),
    NEXT("KernelSU Next", "com.rifsxd.ksunext", "next", "KernelSU Next"),
    BAKASU("BakaSU", "com.resukisu.resukisu", "bakasu", "BakaSU"),
    SUKISU("SukiSU Ultra", "com.sukisu.ultra", "sukisu", "SukiSU Ultra"),
    YUKISU("YukiSU", "org.rouyashiki.yukisu", "yukisu", "YukiSU"),
    NOVA("SukiSU Nova", "com.sukisu.nova", "nova", "SukiSU Nova"),
}

enum class ExploitKind(val label: String) {
    LAUDAROOT("CVE-2026-99491"),
    CVE143204("CVE-2026-143204"),
    CVE99235("CVE-2026-99235"),
    CVE145930("CVE-2026-145930"),
    UNNUM769C("UNNUM-769c88155844"),
    UNSUPPORTED("未匹配当前内核"),
}

object Model {
    const val KERNEL_MOTO = "6.12.58-android16-6-ga0924fec0959-ab16880834-4k"
    const val KERNEL_LINK_BASE = 0xffffffc080000000UL
    const val SLIDE_MIN = 0xf8fe00000UL
    const val SLIDE_MAX = 0x2eafa00000UL

    val realManagers: List<ManagerKind> = ManagerKind.entries

    fun managerChoices(): List<ManagerKind> = realManagers

    fun exploitChoices(): List<ExploitKind> = ExploitKind.entries.filter { it != ExploitKind.UNSUPPORTED }

    fun autoDetectExploit(kernelVersion: String): ExploitKind = when (kernelVersion) {
        KERNEL_MOTO -> ExploitKind.CVE145930
        else -> ExploitKind.UNSUPPORTED
    }

    fun laudaRootCommand(nativeDir: String): Array<String> =
        arrayOf("$nativeDir/liblaudaroot.so", "6", "6", "48", "1")

    fun laudaRootLeakCommand(nativeDir: String): Array<String> =
        arrayOf("$nativeDir/liblaudaroot.so", "6", "1", "48", "0")

    fun laudaRootStageScript(pkg: String): String = """
#!/system/bin/sh
echo "[ksu] start uid=${'$'}(id -u) selinux=${'$'}(getenforce)"
PKG='$pkg'
APK=${'$'}(pm path "${'$'}PKG" 2>/dev/null | head -1 | cut -d: -f2)
KSUD=''
if [ -n "${'$'}APK" ]; then
  DIR=${'$'}(dirname "${'$'}APK")
  for NAME in libksud.so libsud.so libksud_universal.so liblaapkjdiji.so; do
    if [ -x "${'$'}DIR/lib/arm64/${'$'}NAME" ]; then KSUD="${'$'}DIR/lib/arm64/${'$'}NAME"; break; fi
  done
fi
[ -x "${'$'}KSUD" ] || KSUD=${'$'}(find /data/app -path "*${'$'}{PKG}*/lib/arm64/libksud.so" 2>/dev/null | head -1)
[ -x "${'$'}KSUD" ] || KSUD=/data/local/tmp/ksud
[ -x "${'$'}KSUD" ] || KSUD=/data/adb/ksu/bin/ksud
if [ ! -x "${'$'}KSUD" ]; then echo '[ksu] ksud missing'; exit 1; fi
echo "[ksu] ksud=${'$'}KSUD version=${'$'}("${'$'}KSUD" --version 2>&1 | head -1)"
"${'$'}KSUD" late-load --kmi android16-6.12 --allow-shell --package-name "${'$'}PKG"
echo "[ksu] late-load rc=${'$'}?"
i=0
while [ ${'$'}i -lt 50 ]; do
  grep -q '^kernelsu ' /proc/modules && break
  i=${'$'}((i+1)); sleep 0.1
done
if grep -q '^kernelsu ' /proc/modules; then echo KSU_LOADED; else echo KSU_MISSING; fi
echo 1 > /sys/fs/selinux/enforce 2>/dev/null
echo "[ksu] enforce=${'$'}(getenforce)"
""".trimStart()
}
