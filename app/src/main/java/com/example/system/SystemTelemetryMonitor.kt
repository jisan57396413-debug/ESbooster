package com.example.system

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import android.view.Display
import com.example.model.BoostResult
import com.example.model.InstalledGameApp
import com.example.model.SystemTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt

class SystemTelemetryMonitor(
    private val context: Context,
) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    @Volatile
    private var measuredFps: Int = 60
    private var frameCount = 0
    private var lastFrameWindowNs = 0L
    private var choreographerRegistered = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lastFrameWindowNs == 0L) {
                lastFrameWindowNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - lastFrameWindowNs
            if (elapsedNs >= 500_000_000L) {
                val fps = (frameCount * 1_000_000_000.0 / elapsedNs).roundToInt()
                measuredFps = fps.coerceIn(1, getDisplayRefreshHz())
                frameCount = 0
                lastFrameWindowNs = frameTimeNanos
            }
            if (choreographerRegistered) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    fun startFpsSampling() {
        if (!choreographerRegistered) {
            choreographerRegistered = true
            frameCount = 0
            lastFrameWindowNs = 0L
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    fun stopFpsSampling() {
        choreographerRegistered = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    fun getDisplayRefreshHz(): Int {
        val display: Display? = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        return display?.refreshRate?.roundToInt()?.coerceAtLeast(60) ?: 60
    }

    fun readSnapshot(lastPingMs: Int = -1): SystemTelemetry {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val freeMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - freeMb).coerceAtLeast(0L)
        val ramPercent = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)

        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 85
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320
        val tempC = tempTenths / 10f
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val thermalLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE,
                PowerManager.THERMAL_STATUS_LIGHT -> 0
                PowerManager.THERMAL_STATUS_MODERATE -> 1
                else -> 2
            }
        } else {
            when {
                tempC < 38f -> 0
                tempC < 43f -> 1
                else -> 2
            }
        }

        val (netLabel, downMbps) = readNetworkInfo()

        return SystemTelemetry(
            totalRamMb = totalMb,
            usedRamMb = usedMb,
            freeRamMb = freeMb,
            ramUsagePercent = ramPercent,
            batteryPercent = batteryPct,
            batteryTempC = tempC,
            isCharging = isCharging,
            thermalStatusLevel = thermalLevel,
            currentFps = measuredFps,
            displayRefreshHz = getDisplayRefreshHz(),
            pingMs = lastPingMs,
            networkLabel = netLabel,
            downBandwidthMbps = downMbps,
        )
    }

    private fun readNetworkInfo(): Pair<String, Int> {
        val network = connectivityManager.activeNetwork ?: return "Offline" to 0
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return "Offline" to 0
        val downMbps = (caps.linkDownstreamBandwidthKbps / 1000).coerceAtLeast(0)
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / 4G"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }
        return label to downMbps
    }

    suspend fun measurePingMs(): Int = withContext(Dispatchers.IO) {
        val targets = listOf(
            "1.1.1.1" to 443,
            "8.8.8.8" to 53,
        )
        for ((host, port) in targets) {
            try {
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 1800)
                }
                val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
                return@withContext elapsedMs.coerceAtLeast(1)
            } catch (_: Exception) {
                // Try next target
            }
        }
        -1
    }

    suspend fun performMemoryBoost(): BoostResult = withContext(Dispatchers.Default) {
        val beforeMem = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(beforeMem)
        val beforePct = ((beforeMem.totalMem - beforeMem.availMem).toFloat() /
            beforeMem.totalMem.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

        var trimmedCount = 0
        val pm = context.packageManager
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = pm.queryIntentActivities(launchIntent, 0)
        val myPkg = context.packageName

        for (resolve in installed) {
            val pkg = resolve.activityInfo?.packageName ?: continue
            val appInfo = resolve.activityInfo?.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (!isSystem && pkg != myPkg) {
                try {
                    activityManager.killBackgroundProcesses(pkg)
                    trimmedCount++
                } catch (_: Exception) {
                }
            }
        }

        // Request JVM & runtime memory compaction
        System.gc()
        delay(450L)

        val afterMem = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(afterMem)
        val afterPct = ((afterMem.totalMem - afterMem.availMem).toFloat() /
            afterMem.totalMem.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        val freedMb = ((afterMem.availMem - beforeMem.availMem) / (1024L * 1024L)).coerceAtLeast(0L)

        BoostResult(
            freedMb = freedMb,
            processesTrimmed = trimmedCount,
            beforeRamPercent = beforePct,
            afterRamPercent = afterPct,
        )
    }

    suspend fun loadInstalledApps(pinnedPackages: Set<String>): List<InstalledGameApp> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            val myPkg = context.packageName
            val seen = HashSet<String>()

            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == myPkg || !seen.add(pkg)) return@mapNotNull null

                val appInfo = info.activityInfo.applicationInfo
                val isGameCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appInfo.category == ApplicationInfo.CATEGORY_GAME ||
                        (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                } else {
                    @Suppress("DEPRECATION")
                    (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                }

                val label = info.loadLabel(pm).toString()
                val icon = try {
                    info.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }

                InstalledGameApp(
                    packageName = pkg,
                    label = label,
                    isGameCategory = isGameCategory || looksLikeGamePackage(pkg, label),
                    isPinned = pinnedPackages.contains(pkg),
                    icon = icon,
                )
            }.sortedWith(
                compareByDescending<InstalledGameApp> { it.isPinned }
                    .thenByDescending { it.isGameCategory }
                    .thenBy { it.label.lowercase() },
            )
        }

    private fun looksLikeGamePackage(pkg: String, label: String): Boolean {
        val lowerPkg = pkg.lowercase()
        val lowerLabel = label.lowercase()
        val hints = listOf(
            "pubg", "freefire", "cod", "mobile.legends", "genshin", "roblox",
            "minecraft", "brawl", "clash", "valorant", "bgmi", "asphalt",
            "fifa", "efootball", "chess", "ludo", "game", "racing", "arena",
        )
        return hints.any { lowerPkg.contains(it) || lowerLabel.contains(it) }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isDndPolicyGranted(): Boolean = notificationManager.isNotificationPolicyAccessGranted

    fun setDndEnabled(enabled: Boolean): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) return false
        return try {
            val filter = if (enabled) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(filter)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isDndActive(): Boolean {
        val filter = notificationManager.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }
}
