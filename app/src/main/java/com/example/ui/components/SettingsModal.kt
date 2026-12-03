package com.example.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Habit
import com.example.model.MoodCorrelationCalculator
import com.example.model.StreakCalculator
import com.example.model.UserSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.parseHexColor
import java.util.Locale

@Composable
fun SettingsModal(
    settings: UserSettings,
    habits: List<Habit>,
    dailyMoods: Map<String, Int> = emptyMap(),
    initialTabIndex: Int = 0,
    isSyncingNow: Boolean,
    lastSyncedLabel: String,
    onSyncNow: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleNotifications: () -> Unit,
    onChangeReminderHour: (Int) -> Unit,
    onChangeReminderTime: (hour: Int, minute: Int) -> Unit = { h, _ -> onChangeReminderHour(h) },
    onSendTestNotification: () -> Unit,
    onExportData: () -> Unit,
    onOpenImportDialog: () -> Unit,
    onPromptClearAll: () -> Unit,
    onOpenFirstTimeSetup: () -> Unit = {},
    onSetRating: (Int) -> Unit,
    onSubmitReview: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val palette = LocalEvoPalette.current
    var activeTabIdx by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, 3)) }
    val tabs = remember { listOf("Prefs", "Insights", "Rate", "About") }

    val totalCheckins = remember(habits) { habits.sumOf { it.completedDates.size + it.partialDates.size } }
    val uniqueDays = remember(habits) {
        habits.flatMap { it.completedDates + it.partialDates }.distinct().size
    }
    val bestStreak = remember(habits) { StreakCalculator.calculateBestHabitStreak(habits) }
    val moodReport = remember(habits, dailyMoods) {
        MoodCorrelationCalculator.analyze(habits, dailyMoods)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val modalMaxWidth = maxWidth.coerceAtMost(460.dp)
        val modalMaxHeight = maxHeight.coerceAtMost(660.dp)

        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = modalMaxWidth)
                .heightIn(max = modalMaxHeight)
                .clickable(enabled = false, onClick = {})
                .testTag("settings_modal_sheet"),
            cornerRadius = 30.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header + Sliding Tab Track
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeuInsetBox(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .align(Alignment.CenterHorizontally),
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(0.dp)
                    ) {}

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            NeuInsetBox(
                                modifier = Modifier.size(36.dp),
                                cornerRadius = 12.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Settings",
                                color = palette.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        NeuCircleButton(
                            onClick = onDismiss,
                            size = 36.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Settings",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 4-Tab Track with Sliding Thumb
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .neuRecessed(palette = palette, cornerRadius = 16.dp)
                            .padding(4.dp)
                    ) {
                        val tabWidth = maxWidth / 4
                        val thumbOffset by animateDpAsState(
                            targetValue = tabWidth * activeTabIdx,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                            label = "settingsTabThumb"
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = thumbOffset)
                                .width(tabWidth)
                                .height(30.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgElevated, RoundedCornerShape(12.dp))
                                .border(BorderStroke(palette.borderWidth, palette.cardBorder), RoundedCornerShape(12.dp))
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            tabs.forEachIndexed { idx, label ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clickable { activeTabIdx = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label.uppercase(),
                                        color = if (activeTabIdx == idx) palette.accentPrimary else palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // =========================================================
                    // TAB 0: SOUND & DAILY REMINDER PREFERENCES
                    // =========================================================
                    if (activeTabIdx == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "PREFERENCES",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp
                                    )
                                }
                                NeuInsetBox(
                                    cornerRadius = 999.dp,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "MINIMAL LIGHT",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = palette.accentSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Sound Toggle Row
                            NeuInsetBox(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        HabitIcon(
                                            iconName = if (settings.soundEnabled) "fa-volume-high" else "fa-volume-xmark",
                                            tint = palette.accentPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Tap Sound",
                                            color = palette.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    NeuPillButton(
                                        onClick = onToggleSound,
                                        isActive = settings.soundEnabled,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (settings.soundEnabled) "ON" else "OFF",
                                            color = if (settings.soundEnabled) palette.accentPrimary else palette.textMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            // Daily Reminder Row
                            NeuInsetBox(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                val remHr = settings.reminderHour.toInt().coerceIn(0, 23)
                                val remMin = settings.reminderMinute.toInt().coerceIn(0, 59)
                                val amPm = if (remHr >= 12) "PM" else "AM"
                                val h12 = when {
                                    remHr == 0 -> 12
                                    remHr > 12 -> remHr - 12
                                    else -> remHr
                                }
                                val formattedGlobalTime =
                                    "${h12.toString().padStart(2, '0')}:${remMin.toString().padStart(2, '0')} $amPm"

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = palette.accentSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Daily Alert",
                                                    color = palette.textPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = formattedGlobalTime,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        NeuPillButton(
                                            onClick = onToggleNotifications,
                                            isActive = settings.notificationsEnabled,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("toggle_notifications_button")
                                        ) {
                                            Text(
                                                text = if (settings.notificationsEnabled) "ON" else "OFF",
                                                color = if (settings.notificationsEnabled) palette.accentSecondary else palette.textMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NeuPillButton(
                                            onClick = { onChangeReminderTime((remHr + 23) % 24, remMin) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("-1h", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        NeuPillButton(
                                            onClick = { onChangeReminderTime((remHr + 1) % 24, remMin) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("+1h", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        NeuPillButton(
                                            onClick = { onChangeReminderTime(remHr, (remMin + 59) % 60) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("-1m", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        NeuPillButton(
                                            onClick = { onChangeReminderTime(remHr, (remMin + 1) % 60) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("+1m", color = palette.accentSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NeuPillButton(
                                            onClick = {
                                                TimePickerDialog(
                                                    context,
                                                    { _, pickedHour, pickedMinute ->
                                                        onChangeReminderTime(pickedHour, pickedMinute)
                                                    },
                                                    remHr,
                                                    remMin,
                                                    false
                                                ).show()
                                            },
                                            modifier = Modifier.weight(1.6f),
                                            contentPadding = PaddingValues(vertical = 8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AccessTime,
                                                    contentDescription = null,
                                                    tint = palette.accentPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Pick Time",
                                                    color = palette.accentPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        NeuPillButton(
                                            onClick = onSendTestNotification,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("test_notification_button"),
                                            contentPadding = PaddingValues(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Test",
                                                color = palette.accentSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================
                    // TAB 1: MOOD INSIGHTS & OFFLINE BACKUP
                    // =========================================================
                    if (activeTabIdx == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "MOOD BOOSTERS",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (moodReport.loggedDays > 0) {
                                    NeuInsetBox(
                                        cornerRadius = 999.dp,
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", moodReport.averageMood)}/5 AVG",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = palette.accentSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            NeuInsetBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mood_correlation_insights_card"),
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (moodReport.loggedDays == 0 || moodReport.insights.isEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ill_insights_spark),
                                            contentDescription = null,
                                            modifier = Modifier.size(84.dp)
                                        )
                                        Text(
                                            text = if (moodReport.loggedDays == 0) {
                                                "Tap a mood face to unlock insights"
                                            } else {
                                                "Check off habits to spot patterns"
                                            },
                                            color = palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        moodReport.insights.take(5).forEachIndexed { idx, insight ->
                                            val hColor = remember(insight.habit.color) {
                                                parseHexColor(insight.habit.color, palette.accentPrimary)
                                            }
                                            val liftBadge = when {
                                                insight.hasComparisonBaseline && insight.moodLift >= 0.05f ->
                                                    String.format(Locale.US, "+%.1f boost", insight.moodLift)
                                                insight.hasComparisonBaseline && insight.moodLift <= -0.05f ->
                                                    String.format(Locale.US, "%.1f diff", insight.moodLift)
                                                else ->
                                                    "${insight.completedMoodDays}d"
                                            }
                                            val barFraction = (insight.avgMoodWithHabit / 5f).coerceIn(0.15f, 1f)

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(hColor.copy(alpha = 0.16f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            HabitIcon(
                                                                iconName = insight.habit.icon,
                                                                tint = hColor,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        Column {
                                                            Text(
                                                                text = "#${idx + 1} ${insight.habit.title}",
                                                                color = palette.textPrimary,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "${String.format(Locale.US, "%.1f", insight.avgMoodWithHabit)}/5",
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                color = palette.textSecondary,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = liftBadge,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        color = if (insight.moodLift >= 0f) palette.accentSecondary else palette.textMuted,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.textMuted.copy(alpha = 0.16f))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(barFraction)
                                                            .height(6.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    listOf(hColor, palette.accentSecondary)
                                                                )
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Stats & Data Backup
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = palette.accentSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "STATS & BACKUP",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatBox(
                                    value = habits.size.toString(),
                                    label = "HABITS",
                                    accent = palette.accentPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatBox(
                                    value = totalCheckins.toString(),
                                    label = "CHECK-INS",
                                    accent = palette.accentSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatBox(
                                    value = "${bestStreak}d",
                                    label = "BEST STREAK",
                                    accent = palette.accentFlame,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatBox(
                                    value = uniqueDays.toString(),
                                    label = "DAYS",
                                    accent = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NeuPillButton(
                                    onClick = onExportData,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.FileDownload, null, tint = palette.accentPrimary, modifier = Modifier.size(15.dp))
                                        Text("Export", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                NeuPillButton(
                                    onClick = onOpenImportDialog,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.FileUpload, null, tint = palette.accentSecondary, modifier = Modifier.size(15.dp))
                                        Text("Import", color = palette.accentSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }

                            NeuPillButton(
                                onClick = onOpenFirstTimeSetup,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_first_time_setup_button"),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = palette.accentPrimary, modifier = Modifier.size(15.dp))
                                    Text("Setup Wizard", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            NeuPillButton(
                                onClick = onSyncNow,
                                isActive = isSyncingNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sync_now_button"),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSyncingNow) Icons.Default.Sync else Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isSyncingNow) "Syncing..." else "Offline Sync ($lastSyncedLabel)",
                                        color = palette.accentSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            NeuPillButton(
                                onClick = onPromptClearAll,
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = palette.accentFlame, modifier = Modifier.size(15.dp))
                                    Text("Clear Data", color = palette.accentFlame, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    // =========================================================
                    // TAB 2: RATE US (PLAYFUL VECTOR STAR)
                    // =========================================================
                    if (activeTabIdx == 2) {
                        val ratingMessages = remember {
                            listOf("We can do better!", "Thanks for feedback", "Glad you like it!", "Awesome 4 stars!", "You made our day!")
                        }
                        val currentStars = settings.userRating.toInt().coerceIn(1, 5)

                        NeuInsetBox(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ill_celebrate_star),
                                    contentDescription = null,
                                    modifier = Modifier.size(68.dp)
                                )
                                Text(
                                    text = "Love Evo Habit?",
                                    color = palette.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = ratingMessages[currentStars - 1],
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    (1..5).forEach { star ->
                                        val active = star <= currentStars
                                        NeuCircleButton(
                                            onClick = { onSetRating(star) },
                                            size = 40.dp,
                                            isPressedState = active
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "$star Stars",
                                                tint = if (active) palette.accentAmber else palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                NeuPillButton(
                                    onClick = onSubmitReview,
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundBrush = Brush.linearGradient(
                                        listOf(palette.accentPrimary, palette.accentSecondary)
                                    ),
                                    contentPadding = PaddingValues(vertical = 11.dp)
                                ) {
                                    Text(
                                        text = "Submit Rating",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // TAB 3: ABOUT (DEVELOPED BY GROWTOTYPE) + VISUAL MICRO-GUIDE
                    // =========================================================
                    if (activeTabIdx == 3) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Developer Attribution Card (Developed by Growtotype)
                            NeuInsetBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_growtotype_card"),
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(18.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ill_about_emblem),
                                        contentDescription = "Evo Habit Emblem",
                                        modifier = Modifier.size(58.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Evo Habit",
                                                color = palette.textPrimary,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(palette.accentSecondary.copy(alpha = 0.14f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "v1.1.0",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    color = palette.accentSecondary,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Developed by Growtotype",
                                            color = palette.accentPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.testTag("about_developer_credit")
                                        )
                                        Text(
                                            text = "Minimalist offline habit tracker",
                                            color = palette.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Compact 2x2 Visual Micro-Guide Grid (Low Text, High Visual Clarity)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MicroGuideTile(
                                    icon = Icons.Default.TouchApp,
                                    tint = palette.accentAmber,
                                    title = "3-State Tap",
                                    hint = "Done • 50% • Rest",
                                    modifier = Modifier.weight(1f)
                                )
                                MicroGuideTile(
                                    icon = Icons.Default.AutoAwesome,
                                    tint = palette.accentSecondary,
                                    title = "Mood Boost",
                                    hint = "Mood → Top habits",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MicroGuideTile(
                                    icon = Icons.Default.BarChart,
                                    tint = palette.accentPrimary,
                                    title = "3 Visuals",
                                    hint = "Bars • Wheel • Pixels",
                                    modifier = Modifier.weight(1f)
                                )
                                MicroGuideTile(
                                    icon = Icons.Default.Security,
                                    tint = palette.accentFlame,
                                    title = "100% Offline",
                                    hint = "Private on device",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricStatBox(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    NeuInsetBox(
        modifier = modifier,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = palette.textMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MicroGuideTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    hint: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    NeuInsetBox(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = hint,
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
