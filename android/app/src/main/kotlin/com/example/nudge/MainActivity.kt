package com.example.nudge

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import java.util.*

class MainActivity : FlutterActivity() {
    private val CHANNEL = "app.usage.stats/channel"
    private val TAG = "UsageStats"

    // Fallback friendly names for packages that resist getApplicationInfo()
    private val KNOWN_APP_NAMES = mapOf(
        "com.facebook.orca"                    to "Messenger",
        "com.facebook.lite"                    to "Facebook Lite",
        "com.facebook.katana"                  to "Facebook",
        "com.google.android.youtube"           to "YouTube",
        "com.android.chrome"                   to "Chrome",
        "com.google.android.apps.docs"         to "Google Docs",
        "com.google.android.documentsui"       to "Files",
        "com.microsoft.skydrive"               to "OneDrive",
        "com.heytap.browser"                   to "HeyTap Browser",
        "com.hp.printercontrol"                to "HP Print Service",
        "com.community.oneroom"                to "OneRoom",
        "com.coloros.alarmclock"               to "Clock",
        "com.coloros.calculator"               to "Calculator",
        "com.coloros.filemanager"              to "File Manager",
        "com.coloros.gallery3d"                to "Photos",
        "com.google.android.apps.classroom"    to "Google Classroom",
        "com.google.android.apps.bard"         to "Gemini",
        "app.revanced.android.youtube"         to "YouTube (ReVanced)",
        "app.rvx.android.youtube"              to "YouTube (RVX)",
        "com.vanced.android.youtube"           to "YouTube (Vanced)",
        "com.instagram.android"                to "Instagram",
        "com.whatsapp"                         to "WhatsApp",
        "org.telegram.messenger"               to "Telegram",
        "com.twitter.android"                  to "X (Twitter)",
        "com.ss.android.ugc.trill"             to "TikTok",
        "com.spotify.music"                    to "Spotify",
        "com.discord"                          to "Discord",
        "com.shopee.ph"                        to "Shopee",
        "com.lazada.android"                   to "Lazada",
        "com.globe.gcash.android"              to "GCash",
        "com.android.vending"                  to "Google Play Store"
    )

    // Packages to always exclude from results (pure background/system services)
    private val EXCLUDED_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.launcher",
        "com.google.android.permissioncontroller",
        "com.oplus.notificationmanager",
        "com.oplus.battery",
        "com.android.shell"
    )

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "getUsageStats" -> {
                    try {
                        result.success(getUsageStats())
                    } catch (e: Exception) {
                        Log.e(TAG, "Error getting usage stats", e)
                        result.error("ERROR", "Failed to get usage stats: ${e.message}", null)
                    }
                }
                "hasUsagePermission" -> result.success(hasUsageStatsPermission())
                "openUsageSettings" -> {
                    openUsageAccessSettings()
                    result.success(true)
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val time = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            time - 1000 * 60,
            time
        )
        return stats != null && stats.isNotEmpty()
    }

    private fun openUsageAccessSettings() {
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun getUsageStats(): List<Map<String, Any>> {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val packageManager = packageManager

        val endTime   = System.currentTimeMillis()
        val startTime = endTime - 1000L * 60 * 60 * 24 // 24h window

        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)

        val totalTimeMap  = mutableMapOf<String, Long>()
        val lastResumeMap = mutableMapOf<String, Long>()
        val lastUsedMap   = mutableMapOf<String, Long>()

        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)

            val pkg = event.packageName
            val ts  = event.timeStamp

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastResumeMap[pkg] = ts
                    lastUsedMap[pkg]   = ts
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val resumeTime = lastResumeMap[pkg]
                    if (resumeTime != null) {
                        val sessionMs = ts - resumeTime
                        if (sessionMs in 1..(1000L * 60 * 60 * 48)) {
                            totalTimeMap[pkg] = (totalTimeMap[pkg] ?: 0L) + sessionMs
                        }
                        lastResumeMap.remove(pkg)
                    }
                    lastUsedMap[pkg] = ts
                }
            }
        }

        // Account for any app currently open (RESUMED but not yet PAUSED)
        for ((pkg, resumeTime) in lastResumeMap) {
            val sessionMs = endTime - resumeTime
            if (sessionMs in 1..(1000L * 60 * 60 * 48)) {
                totalTimeMap[pkg] = (totalTimeMap[pkg] ?: 0L) + sessionMs
            }
        }

        val usageList = ArrayList<Map<String, Any>>()

        for ((packageName, totalTimeInMs) in totalTimeMap) {
            if (totalTimeInMs <= 0) continue
            if (packageName in EXCLUDED_PACKAGES) continue

            // Resolve app name: try PackageManager first, then fallback map, then package name
            val appName = resolveAppName(packageManager, packageName)

            val hours   = totalTimeInMs / (1000 * 60 * 60)
            val minutes = (totalTimeInMs % (1000 * 60 * 60)) / (1000 * 60)
            val seconds = (totalTimeInMs % (1000 * 60)) / 1000

            usageList.add(
                mapOf(
                    "packageName"           to packageName,
                    "appName"               to appName,
                    "totalTimeInForeground" to totalTimeInMs,
                    "lastTimeUsed"          to (lastUsedMap[packageName] ?: 0L),
                    "hours"                 to hours,
                    "minutes"               to minutes,
                    "seconds"               to seconds,
                    "formattedTime"         to formatTime(hours, minutes, seconds)
                )
            )
        }

        Log.d(TAG, "Final app count: ${usageList.size}")

        return usageList.sortedByDescending { it["totalTimeInForeground"] as Long }
    }

    /**
     * Resolve a human-readable app name from a package name.
     * Priority: PackageManager label → known names map → package name itself
     */
    private fun resolveAppName(packageManager: PackageManager, packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            val label   = packageManager.getApplicationLabel(appInfo).toString()
            // If the label equals the package name, PM didn't resolve it — use fallback
            if (label == packageName) {
                KNOWN_APP_NAMES[packageName] ?: packageName
            } else {
                label
            }
        } catch (e: PackageManager.NameNotFoundException) {
            // App not installed or restricted — use fallback map
            KNOWN_APP_NAMES[packageName] ?: packageName
        }
    }

    private fun formatTime(hours: Long, minutes: Long, seconds: Long): String {
        return when {
            hours > 0   -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else        -> "${seconds}s"
        }
    }
}