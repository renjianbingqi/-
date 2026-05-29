package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.WhoopRecord
import com.example.ui.WhoopViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("whoop_scaffold")
                ) { innerPadding ->
                    WhoopDashboardScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhoopDashboardScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val viewModel: WhoopViewModel = viewModel(
        factory = WhoopViewModel.Companion.Factory(app)
    )

    // Collect daily records state from Room
    val history by viewModel.allHistory.collectAsStateWithLifecycle()
    val todayRecord by viewModel.todayRecord.collectAsStateWithLifecycle()

    // State controllers for dialog popup forms
    var showPhysioDialog by remember { mutableStateOf(false) }
    var showWorkoutDialog by remember { mutableStateOf(false) }

    // Active bottom tab controller
    var activeTab by remember { mutableStateOf(0) }

    // Today's Date display string
    val calendar = Calendar.getInstance()
    val dateDisplayStr = SimpleDateFormat("10月24日", Locale.CHINESE).format(calendar.time) // Fallback style static or current MM月dd日
    val calendarMonthDay = SimpleDateFormat("M月d日", Locale.CHINESE).format(calendar.time)
    val weekdayStr = SimpleDateFormat("EEEE", Locale.CHINESE).format(calendar.time)

    // Current metrics baseline (use todays record if logs exist, else default values)
    val curRecovery = todayRecord?.recovery ?: 0
    val curStrain = todayRecord?.strain ?: 0.0
    val curSleep = todayRecord?.sleepQuality ?: 0
    val curSleepHours = todayRecord?.sleepHours ?: 0.0
    val curHrv = todayRecord?.hrv ?: 0
    val curRhr = todayRecord?.rhr ?: 0

    // Format sleep hours to "Xh Ym" style for the high design polish
    val sleepWholeHours = curSleepHours.toInt()
    val sleepRemainingMinutes = ((curSleepHours - sleepWholeHours) * 60).toInt()
    val formattedSleepString = if (curRecovery == 0) "0h 0m" else "${sleepWholeHours}h ${sleepRemainingMinutes}m"

    Column(
        modifier = modifier
            .background(WhoopBackground)
            .fillMaxSize()
    ) {
        // ==========================================
        // 1. BRAND HEADER (Elegant Dark Theme Style)
        // ==========================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Circular Initials Badge with gradient (Indigo-Purple to match design template)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF6366F1), Color(0xFFA855F7))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "HP", // "Hu Po" 琥珀
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Column {
                    Text(
                        text = "$calendarMonthDay $weekdayStr",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "数据同步 刚刚",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Simple Info / Reset Action triggered in the settings zone
            IconButton(
                onClick = { viewModel.clearAllData() },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "重置模拟数据",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // ==========================================
        // 2. MAIN ACTIVE TAB CONTENT PORTPORT
        // ==========================================
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                0 -> { // TAB 0: OVERVIEW (Main Rings & Core indicators)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Core concentric visualizer ring
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WhoopConcentricRings(
                                strain = curStrain,
                                recovery = curRecovery,
                                sleep = curSleep,
                                modifier = Modifier.size(220.dp)
                            )

                            // Numerical display readout in direct center of rings
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (todayRecord == null) "--" else "$curRecovery",
                                        color = Color.White,
                                        fontSize = 58.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-1.5).sp
                                    )
                                    if (todayRecord != null) {
                                        Text(
                                            text = "%",
                                            color = TextSecondary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Light,
                                            modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
                                        )
                                    }
                                }

                                val recStatus = when {
                                    todayRecord == null -> "未录入指标"
                                    curRecovery >= 66 -> "恢复极佳"
                                    curRecovery >= 34 -> "恢复良好"
                                    else -> "生理受限"
                                }
                                val recColor = when {
                                    todayRecord == null -> TextSecondary
                                    curRecovery >= 66 -> WhoopRecoveryHigh
                                    curRecovery >= 34 -> WhoopRecoveryMid
                                    else -> WhoopRecoveryLow
                                }

                                Text(
                                    text = recStatus,
                                    color = recColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        // DOUBLE COLUMN METRICS GRID (As described in Mock Elegant Dark template)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Column 1: Strain Card with active horizontal track progress bar
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showWorkoutDialog = true },
                                colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, WhoopBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "今日负荷",
                                            color = TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Favorite, // represent "bolt" action safely
                                            contentDescription = null,
                                            tint = WhoopStrain,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Text(
                                        text = if (todayRecord == null) "0.0" else String.format(Locale.US, "%.1f", curStrain),
                                        color = Color.White,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )

                                    // Custom Horizontal Progress Bar Tracker
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.1f))
                                    ) {
                                        val strainPercentage = (curStrain / 21.0).toFloat().coerceIn(0f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(strainPercentage)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(WhoopStrain)
                                        )
                                    }
                                }
                            }

                            // Column 2: Sleep Card showing formatted duration and requirement
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showPhysioDialog = true },
                                colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, WhoopBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "极速睡眠",
                                            color = TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Star, // represents "bedtime"
                                            contentDescription = null,
                                            tint = WhoopSleep,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Text(
                                        text = formattedSleepString,
                                        color = Color.White,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )

                                    Text(
                                        text = if (curRecovery == 0) "今早尚未记录体征" else "需求量 $curSleep% 已满足",
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // SECONDARY STATS ROW (3-Column Layout from design HTML Mockup)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Column 1: Static / Real RHR
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhoopSurface)
                                    .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "静息心率",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = if (curRecovery == 0) "52" else "$curRhr",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = " bpm",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }

                            // Column 2: Autonomic HRV
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhoopSurface)
                                    .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "心率变异性",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = if (curRecovery == 0) "72" else "$curHrv",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = " ms",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }

                            // Column 3: Cardio Calories estimated
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhoopSurface)
                                    .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "卡路里消耗",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val caloriesEst = if (curStrain <= 0.0) "1.2k" else String.format(Locale.US, "%.1fk", 1.2 + (curStrain * 0.12))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = caloriesEst,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = " kcal",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // Coach Athletic Recommendations Alert Bar
                        val advice = getAthleticAdvice(curRecovery, curStrain)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(WhoopSurface)
                                .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(advice.color.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = advice.icon,
                                        contentDescription = "Coach Tip",
                                        tint = advice.color,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "自主神经平衡与运动建议",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = advice.message,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Today's subjective Note Journal
                        if (todayRecord != null && todayRecord?.notes?.isNotEmpty() == true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhoopSurface)
                                    .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Notes",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "今日体能生理感受备忘",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = todayRecord!!.notes,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // HIGH CONTRAST UNIQUE ACTION PILL BUTTON (Identical to layout spec)
                        Button(
                            onClick = { showWorkoutDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("primary_workout_record_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow, // add representing athletic start safely
                                    contentDescription = "Add",
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "开始运动负荷记录",
                                    color = Color.Black,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // Outlined Secondary Action Box for early morning indicators
                        OutlinedButton(
                            onClick = { showPhysioDialog = true },
                            border = BorderStroke(1.dp, WhoopBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Vitals",
                                    tint = WhoopRecoveryHigh,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "录入今晨心血管体征",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                1 -> { // TAB 1: TRENDS (Charts & Logs history)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "近7天体能周期与恢复力趋势",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )

                        // Combined Trend Canvas
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                            border = BorderStroke(1.dp, WhoopBorder),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "负荷/恢复双轨关联",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(WhoopStrain.copy(alpha = 0.5f))
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("负荷 (Strain)", color = TextSecondary, fontSize = 9.sp)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(WhoopRecoveryHigh)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("恢复 (Recovery)", color = TextSecondary, fontSize = 9.sp)
                                        }
                                    }
                                }

                                if (history.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("暂无心功周期图表", color = TextMuted, fontSize = 12.sp)
                                    }
                                } else {
                                    WhoopTrendChart(
                                        records = history.take(7).reversed(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                    )
                                }
                            }
                        }

                        // Details log of archives
                        Text(
                            text = "历史结算纪录",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        for (rec in history) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, WhoopBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rec.date,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        // Recovery Status pill
                                        val recBadgeColor = when {
                                            rec.recovery >= 66 -> WhoopRecoveryHigh
                                            rec.recovery >= 34 -> WhoopRecoveryMid
                                            else -> WhoopRecoveryLow
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(recBadgeColor.copy(alpha = 0.1f))
                                                .border(1.dp, recBadgeColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${rec.recovery}% 恢复",
                                                color = recBadgeColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Column {
                                            Text("生理应力 (Strain)", color = TextMuted, fontSize = 9.sp)
                                            Text("${rec.strain} / 21.0", color = WhoopStrain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text("实眠 (Sleep)", color = TextMuted, fontSize = 9.sp)
                                            Text("${String.format(Locale.US, "%.1f", rec.sleepHours)}小时 (${rec.sleepQuality}%)", color = WhoopSleep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text("心肺数据 (HRV/RHR)", color = TextMuted, fontSize = 9.sp)
                                            Text("${rec.hrv}ms / ${rec.rhr}bpm", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }

                                    if (rec.notes.isNotEmpty()) {
                                        Text(
                                            text = "随感：${rec.notes}",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                2 -> { // TAB 2: COMMUNITY ("社群")
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "琥珀智能体能社群",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "中国区精英玩家挑战俱乐部 • 全国连线",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WhoopRecoveryHigh.copy(alpha = 0.1f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "248位在线",
                                    color = WhoopRecoveryHigh,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Community motivational bio-balance card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = WhoopSurfaceElevated),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, WhoopBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "🏆 本周团队体能挑战赛",
                                    color = WhoopStrain,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "在不引发深度交感疲劳（不进入红色超限区）的前提下累计日常最高Cardiovascular Strain有氧负荷，达成中枢与外周最高稳态协调！",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        // Ranked member lists
                        val leaderboard = listOf(
                            LeaderboardMember(1, "张林 • 铁三资深客", 18.5, 94, "A+ 完美代偿"),
                            LeaderboardMember(2, "徐晓娜 • 极速越野", 15.2, 81, "A 恢复良好"),
                            LeaderboardMember(3, "刘大鹏 • 综合体能", 14.8, 76, "B 高效承载"),
                            LeaderboardMember(4, "陈娜 • 马拉松狂热", 16.4, 45, "C 分段超限"),
                            LeaderboardMember(5, "赵天一 • 心血管减压", 6.2, 88, "A+ 极速稳压")
                        )

                        Text(
                            text = "群组成员今日指标排行",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        for (member in leaderboard) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WhoopSurface)
                                    .border(1.dp, WhoopBorder, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (member.rank <= 3) WhoopStrain.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${member.rank}",
                                            color = if (member.rank <= 3) WhoopStrain else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = member.name,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "今日消耗负荷: ${member.strainString}",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                val recColor = when {
                                    member.recovery >= 66 -> WhoopRecoveryHigh
                                    member.recovery >= 34 -> WhoopRecoveryMid
                                    else -> WhoopRecoveryLow
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${member.recovery}%",
                                        color = recColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = member.label,
                                        color = TextMuted,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                3 -> { // TAB 3: PROFILE ("我的")
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "设备与生物自主信息 setting",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )

                        // Hardware sensor status card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, WhoopBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "琥珀手环 Series 3 Pro",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "通过低功耗蓝牙 (BLE 5.3) 连接",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(WhoopRecoveryHigh)
                                    )
                                }

                                HorizontalDivider(color = WhoopBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("发射功率/无线信号", color = TextSecondary, fontSize = 11.sp)
                                    Text("极强 -55dBm", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("电量储存情况", color = TextSecondary, fontSize = 11.sp)
                                    Text("85% 充足", color = WhoopRecoveryHigh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Biological health configurations
                        Text(
                            text = "个性化运动量阈值 (Athletic Max)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = WhoopSurface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, WhoopBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("极限心率 (Max Cardiac Heart Rate)", color = TextSecondary, fontSize = 12.sp)
                                    Text("195 bpm", color = WhoopStrain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(color = WhoopBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("同步系统健康数据库授权", color = TextSecondary, fontSize = 12.sp)
                                    Text("已授权 • 刚刚", color = WhoopRecoveryHigh, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Danger reset button
                        Button(
                            onClick = { viewModel.clearAllData() },
                            colors = ButtonDefaults.buttonColors(containerColor = WhoopRecoveryLow.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WhoopRecoveryLow.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                "清除所有日志并重置原始基准数据",
                                color = WhoopRecoveryLow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }

        // ==========================================
        // 3. PERSISTENT NAVIGATION BAR (Athletic Style)
        // ==========================================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF121212),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nav Button 0: Overview
                BottomNavButton(
                    icon = if (activeTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                    label = "概览",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 }
                )

                // Nav Button 1: Trends
                BottomNavButton(
                    icon = if (activeTab == 1) Icons.Filled.DateRange else Icons.Outlined.DateRange,
                    label = "趋势",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 }
                )

                // Nav Button 2: Community
                BottomNavButton(
                    icon = if (activeTab == 2) Icons.Filled.Share else Icons.Outlined.Share,
                    label = "社群",
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 }
                )

                // Nav Button 3: User Details Settings
                BottomNavButton(
                    icon = if (activeTab == 3) Icons.Filled.Person else Icons.Outlined.Person,
                    label = "我的",
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 }
                )
            }
        }
    }

    // ==========================================
    // DIALOG POPUP: BIOMETRICS LOGGER
    // ==========================================
    if (showPhysioDialog) {
        Dialog(onDismissRequest = { showPhysioDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = WhoopSurfaceElevated),
                border = BorderStroke(1.dp, WhoopBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "🌞 录入今晨心血管自主体征",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "每天早上醒来录入，用于计算当天的精力恢复（Recovery）和大脑运动负荷承受度限制。",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    // Slider 1: Sleep Hours
                    var hours by remember { mutableStateOf(7.5f) }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("睡眠时间", color = Color.White, fontSize = 13.sp)
                            Text(
                                String.format(Locale.US, "%.1f 小时", hours),
                                color = WhoopSleep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Slider(
                            value = hours,
                            onValueChange = { hours = it },
                            valueRange = 3f..12f,
                            steps = 18,
                            colors = SliderDefaults.colors(
                                thumbColor = WhoopSleep,
                                activeTrackColor = WhoopSleep,
                                inactiveTrackColor = WhoopBorder
                            )
                        )
                    }

                    // Slider 2: HRV
                    var hrv by remember { mutableStateOf(65f) }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("心率变异性 (HRV)", color = Color.White, fontSize = 13.sp)
                            Text(
                                "${hrv.toInt()} ms",
                                color = WhoopRecoveryHigh,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Slider(
                            value = hrv,
                            onValueChange = { hrv = it },
                            valueRange = 25f..130f,
                            colors = SliderDefaults.colors(
                                thumbColor = WhoopRecoveryHigh,
                                activeTrackColor = WhoopRecoveryHigh,
                                inactiveTrackColor = WhoopBorder
                            )
                        )
                    }

                    // Slider 3: RHR
                    var rhr by remember { mutableStateOf(56f) }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("清晨静息心率 (RHR)", color = Color.White, fontSize = 13.sp)
                            Text(
                                "${rhr.toInt()} bpm",
                                color = WhoopStrain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Slider(
                            value = rhr,
                            onValueChange = { rhr = it },
                            valueRange = 40f..95f,
                            colors = SliderDefaults.colors(
                                thumbColor = WhoopStrain,
                                activeTrackColor = WhoopStrain,
                                inactiveTrackColor = WhoopBorder
                            )
                        )
                    }

                    // Text Input Note
                    var noteText by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("记录身体主观感知 选项", color = TextSecondary) },
                        placeholder = { Text("例如：无酸痛，昨晚睡得很平稳", color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = WhoopRecoveryHigh,
                            unfocusedBorderColor = WhoopBorder
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("physio_note_input")
                    )

                    // LIVE RECONSTRUCTION PREVIEW
                    val previewSleep = min(100, ((hours / 8.0) * 100).toInt())
                    val previewHrvRatio = hrv.toDouble() / 65.0
                    val previewRhrFactor = 1.2 - (rhr.toDouble() / 56.0)
                    val previewSleepFactor = previewSleep.toDouble() / 100.0
                    val previewRecovery = min(99, max(1, ((0.45 * previewHrvRatio + 0.35 * previewRhrFactor + 0.20 * previewSleepFactor) * 85.0).toInt()))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(WhoopBackground)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("💡 预估当天恢复度", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            "$previewRecovery%",
                            color = when {
                                previewRecovery >= 66 -> WhoopRecoveryHigh
                                previewRecovery >= 34 -> WhoopRecoveryMid
                                else -> WhoopRecoveryLow
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                    }

                    // Confirm Action Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPhysioDialog = false },
                            border = BorderStroke(1.dp, WhoopBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("取消", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.logPhysiologicalData(
                                    sleepHours = hours.toDouble(),
                                    hrv = hrv.toInt(),
                                    rhr = rhr.toInt(),
                                    notes = noteText.ifEmpty { "今日体能状态良好，准备开始训练。" }
                                )
                                showPhysioDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhoopRecoveryHigh),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("submit_physio_button")
                        ) {
                            Text("保存录入", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    // ==========================================
    // DIALOG POPUP: WORKOUT CARDIO SESSION LOGGER
    // ==========================================
    if (showWorkoutDialog) {
        Dialog(onDismissRequest = { showWorkoutDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = WhoopSurfaceElevated),
                border = BorderStroke(1.dp, WhoopBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "🏋️‍♂️ 记录专项运动训练",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "输入本段运动的时长和自觉用力评度 (RPE)，心血管负荷 (0-21) 将据此增量并实时累积结算。",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    // Choose Sport Session Type
                    var selectedSport by remember { mutableStateOf("跑步") }
                    val sportsList = listOf("跑步", "力量训练", "高强度耐力", "瑜伽/核心", "搏击操/游泳")
                    Column {
                        Text("运动专项", color = Color.White, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (sport in sportsList) {
                                val isSelected = sport == selectedSport
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) WhoopStrain else WhoopSurface)
                                        .border(1.dp, if (isSelected) WhoopStrain else WhoopBorder, RoundedCornerShape(8.dp))
                                        .clickable { selectedSport = sport }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        sport,
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Slider 1: Duration Mins
                    var duration by remember { mutableStateOf(45f) }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("运动时长 (Duration)", color = Color.White, fontSize = 13.sp)
                            Text("${duration.toInt()} 分钟", color = WhoopStrain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Slider(
                            value = duration,
                            onValueChange = { duration = it },
                            valueRange = 10f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = WhoopStrain,
                                activeTrackColor = WhoopStrain,
                                inactiveTrackColor = WhoopBorder
                            )
                        )
                    }

                    // Slider 2: Perceived Exertion Intensity (1-10)
                    var rpeIntensity by remember { mutableStateOf(6f) }
                    val intensityDesc = when {
                        rpeIntensity <= 3f -> "轻松：体温微热，可完整对话"
                        rpeIntensity <= 6f -> "中等强度：开始出汗，勉强能交谈"
                        rpeIntensity <= 8f -> "高负荷：呼吸急促，不能完整连段"
                        else -> "极限冲击：全力爆发，近乎窒息"
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("自觉强度评级 (RPE)", color = Color.White, fontSize = 13.sp)
                            Text(
                                "${rpeIntensity.toInt()} 级",
                                color = WhoopRecoveryHigh,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Slider(
                            value = rpeIntensity,
                            onValueChange = { rpeIntensity = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = WhoopRecoveryHigh,
                                activeTrackColor = WhoopRecoveryHigh,
                                inactiveTrackColor = WhoopBorder
                            )
                        )
                        Text(
                            intensityDesc,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    // Confirm buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showWorkoutDialog = false },
                            border = BorderStroke(1.dp, WhoopBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("取消", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.logWorkout(
                                    durationMins = duration.toDouble(),
                                    intensity = rpeIntensity.toInt()
                                )
                                showWorkoutDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhoopStrain),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("submit_workout_button")
                        ) {
                            Text("保存训练", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// CUSTOM RENDERING: CONCENTRIC CIRCLE DIALS
// ==========================================
@Composable
fun WhoopConcentricRings(
    strain: Double,
    recovery: Int,
    sleep: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sizeMin = size.minDimension
        val strokeWidth = 11.dp.toPx()
        val spacing = 7.dp.toPx()

        val centerX = size.width / 2
        val centerY = size.height / 2
        val startAngle = -90f

        // 1. SLEEP RING (Innermost)
        val rSleep = sizeMin / 2 - strokeWidth / 2 - (strokeWidth + spacing) * 2
        // background track
        drawArc(
            color = WhoopSleep.copy(alpha = 0.08f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(centerX - rSleep, centerY - rSleep),
            size = Size(rSleep * 2, rSleep * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        // active indicators
        val sleepSweep = 360f * (sleep / 100f)
        drawArc(
            color = WhoopSleep,
            startAngle = startAngle,
            sweepAngle = sleepSweep,
            useCenter = false,
            topLeft = Offset(centerX - rSleep, centerY - rSleep),
            size = Size(rSleep * 2, rSleep * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // 2. STRAIN RING (Middle)
        val rStrain = sizeMin / 2 - strokeWidth / 2 - (strokeWidth + spacing) * 1
        // background track
        drawArc(
            color = WhoopStrain.copy(alpha = 0.08f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(centerX - rStrain, centerY - rStrain),
            size = Size(rStrain * 2, rStrain * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        // active indicators
        val strainNormalized = min(21.0, strain) / 21.0
        val strainSweep = 360f * strainNormalized.toFloat()
        drawArc(
            color = WhoopStrain,
            startAngle = startAngle,
            sweepAngle = strainSweep,
            useCenter = false,
            topLeft = Offset(centerX - rStrain, centerY - rStrain),
            size = Size(rStrain * 2, rStrain * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // 3. RECOVERY RING (Outermost)
        val rRec = sizeMin / 2 - strokeWidth / 2
        // background track
        drawArc(
            color = Color.White.copy(alpha = 0.04f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(centerX - rRec, centerY - rRec),
            size = Size(rRec * 2, rRec * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        // active indicators
        val recSweep = 360f * (recovery / 100f)
        val recColor = when {
            recovery == 0 -> Color.White.copy(alpha = 0.2f)
            recovery >= 66 -> WhoopRecoveryHigh
            recovery >= 34 -> WhoopRecoveryMid
            else -> WhoopRecoveryLow
        }
        drawArc(
            color = recColor,
            startAngle = startAngle,
            sweepAngle = recSweep,
            useCenter = false,
            topLeft = Offset(centerX - rRec, centerY - rRec),
            size = Size(rRec * 2, rRec * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

// ==========================================
// CUSTOM RENDERING: HISTORICAL CORRELATION GRAPH
// ==========================================
@Composable
fun WhoopTrendChart(
    records: List<WhoopRecord>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val paddingLeft = 32.dp.toPx()
        val paddingRight = 16.dp.toPx()
        val paddingTop = 16.dp.toPx()
        val paddingBottom = 24.dp.toPx()

        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom

        if (records.isEmpty()) return@Canvas

        val stepX = chartWidth / (records.size - 1).coerceAtLeast(1)

        val inputSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outputSdf = SimpleDateFormat("MM.dd", Locale.US)

        // 1. Render grids
        val gridLines = 3
        for (g in 0..gridLines) {
            val y = paddingTop + (chartHeight * g / gridLines)
            drawLine(
                color = WhoopBorder.copy(alpha = 0.4f),
                start = Offset(paddingLeft, y),
                end = Offset(width - paddingRight, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val recoveryPoints = ArrayList<Offset>()

        // 2. Render each day
        records.forEachIndexed { index, record ->
            val x = paddingLeft + (index * stepX)

            // Strain Bar
            val strainFloat = record.strain.toFloat()
            val strainHeightRatio = (strainFloat / 21f).coerceIn(0f, 1f)
            val barHeight = chartHeight * strainHeightRatio
            val barWidth = 12.dp.toPx()

            drawRoundRect(
                color = WhoopStrain.copy(alpha = 0.45f),
                topLeft = Offset(x - barWidth / 2, paddingTop + chartHeight - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Recovery Point
            val recValue = record.recovery.toFloat()
            val recHeightRatio = 1f - (recValue / 100f)
            val recY = paddingTop + (chartHeight * recHeightRatio)
            val point = Offset(x, recY)
            recoveryPoints.add(point)

            // Bottom ticks indicators
            drawCircle(
                color = WhoopBorder,
                radius = 2.dp.toPx(),
                center = Offset(point.x, height - paddingBottom + 6.dp.toPx())
            )
        }

        // 3. Connect lines
        if (recoveryPoints.size > 1) {
            val path = Path()
            path.moveTo(recoveryPoints[0].x, recoveryPoints[0].y)
            for (i in 1 until recoveryPoints.size) {
                path.lineTo(recoveryPoints[i].x, recoveryPoints[i].y)
            }
            drawPath(
                path = path,
                color = WhoopRecoveryHigh.copy(alpha = 0.85f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 4. Recovery points coordinates overlay
        recoveryPoints.forEachIndexed { idx, point ->
            val recVal = records[idx].recovery
            val pointColor = when {
                recVal >= 66 -> WhoopRecoveryHigh
                recVal >= 34 -> WhoopRecoveryMid
                else -> WhoopRecoveryLow
            }

            drawCircle(
                color = WhoopBackground,
                radius = 4.5.dp.toPx(),
                center = point
            )

            drawCircle(
                color = pointColor,
                radius = 3.5.dp.toPx(),
                center = point
            )
        }
    }
}

// Bottom nav element component helper
@Composable
fun BottomNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(
                onClick = onClick,
                indication = androidx.compose.foundation.LocalIndication.current,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) WhoopRecoveryHigh else TextMuted,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            color = if (selected) WhoopRecoveryHigh else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// Leaderboard Entity for Tab 2
private data class LeaderboardMember(
    val rank: Int,
    val name: String,
    val strain: Double,
    val recovery: Int,
    val label: String
) {
    val strainString: String get() = String.format(Locale.US, "%.1f", strain)
}

// Coach advice structure
private data class AthleticAdvice(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val message: String
)

private fun getAthleticAdvice(recovery: Int, strain: Double): AthleticAdvice {
    return when {
        recovery == 0 -> AthleticAdvice(
            icon = Icons.Default.Info,
            color = Color.White,
            message = "请输入并录入你清晨静息生理指标，琥珀智能教练将即刻为你量身评估今日的心血管运动承受力上限。"
        )
        recovery >= 66 -> {
            val maxStrainAllowed = 15.0 + (recovery - 66) * 0.15
            AthleticAdvice(
                icon = Icons.Default.Star,
                color = WhoopRecoveryHigh,
                message = "🟢 你的心外周变异性和自主神经元负荷处于极佳（Peak）。非常适合进行高负荷抗阻力量或中长距离耐力有氧冲刺（极限上限：${String.format(Locale.US, "%.1f", maxStrainAllowed)}）。"
            )
        }
        recovery >= 34 -> {
            AthleticAdvice(
                icon = Icons.Default.LocationOn,
                color = WhoopRecoveryMid,
                message = "🟡 你的副交感指数和神经机能状况稳固（Sturdy）。能够稳步承担标准节奏有氧跑或肌力恢复，但建议今日避免过度挑战体能极值以防过载，目标负荷 8.0-12.0。"
            )
        }
        else -> {
            AthleticAdvice(
                icon = Icons.Default.Warning,
                color = WhoopRecoveryLow,
                message = "🔴 警报！心变异率呈交感超群退行性，免疫与神经元偏向缺能状态（Overreaching）。今日严禁任何负压突击与大强度体位刺激，优先进行深度舒眠拉伸调整，目标限制 < 4.5。"
            )
        }
    }
}
