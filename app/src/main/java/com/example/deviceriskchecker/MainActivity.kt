package com.example.deviceriskchecker

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.deviceriskchecker.ui.theme.BrandBlue
import com.example.deviceriskchecker.ui.theme.BrandBlueDark
import com.example.deviceriskchecker.ui.theme.DeviceriskcheckerTheme
import com.example.deviceriskchecker.ui.theme.RiskHigh
import com.example.deviceriskchecker.ui.theme.RiskHighTintDark
import com.example.deviceriskchecker.ui.theme.RiskHighTintLight
import com.example.deviceriskchecker.ui.theme.RiskLow
import com.example.deviceriskchecker.ui.theme.RiskLowTintDark
import com.example.deviceriskchecker.ui.theme.RiskLowTintLight
import com.example.deviceriskchecker.ui.theme.RiskMedium
import com.example.deviceriskchecker.ui.theme.RiskMediumTintDark
import com.example.deviceriskchecker.ui.theme.RiskMediumTintLight
import com.example.deviceriskchecker.ui.theme.RiskSafe
import com.example.deviceriskchecker.ui.theme.RiskSafeTintDark
import com.example.deviceriskchecker.ui.theme.RiskSafeTintLight
import com.example.riskchecker.AppInfo
import com.example.riskchecker.Finding
import com.example.riskchecker.PermissionResult
import com.example.riskchecker.RiskChecker
import com.example.riskchecker.RiskReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_PERMISSION_LABELS = listOf(
    "Camera",
    "Microphone",
    "Location",
    "Contacts",
    "SMS",
    "Phone",
    "Draw over other apps"
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DeviceriskcheckerTheme {
                DeviceRiskCheckerScreen()
            }
        }
    }
}

@Composable
fun DeviceRiskCheckerScreen() {
    val context = LocalContext.current
    val checker = remember { RiskChecker(context) }

    var riskReport by remember { mutableStateOf<RiskReport?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var permissionInput by remember { mutableStateOf("") }
    var permissionResult by remember { mutableStateOf<PermissionResult?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var searchPerformed by remember { mutableStateOf(false) }

    DeviceRiskCheckerContent(
        riskReport = riskReport,
        isScanning = isScanning,
        permissionInput = permissionInput,
        permissionResult = permissionResult,
        isSearching = isSearching,
        searchPerformed = searchPerformed,
        onScanClick = {
            isScanning = true
            checker.scan { report ->
                riskReport = report
                isScanning = false
            }
        },
        onPermissionInputChange = { permissionInput = it },
        onSearchClick = {
            val labels = permissionInput
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            searchPerformed = true

            if (labels.isEmpty()) {
                permissionResult = PermissionResult(emptyList(), emptyList())
                return@DeviceRiskCheckerContent
            }

            isSearching = true
            Thread {
                val result = checker.getAppsByPermissions(labels)
                Handler(Looper.getMainLooper()).post {
                    permissionResult = result
                    isSearching = false
                }
            }.start()
        },
        onAppClick = { packageName ->
            checker.openAppSettings(packageName)
        }
    )
}

@Composable
private fun DeviceRiskCheckerContent(
    riskReport: RiskReport?,
    isScanning: Boolean,
    permissionInput: String,
    permissionResult: PermissionResult?,
    isSearching: Boolean,
    searchPerformed: Boolean,
    onScanClick: () -> Unit,
    onPermissionInputChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAppClick: (String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()

    val selectedLabels = remember(permissionInput) {
        permissionInput
            .split(",")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Brand Header
            HeaderSection(
                riskReport = riskReport,
                isScanning = isScanning,
                isDark = isDark
            )

            // Hero Score Gauge Card
            ScoreOverviewCard(
                riskReport = riskReport,
                isScanning = isScanning,
                isDark = isDark,
                onScanClick = onScanClick
            )

            // Security Findings Section
            FindingsSection(
                riskReport = riskReport,
                isDark = isDark
            )

            // App Permission Checker Card
            PermissionCheckerSection(
                permissionInput = permissionInput,
                selectedLabels = selectedLabels,
                isSearching = isSearching,
                searchPerformed = searchPerformed,
                permissionResult = permissionResult,
                isDark = isDark,
                onPermissionInputChange = onPermissionInputChange,
                onToggleQuickLabel = { label ->
                    val current = permissionInput
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toMutableList()
                    val existingIndex = current.indexOfFirst {
                        it.equals(label, ignoreCase = true)
                    }
                    if (existingIndex >= 0) {
                        current.removeAt(existingIndex)
                    } else {
                        current.add(label)
                    }
                    onPermissionInputChange(current.joinToString(", "))
                },
                onSearchClick = onSearchClick,
                onAppClick = onAppClick
            )

            // Footer hint
            Text(
                text = "Tap any scanned app to inspect or revoke permissions in Android Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun HeaderSection(
    riskReport: RiskReport?,
    isScanning: Boolean,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BrandBlue, BrandBlueDark)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                ShieldIcon(
                    color = Color.White,
                    size = 24.dp,
                    checked = riskReport != null && riskReport.score >= 75
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Device Risk Checker",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Security posture & permission audit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        val (statusText, statusColor, statusBg) = when {
            isScanning -> Triple(
                "SCANNING",
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primaryContainer
            )
            riskReport == null -> Triple(
                "READY",
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
            riskReport.score >= 75 -> Triple(
                "LOW RISK",
                RiskSafe,
                if (isDark) RiskSafeTintDark else RiskSafeTintLight
            )
            riskReport.score >= 45 -> Triple(
                "MODERATE",
                RiskMedium,
                if (isDark) RiskMediumTintDark else RiskMediumTintLight
            )
            else -> Triple(
                "AT RISK",
                RiskHigh,
                if (isDark) RiskHighTintDark else RiskHighTintLight
            )
        }

        StatusPill(
            text = statusText,
            textColor = statusColor,
            backgroundColor = statusBg
        )
    }
}

@Composable
private fun ScoreOverviewCard(
    riskReport: RiskReport?,
    isScanning: Boolean,
    isDark: Boolean,
    onScanClick: () -> Unit
) {
    val score = riskReport?.score
    val targetColor = when {
        score == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        score >= 75 -> RiskSafe
        score >= 45 -> RiskMedium
        else -> RiskHigh
    }
    val scoreColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 500),
        label = "scoreColor"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = if (score != null) score / 100f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "scoreProgress"
    )

    val scoreStatusLabel = when {
        isScanning -> "Analyzing device settings…"
        score == null -> "Run a scan to evaluate risk"
        score >= 75 -> "Good security posture"
        score >= 45 -> "Moderate exposure detected"
        else -> "High risk settings detected"
    }

    val scoreTint = when {
        score == null -> MaterialTheme.colorScheme.surfaceVariant
        score >= 75 -> if (isDark) RiskSafeTintDark else RiskSafeTintLight
        score >= 45 -> if (isDark) RiskMediumTintDark else RiskMediumTintLight
        else -> if (isDark) RiskHighTintDark else RiskHighTintLight
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val lastScannedText = remember(riskReport?.scannedAt) {
        riskReport?.scannedAt?.let { millis ->
            val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
            "Last scanned at ${fmt.format(Date(millis))}"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DEVICE SECURITY SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Radial Score Gauge
            Box(
                modifier = Modifier.size(168.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)

                    // Background track (240° gauge arc)
                    drawArc(
                        color = trackColor,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Animated score arc
                    if (animatedProgress > 0f) {
                        drawArc(
                            color = scoreColor,
                            startAngle = 150f,
                            sweepAngle = 240f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (score != null) "$score" else "—",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (score != null) scoreColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "out of 100",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = scoreTint
            ) {
                Text(
                    text = scoreStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (score != null) scoreColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            if (riskReport != null) {
                val highCount = riskReport.findings.count { it.severity == "HIGH" }
                val medCount = riskReport.findings.count { it.severity == "MEDIUM" }
                val lowCount = riskReport.findings.count { it.severity == "LOW" }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SeverityCountTile(
                        count = highCount,
                        label = "High",
                        color = RiskHigh,
                        backgroundColor = if (isDark) RiskHighTintDark.copy(alpha = 0.45f) else RiskHighTintLight,
                        modifier = Modifier.weight(1f)
                    )
                    SeverityCountTile(
                        count = medCount,
                        label = "Medium",
                        color = RiskMedium,
                        backgroundColor = if (isDark) RiskMediumTintDark.copy(alpha = 0.45f) else RiskMediumTintLight,
                        modifier = Modifier.weight(1f)
                    )
                    SeverityCountTile(
                        count = lowCount,
                        label = "Low",
                        color = RiskLow,
                        backgroundColor = if (isDark) RiskLowTintDark else RiskLowTintLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (lastScannedText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = lastScannedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onScanClick,
                enabled = !isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                )
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Scanning Device…",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    ShieldIcon(
                        color = MaterialTheme.colorScheme.onPrimary,
                        size = 18.dp,
                        checked = false
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (riskReport == null) "Scan Device" else "Scan Again",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SeverityCountTile(
    count: Int,
    label: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = color.copy(alpha = 0.9f),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun FindingsSection(
    riskReport: RiskReport?,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Security Findings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (riskReport != null) {
                val count = riskReport.findings.size
                val badgeText = when (count) {
                    0 -> "All clear"
                    1 -> "1 issue"
                    else -> "$count issues"
                }
                val badgeColor = if (count == 0) RiskSafe else MaterialTheme.colorScheme.onSurfaceVariant
                val badgeBg = if (count == 0) {
                    if (isDark) RiskSafeTintDark else RiskSafeTintLight
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                StatusPill(text = badgeText, textColor = badgeColor, backgroundColor = badgeBg)
            }
        }

        when {
            riskReport == null -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            ShieldIcon(
                                color = MaterialTheme.colorScheme.primary,
                                size = 20.dp,
                                checked = false
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Ready to inspect your device",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Checks Developer Options, USB Debugging, screen lock, accessibility, and overlay apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            riskReport.findings.isEmpty() -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) RiskSafeTintDark.copy(alpha = 0.5f) else RiskSafeTintLight,
                    border = BorderStroke(1.dp, RiskSafe.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(RiskSafe.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CheckIcon(color = RiskSafe, size = 20.dp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "No security issues detected",
                                style = MaterialTheme.typography.titleMedium,
                                color = RiskSafe
                            )
                            Text(
                                text = "All device security checks passed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    riskReport.findings.forEach { finding ->
                        FindingCard(finding = finding, isDark = isDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun FindingCard(
    finding: Finding,
    isDark: Boolean
) {
    val (accentColor, badgeBg) = when (finding.severity) {
        "HIGH" -> RiskHigh to if (isDark) RiskHighTintDark else RiskHighTintLight
        "MEDIUM" -> RiskMedium to if (isDark) RiskMediumTintDark else RiskMediumTintLight
        else -> RiskLow to if (isDark) RiskLowTintDark else RiskLowTintLight
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
        ) {
            // Left severity indicator bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = finding.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = finding.severity,
                        textColor = accentColor,
                        backgroundColor = badgeBg
                    )
                }

                Text(
                    text = finding.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionCheckerSection(
    permissionInput: String,
    selectedLabels: Set<String>,
    isSearching: Boolean,
    searchPerformed: Boolean,
    permissionResult: PermissionResult?,
    isDark: Boolean,
    onPermissionInputChange: (String) -> Unit,
    onToggleQuickLabel: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAppClick: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "App Permission Checker",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap quick filters or enter comma-separated permissions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick filter chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_PERMISSION_LABELS.forEach { label ->
                    val isSelected = selectedLabels.contains(label.lowercase(Locale.ROOT))
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleQuickLabel(label) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            OutlinedTextField(
                value = permissionInput,
                onValueChange = onPermissionInputChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Permissions") },
                placeholder = { Text("e.g. Camera, SMS, Location") },
                trailingIcon = {
                    if (permissionInput.isNotEmpty()) {
                        TextButton(onClick = { onPermissionInputChange("") }) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = false,
                maxLines = 3
            )

            Button(
                onClick = onSearchClick,
                enabled = !isSearching,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                )
            ) {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Searching Apps…",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    SearchIcon(
                        color = MaterialTheme.colorScheme.onPrimary,
                        size = 18.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Search Apps",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            AnimatedVisibility(
                visible = searchPerformed && !isSearching && permissionResult != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val result = permissionResult ?: return@AnimatedVisibility

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (result.unknownLabels.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) RiskHighTintDark.copy(alpha = 0.45f) else RiskHighTintLight,
                            border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "Unknown permissions: ${result.unknownLabels.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = RiskHigh,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (result.apps.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "No matching apps found for the selected permissions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Matching Apps",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                text = "${result.apps.size} found",
                                textColor = MaterialTheme.colorScheme.primary,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }

                        result.apps.forEach { app ->
                            AppResultCard(
                                app = app,
                                onClick = { onAppClick(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppResultCard(
    app: AppInfo,
    onClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        try {
            app.icon?.toBitmap()?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    val fallbackInitial = remember(app.appName) {
        app.appName.trim().firstOrNull()?.uppercase() ?: "A"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = fallbackInitial,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        StatusPill(
                            text = "SYSTEM",
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    app.matchedLabels.forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            ChevronRightIcon(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 18.dp
            )
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    textColor: Color,
    backgroundColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

// Crisp custom vector icons (zero extra icon-library dependency)

@Composable
private fun ShieldIcon(
    color: Color,
    size: Dp,
    checked: Boolean
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.22f)
            lineTo(w * 0.88f, h * 0.50f)
            cubicTo(w * 0.88f, h * 0.72f, w * 0.70f, h * 0.87f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.30f, h * 0.87f, w * 0.12f, h * 0.72f, w * 0.12f, h * 0.50f)
            lineTo(w * 0.12f, h * 0.22f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * 0.1f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        if (checked) {
            val check = Path().apply {
                moveTo(w * 0.33f, h * 0.50f)
                lineTo(w * 0.45f, h * 0.62f)
                lineTo(w * 0.68f, h * 0.38f)
            }
            drawPath(
                path = check,
                color = color,
                style = Stroke(width = w * 0.1f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun CheckIcon(
    color: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.2f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SearchIcon(
    color: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        drawCircle(
            color = color,
            radius = w * 0.28f,
            center = Offset(w * 0.42f, h * 0.42f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.63f, h * 0.63f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ChevronRightIcon(
    color: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Preview(showBackground = true, name = "Dashboard - Scanned")
@Composable
private fun DashboardScannedPreview() {
    DeviceriskcheckerTheme(darkTheme = false) {
        DeviceRiskCheckerContent(
            riskReport = RiskReport(
                score = 55,
                scannedAt = 1798370100000L,
                findings = listOf(
                    Finding(
                        id = "USB_DEBUGGING",
                        severity = "HIGH",
                        title = "USB Debugging enabled",
                        details = "USB debugging is enabled on this device."
                    ),
                    Finding(
                        id = "OVERLAY_APPS",
                        severity = "MEDIUM",
                        title = "Apps requesting overlay permission",
                        details = "Apps: Screen Recorder, Floating Notes"
                    )
                )
            ),
            isScanning = false,
            permissionInput = "Camera, Location",
            permissionResult = PermissionResult(
                apps = listOf(
                    AppInfo(
                        appName = "Sample Camera",
                        packageName = "com.example.camera",
                        icon = null,
                        matchedLabels = listOf("Camera", "Location"),
                        isSystemApp = false
                    )
                ),
                unknownLabels = emptyList()
            ),
            isSearching = false,
            searchPerformed = true,
            onScanClick = {},
            onPermissionInputChange = {},
            onSearchClick = {},
            onAppClick = {}
        )
    }
}
