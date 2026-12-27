
package com.example.riskchecker

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import java.util.Locale

class RiskChecker(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    // Friendly permission labels and their Android permissions
    private val permissionMap = mapOf(
        "camera" to listOf("android.permission.CAMERA"),
        "microphone" to listOf("android.permission.RECORD_AUDIO"),
        "location" to listOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION"
        ),
        "contacts" to listOf("android.permission.READ_CONTACTS"),
        "sms" to listOf(
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS"
        ),
        "phone" to listOf(
            "android.permission.READ_PHONE_STATE",
            "android.permission.CALL_PHONE"
        ),
        "draw over other apps" to listOf(
            "android.permission.SYSTEM_ALERT_WINDOW"
        )
    )

    // 1. Search installed apps by permission labels
    fun getAppsByPermissions(labels: List<String>): PermissionResult {

        val requestedPermissions =
            mutableMapOf<String, MutableSet<String>>()

        val unknownLabels = mutableListOf<String>()

        try {
            for (label in labels) {

                val cleanedLabel = label.trim()

                if (cleanedLabel.isEmpty()) continue

                val normalized = cleanedLabel.lowercase(Locale.ROOT)
                val permissions = permissionMap[normalized]

                if (permissions != null) {

                    val friendlyName = when (normalized) {
                        "sms" -> "SMS"
                        else -> normalized.replaceFirstChar {
                            it.uppercase()
                        }
                    }

                    for (permission in permissions) {
                        requestedPermissions
                            .getOrPut(permission) { mutableSetOf() }
                            .add(friendlyName)
                    }

                } else if (
                    normalized.startsWith("android.permission.")
                ) {

                    val fullPermission = cleanedLabel

                    requestedPermissions
                        .getOrPut(fullPermission) { mutableSetOf() }
                        .add(fullPermission)

                } else {
                    unknownLabels.add(cleanedLabel)
                }
            }

            if (requestedPermissions.isEmpty()) {
                return PermissionResult(emptyList(), unknownLabels)
            }

            val matchingApps = mutableListOf<AppInfo>()

            val installedApps =
                packageManager.getInstalledApplications(0)

            for (app in installedApps) {

                try {
                    val packageInfo = packageManager.getPackageInfo(
                        app.packageName,
                        PackageManager.GET_PERMISSIONS
                    )

                    val appPermissions =
                        packageInfo.requestedPermissions?.toSet()
                            ?: emptySet()

                    val matchedLabels = mutableSetOf<String>()

                    for ((permission, labelsForPermission)
                        in requestedPermissions) {

                        if (permission in appPermissions) {
                            matchedLabels.addAll(labelsForPermission)
                        }
                    }

                    if (matchedLabels.isNotEmpty()) {

                        val appName =
                            packageManager.getApplicationLabel(app).toString()

                        val icon: Drawable? = try {
                            packageManager.getApplicationIcon(app)
                        } catch (e: Exception) {
                            null
                        }

                        val isSystemApp =
                            (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) ||
                            (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0)

                        matchingApps.add(
                            AppInfo(
                                appName = appName,
                                packageName = app.packageName,
                                icon = icon,
                                matchedLabels = matchedLabels.toList(),
                                isSystemApp = isSystemApp
                            )
                        )
                    }

                } catch (e: Exception) {
                    // Skip apps that cannot be inspected.
                }
            }

            return PermissionResult(matchingApps, unknownLabels)

        } catch (e: Exception) {
            return PermissionResult(emptyList(), unknownLabels)
        }
    }

    // 2. Open an application's App Info screen
    fun openAppSettings(packageName: String): Boolean {

        return try {
            if (packageName.isBlank()) return false

            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            )

            intent.data = Uri.parse("package:$packageName")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            appContext.startActivity(intent)

            true

        } catch (e: Exception) {
            false
        }
    }

    // 3. Scan device security settings
    fun scan(onResult: (RiskReport) -> Unit) {

        Thread {

            val findings = mutableListOf<Finding>()

            // Check 1: Developer Options
            runSafeCheck("Developer Options", findings) {

                val enabled = Settings.Global.getInt(
                    appContext.contentResolver,
                    Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                    0
                ) != 0

                if (enabled) {
                    findings.add(
                        Finding(
                            "DEVELOPER_OPTIONS",
                            "LOW",
                            "Developer Options enabled",
                            "Developer Options are enabled on this device."
                        )
                    )
                }
            }

            // Check 2: USB Debugging
            runSafeCheck("USB Debugging", findings) {

                val enabled = Settings.Global.getInt(
                    appContext.contentResolver,
                    Settings.Global.ADB_ENABLED,
                    0
                ) != 0

                if (enabled) {
                    findings.add(
                        Finding(
                            "USB_DEBUGGING",
                            "HIGH",
                            "USB Debugging enabled",
                            "USB debugging is enabled on this device."
                        )
                    )
                }
            }

            // Check 3: Secure Screen Lock
            runSafeCheck("Screen Lock", findings) {

                val keyguardManager =
                    appContext.getSystemService(Context.KEYGUARD_SERVICE)
                            as KeyguardManager

                if (!keyguardManager.isDeviceSecure) {
                    findings.add(
                        Finding(
                            "NO_SCREEN_LOCK",
                            "HIGH",
                            "No secure screen lock",
                            "This device does not have a secure screen lock."
                        )
                    )
                }
            }

            // Check 4: Enabled Accessibility Services
            runSafeCheck("Accessibility Services", findings) {

                val enabledServices = Settings.Secure.getString(
                    appContext.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )

                val suspiciousApps = mutableListOf<String>()

                enabledServices?.split(":")?.forEach { service ->

                    val component =
                        ComponentName.unflattenFromString(service)

                    if (component != null) {

                        val packageName = component.packageName

                        if (packageName != appContext.packageName) {

                            try {
                                val appInfo =
                                    packageManager.getApplicationInfo(
                                        packageName, 0
                                    )

                                val isSystemApp =
                                    (appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0) ||
                                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0)

                                if (!isSystemApp) {

                                    val name =
                                        packageManager.getApplicationLabel(
                                            appInfo
                                        ).toString()

                                    suspiciousApps.add(name)
                                }

                            } catch (e: Exception) {
                                // Skip inaccessible apps.
                            }
                        }
                    }
                }

                if (suspiciousApps.isNotEmpty()) {
                    findings.add(
                        Finding(
                            "ACCESSIBILITY_APPS",
                            "HIGH",
                            "Third-party accessibility services enabled",
                            "Enabled services: ${
                                suspiciousApps.distinct().joinToString(", ")
                            }"
                        )
                    )
                }
            }

            // Check 5: Apps requesting Overlay Permission
            runSafeCheck("Overlay Apps", findings) {

                val overlayApps = mutableListOf<String>()

                val installedApps =
                    packageManager.getInstalledApplications(0)

                for (app in installedApps) {

                    if (app.packageName == appContext.packageName) {
                        continue
                    }

                    val isSystemApp =
                        (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) ||
                        (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0)

                    if (isSystemApp) continue

                    try {
                        val packageInfo = packageManager.getPackageInfo(
                            app.packageName,
                            PackageManager.GET_PERMISSIONS
                        )

                        val permissions =
                            packageInfo.requestedPermissions ?: emptyArray()

                        if (
                            "android.permission.SYSTEM_ALERT_WINDOW"
                            in permissions
                        ) {
                            overlayApps.add(
                                packageManager.getApplicationLabel(app)
                                    .toString()
                            )
                        }

                    } catch (e: Exception) {
                        // Skip inaccessible apps.
                    }
                }

                if (overlayApps.isNotEmpty()) {
                    findings.add(
                        Finding(
                            "OVERLAY_APPS",
                            "MEDIUM",
                            "Apps requesting overlay permission",
                            "Apps: ${
                                overlayApps.distinct().joinToString(", ")
                            }"
                        )
                    )
                }
            }

            // Calculate Risk Score
            var score = 100

            for (finding in findings) {

                score -= when (finding.severity) {
                    "HIGH" -> 30
                    "MEDIUM" -> 15
                    "LOW" -> 5
                    else -> 0
                }
            }

            score = score.coerceAtLeast(0)

            val report = RiskReport(
                score = score,
                scannedAt = System.currentTimeMillis(),
                findings = findings
            )

            // Return result on the Main Thread
            Handler(Looper.getMainLooper()).post {
                onResult(report)
            }

        }.start()
    }

    // Handle failures without crashing the host app
    private fun runSafeCheck(
        checkName: String,
        findings: MutableList<Finding>,
        check: () -> Unit
    ) {

        try {
            check()

        } catch (e: Exception) {

            findings.add(
                Finding(
                    "CHECK_FAILED",
                    "LOW",
                    "$checkName check failed",
                    e.message ?: "An unexpected error occurred."
                )
            )
        }
    }
}
