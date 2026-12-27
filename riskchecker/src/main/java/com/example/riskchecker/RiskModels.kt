
package com.example.riskchecker

import android.graphics.drawable.Drawable
import org.json.JSONArray
import org.json.JSONObject

data class PermissionResult(
    val apps: List<AppInfo>,
    val unknownLabels: List<String>
)

data class AppInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable?,
    val matchedLabels: List<String>,
    val isSystemApp: Boolean
)

data class Finding(
    val id: String,
    val severity: String,
    val title: String,
    val details: String
)

data class RiskReport(
    val score: Int,
    val scannedAt: Long,
    val findings: List<Finding>
) {
    fun toJson(): String {
        val findingsArray = JSONArray()

        for (finding in findings) {
            val findingObject = JSONObject()
            findingObject.put("id", finding.id)
            findingObject.put("severity", finding.severity)
            findingObject.put("title", finding.title)
            findingObject.put("details", finding.details)

            findingsArray.put(findingObject)
        }

        val reportObject = JSONObject()
        reportObject.put("score", score)
        reportObject.put("scannedAt", scannedAt)
        reportObject.put("findings", findingsArray)

        return reportObject.toString(4)
    }
}
