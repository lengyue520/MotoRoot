package com.motoroot

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.system.Os
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.ProvideCouiTopAppBarBlur
import com.itos.coui.topappbar.TopAppBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import roro.stellar.Stellar
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("主页", Icons.Filled.Home),
    LOGS("日志", Icons.Filled.Notes),
    ABOUT("关于", Icons.Filled.Info),
}

private enum class LogsMode { RECENT, HISTORY, DETAIL }

private data class HistoryLog(
    val timestamp: String,
    val file: File,
    val success: Boolean,
    val content: String,
)

class MainActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("motoroot", MODE_PRIVATE) }

    private var binderReady by mutableStateOf(false)
    private var authorized by mutableStateOf(false)
    private var backendLabel by mutableStateOf("未连接")
    private var stellarRunning by mutableStateOf(false)
    private var shizukuRunning by mutableStateOf(false)
    private var stellarGranted by mutableStateOf(false)
    private var shizukuGranted by mutableStateOf(false)

    private var exploit by mutableStateOf(ExploitKind.UNSUPPORTED)
    private var manager by mutableStateOf(ManagerKind.KERNELSU)
    private var kernelVersion by mutableStateOf("")
    private var deviceModel by mutableStateOf("")
    private var deviceIdentity by mutableStateOf("")
    private var selinuxText by mutableStateOf("Unknown")
    private var ksuActive by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private var runFailed by mutableStateOf(false)
    private var tab by mutableStateOf(AppTab.HOME)
    private var showAboutLicenses by mutableStateOf(false)
    private var logsMode by mutableStateOf(LogsMode.RECENT)
    private var historyLogs by mutableStateOf<List<HistoryLog>>(emptyList())
    private var selectedHistory by mutableStateOf<HistoryLog?>(null)

    private var installedPackages by mutableStateOf<Set<String>>(emptySet())
    private var installedLoaded by mutableStateOf(false)

    private val logs = mutableStateListOf<String>()
    private val pendingLogs = ArrayList<String>()
    private val runLogBuffer = ArrayList<String>()
    private var collectingRunLog = false
    private val logLock = Any()
    private var logFlushScheduled = false

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQ_AUTH) onPermissionResult(result == PackageManager.PERMISSION_GRANTED)
    }
    private val stellarPermissionListener = Stellar.OnRequestPermissionResultListener { code, allowed, _ ->
        if (code == REQ_AUTH) onPermissionResult(allowed)
    }
    private val binderListener = Shizuku.OnBinderReceivedListener {
        refreshAuth()
        refreshDeviceState()
    }
    private val stellarBinderListener = Stellar.OnBinderReceivedListener {
        refreshAuth()
        refreshDeviceState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)

        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Stellar.addRequestPermissionResultListener(stellarPermissionListener)
        Stellar.addBinderReceivedListenerSticky(stellarBinderListener)

        kernelVersion = runCatching { Os.uname().release }.getOrDefault("unknown")
        deviceModel = runCatching {
            Settings.Global.getString(contentResolver, Settings.Global.DEVICE_NAME)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: Build.MODEL
        deviceIdentity = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} ${Build.DEVICE} ${Build.PRODUCT}".uppercase()

        val savedManager = prefs.getString("manager", null)
        val savedManagerKind = runCatching { ManagerKind.valueOf(savedManager ?: "") }.getOrDefault(ManagerKind.KERNELSU)
        val choices = Model.managerChoices()
        manager = if (savedManagerKind in choices) savedManagerKind else choices.first()

        val autoExploit = Model.autoDetectExploit(kernelVersion)
        val savedExploit = prefs.getString("exploit", null)
        val savedExploitKind = runCatching { ExploitKind.valueOf(savedExploit ?: "") }.getOrNull()
        val migratedDefault = prefs.getBoolean("exploit_default_145930", false)
        if (!migratedDefault && autoExploit == ExploitKind.CVE145930) {
            exploit = ExploitKind.CVE145930
            prefs.edit()
                .putString("exploit", ExploitKind.CVE145930.name)
                .putBoolean("exploit_default_145930", true)
                .apply()
        } else {
            exploit = savedExploitKind?.takeIf { it != ExploitKind.UNSUPPORTED } ?: autoExploit
        }
        loadRecentLog()

        selinuxText = ExploitRunner.readSelinuxLocal()
        refreshAuth()
        loadInstalledPackages()

        setContent {
            val dark = isSystemInDarkTheme()
            CouiTheme(darkTheme = dark) {
                ProvideCouiTopAppBarBlur(useComposeBlur = false) {
                    ProvideCouiMenuBackdrop(isolateContent = false) { windowSource ->
                        Box(Modifier.fillMaxSize().then(windowSource)) {
                            AppRoot(dark)
                        }
                    }
                }
            }
        }
        refreshDeviceState()
    }

    override fun onResume() {
        super.onResume()
        refreshAuth()
        refreshDeviceState()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        Stellar.removeRequestPermissionResultListener(stellarPermissionListener)
        Stellar.removeBinderReceivedListener(stellarBinderListener)
        super.onDestroy()
    }

    private fun appendLog(line: String) {
        val clean = line.trimEnd()
        if (clean.isEmpty()) return
        synchronized(logLock) {
            if (collectingRunLog) {
                runLogBuffer.add(clean)
                return
            }
            pendingLogs.add(clean)
            if (!logFlushScheduled) {
                logFlushScheduled = true
                mainHandler.postDelayed({ flushPendingLogs() }, 50L)
            }
        }
    }

    private fun flushPendingLogs() {
        val batch: List<String>
        synchronized(logLock) {
            if (pendingLogs.isEmpty()) {
                logFlushScheduled = false
                return
            }
            batch = ArrayList(pendingLogs)
            pendingLogs.clear()
            logFlushScheduled = false
        }
        logs.addAll(batch)
        if (logs.size > 4000) logs.removeRange(0, logs.size - 4000)
    }

    private fun currentLogFile(): File = File(filesDir, "current.log")

    private fun loadRecentLog() {
        val current = currentLogFile()
        val source = if (current.exists()) current else {
            val dir = File(filesDir, "logs")
            dir.listFiles { f -> f.isFile && f.name.endsWith(".log") }?.maxByOrNull { it.name }
        }
        if (source != null) {
            val lines = runCatching { source.readLines() }.getOrDefault(emptyList())
            if (lines.isNotEmpty()) logs.addAll(lines.takeLast(4000))
        }
    }

    private fun clearLogs() {
        synchronized(logLock) {
            pendingLogs.clear()
        }
        logs.clear()
        runCatching { currentLogFile().writeText("") }
    }

    private fun logsDir(): File = File(filesDir, "logs").apply { if (!exists()) mkdirs() }

    private fun timestampNow(): String =
        SimpleDateFormat("yyyy-MM-dd-HH:mm:ss", Locale.US).format(Date())

    private fun saveCurrentLog() {
        runCatching {
            val dir = logsDir()
            val ts = timestampNow()
            var file = File(dir, "$ts.log")
            var n = 1
            while (file.exists()) {
                file = File(dir, "$ts-$n.log")
                n++
            }
            val text = logs.joinToString("\n")
            file.writeText(text)
            currentLogFile().writeText(text)
        }
    }

    private fun loadHistoryLogs() {
        val dir = File(filesDir, "logs")
        val rxLong = Regex("^(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2}):(\\d{2}):(\\d{2})(?:-(\\d+))?\\.log$")
        val rxShort = Regex("^(\\d{2})-(\\d{2}) (\\d{2}):(\\d{2}):(\\d{2})(?:-(\\d+))?\\.log$")
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".log") }
            ?.sortedByDescending { it.name }
            .orEmpty()
        historyLogs = files.mapNotNull { file ->
            val name = file.name
            val ml = rxLong.matchEntire(name)
            val ms = if (ml == null) rxShort.matchEntire(name) else null
            val ts = when {
                ml != null -> "${ml.groupValues[2]}-${ml.groupValues[3]} ${ml.groupValues[4]}:${ml.groupValues[5]}:${ml.groupValues[6]}"
                ms != null -> "${ms.groupValues[1]}-${ms.groupValues[2]} ${ms.groupValues[3]}:${ms.groupValues[4]}:${ms.groupValues[5]}"
                else -> return@mapNotNull null
            }
            val content = runCatching { file.readText() }.getOrDefault("")
            val success = content.contains("完成：KernelSU 已加载")
            HistoryLog(
                timestamp = ts,
                file = file,
                success = success,
                content = content,
            )
        }
    }

    private fun openHistory() {
        loadHistoryLogs()
        logsMode = LogsMode.HISTORY
        selectedHistory = null
    }

    private fun openHistoryDetail(item: HistoryLog) {
        selectedHistory = item
        logsMode = LogsMode.DETAIL
    }

    private fun refreshAuth() {
        stellarRunning = PrivService.stellarAvailable()
        shizukuRunning = PrivService.shizukuAvailable()
        stellarGranted = stellarRunning && PrivService.granted(PrivBackend.STELLAR)
        shizukuGranted = shizukuRunning && PrivService.granted(PrivBackend.SHIZUKU)
        val backend = PrivService.pick()
        binderReady = backend != null
        authorized = backend != null && PrivService.granted(backend)
        backendLabel = backend?.label ?: "未连接"
    }

    private fun onPermissionResult(ok: Boolean) {
        refreshAuth()
        val backend = PrivService.pick()
        val label = backend?.label ?: "后端"
        appendLog(if (ok) "$label 已授权" else "授权被拒绝")
        if (ok) {
            refreshDeviceState()
        } else if (backend != null) {
            appendLog("未获得授权，正在打开 $label 管理器…")
            openManagerForBackend(backend)
        }
    }

    private fun launchPackage(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching { startActivity(intent) }.isSuccess
    }

    private fun openBackendApp() {
        if (launchPackage("roro.stellar.manager")) {
            appendLog("已打开 Stellar 管理器")
            return
        }
        if (launchPackage("moe.shizuku.privileged.api")) {
            appendLog("已打开 Shizuku 管理器")
            return
        }
        appendLog("未找到 Stellar / Shizuku 管理器")
    }

    private fun openManagerForBackend(backend: PrivBackend?) {
        when (backend) {
            PrivBackend.STELLAR -> {
                if (launchPackage("roro.stellar.manager")) return
                PrivService.openManager(this, backend)
            }
            PrivBackend.SHIZUKU -> {
                if (launchPackage("moe.shizuku.privileged.api")) return
                PrivService.openManager(this, backend)
            }
            null -> openBackendApp()
        }
    }

    private fun loadInstalledPackages() {
        lifecycleScope.launch(Dispatchers.IO) {
            val packages = runCatching {
                packageManager.getInstalledPackages(0).map { it.packageName }.toSet()
            }.getOrDefault(emptySet())
            withContext(Dispatchers.Main) {
                installedPackages = packages
                installedLoaded = true
            }
        }
    }

    private fun refreshDeviceState() {
        if (!authorized) {
            selinuxText = ExploitRunner.readSelinuxLocal()
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val (active, se) = runCatching { ExploitRunner.readDeviceState() }
                .getOrElse { false to ExploitRunner.readSelinuxLocal() }
            withContext(Dispatchers.Main) {
                ksuActive = active
                selinuxText = se
                if (active) runFailed = false
            }
        }
    }

    private fun selectManager(kind: ManagerKind) {
        if (busy) return
        if (kind !in Model.managerChoices()) return
        manager = kind
        prefs.edit().putString("manager", kind.name).apply()
        appendLog("已选择管理器：${kind.label}")
    }

    private fun selectExploit(kind: ExploitKind) {
        if (busy) return
        if (kind == ExploitKind.UNSUPPORTED) return
        exploit = kind
        prefs.edit()
            .putString("exploit", kind.name)
            .putBoolean("exploit_default_145930", true)
            .apply()
        appendLog("已选择漏洞：${kind.label}")
    }

    private fun onActionButton() {
        if (busy || ksuActive || runFailed) return
        if (exploit == ExploitKind.UNSUPPORTED) {
            appendLog("当前内核未匹配漏洞，请先点击下方漏洞卡片选择链路")
            return
        }
        val backend = PrivService.pick()
        if (backend == null) {
            appendLog("未检测到 Stellar/Shizuku 服务，正在打开管理器…")
            openBackendApp()
            return
        }
        if (!PrivService.granted(backend)) {
            appendLog("正在向 ${backend.label} 申请权限…")
            val requested = runCatching { PrivService.request(backend, REQ_AUTH) }.isSuccess
            if (!requested) {
                appendLog("申请权限失败，正在打开 ${backend.label} 管理器…")
                openManagerForBackend(backend)
            }
            return
        }
        requestRun()
    }

    private fun requestRun() {
        if (busy || ksuActive || runFailed) return
        if (exploit == ExploitKind.UNSUPPORTED) {
            appendLog("当前内核未匹配漏洞，请先选择链路")
            return
        }
        val backend = PrivService.pick()
        if (backend == null) {
            appendLog("未检测到 Stellar/Shizuku 服务，请先启动并授权")
            return
        }
        if (!PrivService.granted(backend)) {
            appendLog("${backend.label} 未授权，正在请求授权…")
            PrivService.request(backend, REQ_AUTH)
            return
        }
        startRun()
    }

    private fun startRun() {
        if (busy) return
        busy = true
        runFailed = false
        synchronized(logLock) {
            runLogBuffer.clear()
            collectingRunLog = true
        }
        val startNanos = System.nanoTime()
        val chosenExploit = exploit
        val chosenManager = manager
        val nativeDir = applicationInfo.nativeLibraryDir
        val filesDir = filesDir
        val kernel = kernelVersion
        lifecycleScope.launch(Dispatchers.IO) {
            var result: RunResult? = null
            try {
                val r = ExploitRunner.runExploit(
                    this@MainActivity, chosenExploit, chosenManager, kernel, nativeDir, filesDir,
                ) { line -> appendLog(line) }
                result = r
                if (r.success) {
                    ExploitRunner.cleanupDeployedFiles { line -> appendLog(line) }
                    ExploitRunner.stopManagerApp(chosenManager.pkg)
                    Thread.sleep(500)
                    appendLog("完成：KernelSU 已加载")
                } else {
                    appendLog("失败：exit=${r.exit}")
                }
            } catch (t: Throwable) {
                appendLog("ERROR: ${t.message ?: t}")
            } finally {
                withContext(Dispatchers.Main) {
                    val r = result
                    if (r != null) {
                        ksuActive = r.active
                        selinuxText = r.selinux
                        runFailed = !r.success
                    } else {
                        runFailed = true
                    }
                    busy = false
                    if (r?.success == true) {
                        launchManager(chosenManager)
                    }
                    val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000
                    appendLog("总耗时：${elapsedMs} ms")
                    val committed: List<String>
                    synchronized(logLock) {
                        collectingRunLog = false
                        committed = ArrayList(runLogBuffer)
                        runLogBuffer.clear()
                    }
                    logs.clear()
                    logs.addAll(committed)
                    flushPendingLogs()
                    saveCurrentLog()
                }
            }
        }
    }

    private fun launchManager(kind: ManagerKind) {
        val script = "c=\$(/system/bin/cmd package resolve-activity --brief -c android.intent.category.LAUNCHER '${kind.pkg}' 2>/dev/null | tail -1); " +
            "if [ -n \"\$c\" ]; then /system/bin/am start -n \"\$c\" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER >/dev/null 2>&1; " +
            "else /system/bin/monkey -p '${kind.pkg}' -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; fi"
        val ok = runCatching {
            val p = PrivService.newProcess(
                arrayOf("sh", "-c", script),
                ExploitRunner.shizukuEnv(), "/",
            )
            p.waitFor() == 0
        }.getOrDefault(false)
        if (ok) return
        if (launchPackage(kind.pkg)) return
        appendLog("未找到管理器启动入口：${kind.pkg}")
    }

    private fun copyText(text: String, toast: String) {
        val cm = getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText("MotoRoot log", text))
        Toast.makeText(this, toast, Toast.LENGTH_SHORT).show()
    }

    private fun shareText(text: String, fileName: String) {
        val file = File(cacheDir, fileName)
        file.writeText(text)
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent, "分享日志")) }
    }

    private fun copyLog() {
        copyText(logs.joinToString("\n"), "日志已复制")
    }

    private fun shareLog() {
        shareText(logs.joinToString("\n"), "motoroot-log.txt")
    }

    @Composable
    private fun AppRoot(dark: Boolean) {
        val colors = CouiPageDefaults.themeColors(dark)
        val homeScroll = rememberScrollState()
        val homeBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(homeScroll)
        BackHandler(
            enabled = (tab == AppTab.ABOUT && showAboutLicenses) ||
                (tab == AppTab.LOGS && logsMode != LogsMode.RECENT),
        ) {
            when {
                tab == AppTab.ABOUT && showAboutLicenses -> showAboutLicenses = false
                tab == AppTab.LOGS && logsMode == LogsMode.DETAIL -> {
                    logsMode = LogsMode.HISTORY
                    selectedHistory = null
                }
                tab == AppTab.LOGS -> {
                    logsMode = LogsMode.RECENT
                    selectedHistory = null
                }
            }
        }
        Scaffold(
            modifier = Modifier.fillMaxSize().then(
                if (tab == AppTab.HOME) Modifier.nestedScroll(homeBehavior.nestedScrollConnection) else Modifier,
            ),
            containerColor = colors.background,
            topBar = {
                val title = when {
                    tab == AppTab.HOME -> "MotoRoot"
                    tab == AppTab.LOGS -> when (logsMode) {
                        LogsMode.RECENT -> "最近日志"
                        LogsMode.HISTORY, LogsMode.DETAIL -> "历史日志"
                    }
                    tab == AppTab.ABOUT && showAboutLicenses -> "开放源代码许可"
                    else -> "关于"
                }
                val navIcon: @Composable () -> Unit = {
                    val showBack = (tab == AppTab.ABOUT && showAboutLicenses) ||
                        (tab == AppTab.LOGS && logsMode != LogsMode.RECENT)
                    if (showBack) {
                        Box(
                            modifier = Modifier.size(48.dp).clickable {
                                when {
                                    tab == AppTab.ABOUT && showAboutLicenses -> showAboutLicenses = false
                                    tab == AppTab.LOGS && logsMode == LogsMode.DETAIL -> {
                                        logsMode = LogsMode.HISTORY
                                        selectedHistory = null
                                    }
                                    tab == AppTab.LOGS -> {
                                        logsMode = LogsMode.RECENT
                                        selectedHistory = null
                                    }
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                modifier = Modifier.size(24.dp),
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = colors.title,
                            )
                        }
                    }
                }
                if (tab == AppTab.HOME) {
                    LargeTopAppBar(
                        title = {
                            BasicText(
                                text = title,
                                style = LocalCouiTextStyle.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        navigationIcon = navIcon,
                        scrollBehavior = homeBehavior,
                        dark = dark,
                        colors = CouiTopAppBarDefaults.colors(titleColor = colors.title, dark = dark),
                    )
                } else {
                    TopAppBar(
                        title = {
                            BasicText(
                                text = title,
                                style = LocalCouiTextStyle.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        navigationIcon = navIcon,
                        dark = dark,
                        colors = CouiTopAppBarDefaults.colors(titleColor = colors.title, dark = dark),
                    )
                }
            },
            bottomBar = { AppBottomBar(dark) },
        ) { padding ->
            val density = LocalDensity.current
            val homeContentPadding = remember(homeBehavior, padding, density) {
                homeBehavior.state.contentPadding(padding, density)
            }
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally { it * dir } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * dir } + fadeOut())
                },
                label = "tab",
            ) { targetTab ->
                when (targetTab) {
                    AppTab.HOME -> HomePage(dark, padding, homeContentPadding, homeScroll)
                    AppTab.LOGS -> LogsPage(dark, padding)
                    AppTab.ABOUT -> AboutPage(
                        dark = dark,
                        padding = padding,
                        showLicenses = showAboutLicenses,
                        onOpenLicenses = { showAboutLicenses = true },
                    )
                }
            }
        }
    }

    @Composable
    private fun AppBottomBar(dark: Boolean) {
        val colors = CouiPageDefaults.themeColors(dark)
        val items = AppTab.entries
        if (Build.VERSION.SDK_INT >= 34) {
            val renderer = remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
            if (renderer != null) {
                Box(Modifier.fillMaxWidth()) {
                    NavigationBar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        renderer = renderer,
                        items = items.map { CouiNavigationItem(title = it.label, icon = it.icon, selectedIcon = it.icon) },
                        selectedIndex = tab.ordinal,
                        dark = dark,
                        onSelection = {
                            val next = items[it]
                            tab = next
                            if (next != AppTab.ABOUT) showAboutLicenses = false
                            if (next == AppTab.LOGS) {
                                logsMode = LogsMode.RECENT
                                selectedHistory = null
                            }
                        },
                    )
                }
                return
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(colors.card).navigationBarsPadding().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = tab == item
                val tint = if (selected) CouiTheme.colorSchemeFor(dark).controlAccent else colors.summary
                Column(
                    modifier = Modifier.clickable {
                        tab = item
                        if (item != AppTab.ABOUT) showAboutLicenses = false
                        if (item == AppTab.LOGS) {
                            logsMode = LogsMode.RECENT
                            selectedHistory = null
                        }
                    }.padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(modifier = Modifier.size(24.dp), imageVector = item.icon, contentDescription = item.label, tint = tint)
                    Text(text = item.label, kind = CouiTextKind.ItemSummary, color = tint)
                }
            }
        }
    }

    @Composable
    private fun HomePage(
        dark: Boolean,
        padding: PaddingValues,
        contentPadding: PaddingValues,
        scrollState: ScrollState,
    ) {
        val colors = CouiPageDefaults.themeColors(dark)
        val okColor = colors.accent
        val warnColor = Color(0xFFE6A23C)
        val errorColor = Color(0xFFFF6C61)
        Column(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding)
                .verticalScroll(scrollState).padding(contentPadding).padding(bottom = 24.dp),
        ) {
            Group {
                val statusTitle = when {
                    authorized -> "${backendLabel} 已授权"
                    stellarRunning || shizukuRunning -> "未授权"
                    else -> "未连接"
                }
                val statusSummary = when {
                    authorized -> "ADB shell 已就绪，可以开始越狱"
                    stellarRunning && shizukuRunning -> "检测到 Stellar 与 Shizuku，优先使用 Stellar"
                    stellarRunning -> "Stellar 已运行，点击下方按钮申请权限"
                    shizukuRunning -> "Shizuku 已运行，点击下方按钮申请权限"
                    else -> "请先启动 Stellar 或 Shizuku，点击下方按钮打开管理器"
                }
                val statusIcon = when {
                    authorized -> Icons.Filled.CheckCircle
                    stellarRunning || shizukuRunning -> Icons.Filled.Warning
                    else -> Icons.Filled.Security
                }
                val statusColor = when {
                    authorized -> okColor
                    stellarRunning || shizukuRunning -> warnColor
                    else -> errorColor
                }
                Item(
                    icon = {
                        Icon(
                            modifier = Modifier.size(28.dp),
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                        )
                    },
                    title = { Text(text = statusTitle, kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = { Text(text = statusSummary, kind = CouiTextKind.ItemSummary, color = colors.summary) },
                )
                Divider()
                Item(
                    title = { Text(text = "设备型号", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = {
                        Text(
                            text = deviceModel,
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    },
                )
                Divider()
                Item(
                    title = { Text(text = "内核版本", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = { Text(text = kernelVersion, kind = CouiTextKind.ItemSummary, color = colors.summary) },
                    onClick = { copyText(kernelVersion, "内核版本已复制") },
                )
            }

            Group {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onActionButton() },
                        enabled = !busy && !ksuActive && !runFailed && exploit != ExploitKind.UNSUPPORTED,
                        style = CouiButtonStyle.Primary,
                    ) {
                        val actionText = when {
                            busy -> "正在执行…"
                            ksuActive -> "已Root"
                            runFailed -> "Root 失败"
                            exploit == ExploitKind.UNSUPPORTED -> "未匹配漏洞"
                            !authorized -> "申请权限"
                            else -> "开始越狱"
                        }
                        if (ksuActive) {
                            Text(text = actionText, kind = CouiTextKind.Button, color = Color(0xFF32D74B))
                        } else if (runFailed) {
                            Text(text = actionText, kind = CouiTextKind.Button, color = Color(0xFFFF453A))
                        } else {
                            Text(text = actionText, kind = CouiTextKind.Button)
                        }
                    }
                }
            }

            Group {
                ManagerSelectorItem(dark, installedPackages, installedLoaded)
            }

            Group {
                ExploitSelectorItem(dark)
            }
        }
    }

    @Composable
    private fun ExploitSelectorItem(dark: Boolean) {
        val colors = CouiPageDefaults.themeColors(dark)
        val choices = Model.exploitChoices()
        var expanded by remember { mutableStateOf(false) }
        val anchor = rememberCouiMenuAnchor()
        Box {
            Item(
                modifier = Modifier.couiMenuAnchor(anchor),
                title = { Text(text = "选择漏洞", kind = CouiTextKind.ItemTitle, color = colors.title) },
                summary = { Text(text = exploit.label, kind = CouiTextKind.ItemSummary, color = colors.summary) },
                trailing = {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.summary,
                    )
                },
                onClick = { if (!busy) anchor.open { expanded = true } },
            )
            Menu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                items = choices.map { kind ->
                    CouiMenuItem(
                        value = kind,
                        text = kind.label,
                        selected = kind == exploit,
                    )
                },
                onItemClick = { item ->
                    expanded = false
                    selectExploit(item.value)
                },
                anchor = anchor,
            )
        }
    }

    @Composable
    private fun ManagerSelectorItem(
        dark: Boolean,
        installedPackages: Set<String>,
        installedLoaded: Boolean,
    ) {
        val colors = CouiPageDefaults.themeColors(dark)
        val choices = Model.managerChoices()
        val installed = choices.associateWith { if (!installedLoaded) null else it.pkg in installedPackages }
        var expanded by remember { mutableStateOf(false) }
        val anchor = rememberCouiMenuAnchor()
        Box {
            Item(
                modifier = Modifier.couiMenuAnchor(anchor),
                title = { Text(text = "选择管理器", kind = CouiTextKind.ItemTitle, color = colors.title) },
                summary = {
                    val inst = installed[manager]
                    Text(
                        text = "${manager.label} · ${manager.pkg}" +
                            (if (inst == false) " · 未安装" else if (inst == null) " · 状态未知" else ""),
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                    )
                },
                trailing = {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.summary,
                    )
                },
                onClick = { if (!busy) anchor.open { expanded = true } },
            )
            Menu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                items = choices.map { kind ->
                    val inst = installed[kind]
                    CouiMenuItem(
                        value = kind,
                        text = kind.label +
                            (if (inst == false) "（未安装）" else if (inst == null) "（状态未知）" else ""),
                        selected = kind == manager,
                    )
                },
                onItemClick = { item ->
                    expanded = false
                    selectManager(item.value)
                },
                anchor = anchor,
            )
        }
    }

    @Composable
    private fun LogsPage(dark: Boolean, padding: PaddingValues) {
        val colors = CouiPageDefaults.themeColors(dark)
        val listState = rememberLazyListState()
        LaunchedEffect(logs.size, logsMode) {
            if (logsMode == LogsMode.RECENT && logs.isNotEmpty()) {
                listState.scrollToItem(logs.lastIndex)
            }
        }
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    Modifier.weight(1f),
                    onClick = {
                        logsMode = LogsMode.RECENT
                        selectedHistory = null
                    },
                    style = if (logsMode == LogsMode.RECENT) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                ) {
                    Text(text = "最近", kind = CouiTextKind.Button)
                }
                Button(
                    Modifier.weight(1f),
                    onClick = { openHistory() },
                    style = if (logsMode != LogsMode.RECENT) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                ) {
                    Text(text = "历史", kind = CouiTextKind.Button)
                }
            }
            when (logsMode) {
                LogsMode.RECENT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(Modifier.weight(1f), onClick = { copyLog() }, style = CouiButtonStyle.Secondary) {
                            Text(text = "复制", kind = CouiTextKind.Button)
                        }
                        Button(Modifier.weight(1f), onClick = { shareLog() }, style = CouiButtonStyle.Secondary) {
                            Text(text = "分享", kind = CouiTextKind.Button)
                        }
                        Button(Modifier.weight(1f), onClick = { clearLogs() }, style = CouiButtonStyle.Secondary) {
                            Text(text = "清空", kind = CouiTextKind.Button)
                        }
                    }
                    if (logs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "暂无日志", kind = CouiTextKind.ItemSummary, color = colors.summary)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(logs) { _, line ->
                                SelectionContainer {
                                    BasicText(
                                        text = line,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = colors.title,
                                        ),
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(24.dp)) }
                        }
                    }
                }
                LogsMode.HISTORY -> {
                    if (historyLogs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "暂无历史日志", kind = CouiTextKind.ItemSummary, color = colors.summary)
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            itemsIndexed(historyLogs) { index, item ->
                                if (index > 0) Divider()
                                Item(
                                    title = {
                                        Text(
                                            text = item.timestamp,
                                            kind = CouiTextKind.ItemTitle,
                                            color = colors.title,
                                        )
                                    },
                                    summary = {
                                        Text(
                                            text = if (item.success) "成功" else "失败",
                                            kind = CouiTextKind.ItemSummary,
                                            color = if (item.success) colors.accent else Color(0xFFFF453A),
                                        )
                                    },
                                    trailing = {
                                        Icon(
                                            modifier = Modifier.size(20.dp),
                                            imageVector = Icons.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = colors.summary,
                                        )
                                    },
                                    onClick = { openHistoryDetail(item) },
                                )
                            }
                            item { Spacer(Modifier.height(24.dp)) }
                        }
                    }
                }
                LogsMode.DETAIL -> {
                    val item = selectedHistory
                    if (item == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "暂无历史日志", kind = CouiTextKind.ItemSummary, color = colors.summary)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                Modifier.weight(1f),
                                onClick = {
                                    logsMode = LogsMode.HISTORY
                                    selectedHistory = null
                                },
                                style = CouiButtonStyle.Secondary,
                            ) {
                                Text(text = "返回历史", kind = CouiTextKind.Button)
                            }
                            Button(
                                Modifier.weight(1f),
                                onClick = { copyText(item.content, "日志已复制") },
                                style = CouiButtonStyle.Secondary,
                            ) {
                                Text(text = "复制", kind = CouiTextKind.Button)
                            }
                            Button(
                                Modifier.weight(1f),
                                onClick = { shareText(item.content, "motoroot-${item.timestamp.replace(':', '-').replace(' ', '_')}.txt") },
                                style = CouiButtonStyle.Secondary,
                            ) {
                                Text(text = "分享", kind = CouiTextKind.Button)
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Text(
                                text = item.timestamp,
                                kind = CouiTextKind.ItemTitle,
                                color = colors.title,
                            )
                        }
                        val lines = item.content.lines()
                        if (item.content.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(text = "暂无内容", kind = CouiTextKind.ItemSummary, color = colors.summary)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                itemsIndexed(lines) { _, line ->
                                    SelectionContainer {
                                        BasicText(
                                            text = line,
                                            style = TextStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = colors.title,
                                            ),
                                        )
                                    }
                                }
                                item { Spacer(Modifier.height(24.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AboutPage(
        dark: Boolean,
        padding: PaddingValues,
        showLicenses: Boolean,
        onOpenLicenses: () -> Unit,
    ) {
        val mainScroll = rememberScrollState()
        val licenseScroll = rememberScrollState()
        AnimatedContent(
            targetState = showLicenses,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                } else {
                    (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "aboutPage",
        ) { licenses ->
            if (!licenses) {
                AboutMainPage(dark, padding, mainScroll, onOpenLicenses)
            } else {
                AboutLicensesPage(dark, padding, licenseScroll)
            }
        }
    }

    @Composable
    private fun AboutMainPage(
        dark: Boolean,
        padding: PaddingValues,
        scrollState: ScrollState,
        onOpenLicenses: () -> Unit,
    ) {
        val colors = CouiPageDefaults.themeColors(dark)
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .verticalScroll(scrollState).padding(bottom = 24.dp),
        ) {
            Group(title = "MotoRoot") {
                Item(
                    title = { Text(text = "版本", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    trailing = { Text(text = BuildConfig.VERSION_NAME, kind = CouiTextKind.ItemValue, color = colors.summary) },
                )
                Divider()
                Item(
                    title = { Text(text = "开放源代码许可", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = { Text(text = "漏洞引擎、界面、参考仓库、支持的管理器与许可证", kind = CouiTextKind.ItemSummary, color = colors.summary) },
                    trailing = {
                        Icon(
                            modifier = Modifier.size(20.dp),
                            imageVector = Icons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.summary,
                        )
                    },
                    onClick = onOpenLicenses,
                )
            }
            Group(title = "安全提示") {
                Item(
                    icon = {
                        Icon(
                            modifier = Modifier.size(24.dp),
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color(0xFFE6A23C),
                        )
                    },
                    title = { Text(text = "仅供自有设备研究使用", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = { Text(text = "内核漏洞可能导致设备重启、内核 panic 或数据损坏。请确认设备与内核完全匹配，并自行承担风险。", kind = CouiTextKind.ItemSummary, color = colors.summary) },
                )
            }
        }
    }

    @Composable
    private fun AboutLicensesPage(
        dark: Boolean,
        padding: PaddingValues,
        scrollState: ScrollState,
    ) {
        val colors = CouiPageDefaults.themeColors(dark)
        val uriHandler = LocalUriHandler.current
        val arrow: @Composable () -> Unit = {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.summary,
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .verticalScroll(scrollState).padding(bottom = 24.dp),
        ) {
            Group(title = "项目信息") {
                Item(
                    title = { Text(text = "应用", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    trailing = { Text(text = "MotoRoot", kind = CouiTextKind.ItemValue, color = colors.summary) },
                )
                Divider()
                Item(
                    title = { Text(text = "版本", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    trailing = { Text(text = BuildConfig.VERSION_NAME, kind = CouiTextKind.ItemValue, color = colors.summary) },
                )
                Divider()
                Item(
                    title = { Text(text = "漏洞引擎", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = {
                        Text(
                            text = "CVE-2026-99491 / CVE-2026-143204 / CVE-2026-99235 / CVE-2026-145930 / UNNUM-769c88155844",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    },
                )
                Divider()
                Item(
                    title = { Text(text = "自有代码许可", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = { Text(text = "MIT License", kind = CouiTextKind.ItemSummary, color = colors.summary) },
                )
            }
            Group(title = "上游仓库与许可") {
                val upstream = listOf(
                    Triple("MotoRoot", "MIT License · 本项目源码", "https://github.com/lengyue520/MotoRoot"),
                    Triple("LaudaRoot / CVE-2026-99491", "MIT / GPL-2.0-only · Motorola 适配", "https://github.com/AwesomeHyper/CVE-2026-99491"),
                    Triple("CVE-2026-143204", "GPL-2.0-only · TCP UAR", "https://github.com/AwesomeHyper/CVE-2026-143204"),
                    Triple("CVE-2026-99235", "MPL-2.0 · tracefs hist", "https://github.com/AwesomeHyper/CVE-2026-99235"),
                    Triple("CVE-2026-145930", "GPL-2.0-only · kTLS Dirty Wrap", "https://github.com/AwesomeHyper/CVE-2026-145930"),
                    Triple("UNNUM-769c88155844", "MPL-2.0 · synthetic event OOB", "https://github.com/AwesomeHyper/UNNUM-769c88155844"),
                    Triple("COUI-Kit 17.0.3", "MPL-2.0 · Compose UI", "https://github.com/ItosEO/COUI-Kit"),
                    Triple("Stellar-API 1.0.3", "MPL-2.0 / Apache-2.0 · 权限与进程接口", "https://github.com/roro2239/Stellar-API"),
                    Triple("Shizuku API 13.1.5", "MIT · 权限 API", "https://github.com/RikkaApps/Shizuku-API"),
                )
                upstream.forEachIndexed { index, entry ->
                    if (index > 0) Divider()
                    val (title, summary, url) = entry
                    Item(
                        title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
                        summary = { Text(text = "$summary\n$url", kind = CouiTextKind.ItemSummary, color = colors.summary) },
                        trailing = arrow,
                        onClick = { runCatching { uriHandler.openUri(url) } },
                    )
                }
            }
            Group(title = "支持的管理器") {
                val managerUrls = mapOf(
                    "me.weishu.kernelsu" to "https://github.com/tiann/KernelSU",
                    "me.yuki.fina" to "https://github.com/LyraVoid/FinaSU",
                    "com.rifsxd.ksunext" to "https://github.com/KernelSU-Next/KernelSU-Next",
                    "com.resukisu.resukisu" to "https://github.com/Baka-SU/BakaSU",
                    "com.sukisu.ultra" to "https://github.com/SukiSU-Ultra/SukiSU-Ultra",
                    "org.rouyashiki.yukisu" to "https://github.com/Rouyashiki/YukiSU",
                    "com.sukisu.nova" to "https://github.com/SukiSU-Nova/SukiSU-Nova",
                )
                Model.realManagers.forEachIndexed { index, kind ->
                    if (index > 0) Divider()
                    val url = managerUrls.getValue(kind.pkg)
                    Item(
                        title = { Text(text = kind.label, kind = CouiTextKind.ItemTitle, color = colors.title) },
                        summary = { Text(text = "${kind.pkg} · GPL-3.0\n$url", kind = CouiTextKind.ItemSummary, color = colors.summary) },
                        trailing = arrow,
                        onClick = { runCatching { uriHandler.openUri(url) } },
                    )
                }
            }
            Group(title = "其他研究参考") {
                val refs = listOf(
                    "CVE-2026-143222" to "https://github.com/AwesomeHyper/CVE-2026-143222",
                    "CVE-2026-99223" to "https://github.com/AwesomeHyper/CVE-2026-99223",
                    "CVE-2026-99490" to "https://github.com/AwesomeHyper/CVE-2026-99490",
                    "CVE-2026-99233" to "https://github.com/AwesomeHyper/CVE-2026-99233",
                )
                refs.forEachIndexed { index, entry ->
                    if (index > 0) Divider()
                    val (name, url) = entry
                    Item(
                        title = { Text(text = name, kind = CouiTextKind.ItemTitle, color = colors.title) },
                        summary = { Text(text = url, kind = CouiTextKind.ItemSummary, color = colors.summary) },
                        trailing = arrow,
                        onClick = { runCatching { uriHandler.openUri(url) } },
                    )
                }
            }
        }
    }

    companion object {
        private const val REQ_AUTH = 2001
    }
}
