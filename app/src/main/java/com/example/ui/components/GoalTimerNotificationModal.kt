package com.example.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GOAL_TIMER_PRESETS_MINUTES
import com.example.model.GoalTimerState
import com.example.model.Habit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.parseHexColor

@Composable
fun GoalTimerNotificationModal(
    habit: Habit,
    timerState: GoalTimerState?,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveTimerAndReminder: (timerMinutes: Int, reminderEnabled: Boolean, reminderHour: Int, reminderMinute: Int) -> Unit,
    onSendGoalTestAlert: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val palette = LocalEvoPalette.current
    val accentColor = remember(habit.color) { parseHexColor(habit.color, palette.accentPrimary) }

    var selectedMinutes by remember(habit.id, habit.timerMinutes) {
        mutableIntStateOf(habit.timerMinutes.coerceIn(1, 240))
    }
    var customMinutesInput by remember(habit.id, habit.timerMinutes) {
        mutableStateOf(habit.timerMinutes.coerceIn(1, 240).toString())
    }
    var reminderEnabled by remember(habit.id, habit.reminderEnabled) {
        mutableStateOf(habit.reminderEnabled)
    }
    var reminderHour by remember(habit.id, habit.reminderHour) {
        mutableIntStateOf(habit.reminderHour.coerceIn(0, 23))
    }
    var reminderMinute by remember(habit.id, habit.reminderMinute) {
        mutableIntStateOf(habit.reminderMinute.coerceIn(0, 59))
    }

    val isTimerRunning = timerState?.isRunning == true
    val remainingSec = timerState?.remainingSeconds ?: (selectedMinutes * 60)
    val totalSec = (timerState?.totalSeconds ?: (selectedMinutes * 60)).coerceAtLeast(1)
    val progress = (1f - (remainingSec.toFloat() / totalSec.toFloat())).coerceIn(0f, 1f)
    val displayMm = (remainingSec / 60).toString().padStart(2, '0')
    val displaySs = (remainingSec % 60).toString().padStart(2, '0')

    val formattedTime = remember(reminderHour, reminderMinute) {
        val amPm = if (reminderHour >= 12) "PM" else "AM"
        val h12 = when {
            reminderHour == 0 -> 12
            reminderHour > 12 -> reminderHour - 12
            else -> reminderHour
        }
        val minStr = reminderMinute.toString().padStart(2, '0')
        "$h12:$minStr $amPm"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardPad = if (maxWidth < 340.dp || maxHeight < 500.dp) 16.dp else 22.dp
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth.coerceAtMost(440.dp))
                .heightIn(max = maxHeight)
                .clickable(enabled = false, onClick = {})
                .testTag("goal_timer_notification_modal"),
            cornerRadius = 28.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(cardPad)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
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
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 14.dp
                        ) {
                            HabitIcon(
                                iconName = habit.icon,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.title,
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Daily Goal Timer & Notification Alert",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    NeuCircleButton(
                        onClick = onDismiss,
                        size = 36.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Timer Modal",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Live Countdown Display & Controls Box
                NeuInsetBox(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTimerRunning) "FOCUS TIMER RUNNING • NOTIFICATION ACTIVE" else "READY FOR FOCUS SESSION",
                            color = if (isTimerRunning) palette.accentSecondary else palette.textMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )

                        Text(
                            text = "$displayMm:$displaySs",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isTimerRunning) accentColor else palette.textPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        // Progress Track
                        NeuInsetBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(accentColor, palette.accentSecondary)
                                        ),
                                        RoundedCornerShape(999.dp)
                                    )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeuPillButton(
                                onClick = onToggleTimer,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("modal_start_pause_timer_button"),
                                backgroundBrush = Brush.linearGradient(
                                    if (isTimerRunning) {
                                        listOf(palette.accentAmber, palette.accentFlame)
                                    } else {
                                        listOf(accentColor, palette.accentSecondary)
                                    }
                                ),
                                contentPadding = PaddingValues(vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isTimerRunning) "Pause Timer" else "Start Focus Timer",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            NeuPillButton(
                                onClick = onResetTimer,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("modal_reset_timer_button"),
                                contentPadding = PaddingValues(vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom Focus Timer Duration (Type or Step Any Minutes)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CUSTOM FOCUS TIMER DURATION (1–240 MINS)",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeuPillButton(
                            onClick = {
                                selectedMinutes = (selectedMinutes - 5).coerceIn(1, 240)
                                customMinutesInput = selectedMinutes.toString()
                                onSaveTimerAndReminder(selectedMinutes, reminderEnabled, reminderHour, reminderMinute)
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = "-5m",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        NeuPillButton(
                            onClick = {
                                selectedMinutes = (selectedMinutes - 1).coerceIn(1, 240)
                                customMinutesInput = selectedMinutes.toString()
                                onSaveTimerAndReminder(selectedMinutes, reminderEnabled, reminderHour, reminderMinute)
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = "-1m",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        NeuInsetBox(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(36.dp),
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = customMinutesInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    customMinutesInput = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed in 1..240) {
                                        selectedMinutes = parsed
                                        onSaveTimerAndReminder(parsed, reminderEnabled, reminderHour, reminderMinute)
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = accentColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        NeuPillButton(
                            onClick = {
                                selectedMinutes = (selectedMinutes + 1).coerceIn(1, 240)
                                customMinutesInput = selectedMinutes.toString()
                                onSaveTimerAndReminder(selectedMinutes, reminderEnabled, reminderHour, reminderMinute)
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = "+1m",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        NeuPillButton(
                            onClick = {
                                selectedMinutes = (selectedMinutes + 5).coerceIn(1, 240)
                                customMinutesInput = selectedMinutes.toString()
                                onSaveTimerAndReminder(selectedMinutes, reminderEnabled, reminderHour, reminderMinute)
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = "+5m",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GOAL_TIMER_PRESETS_MINUTES.forEach { mins ->
                            val isSelected = selectedMinutes == mins
                            NeuPillButton(
                                onClick = {
                                    selectedMinutes = mins
                                    customMinutesInput = mins.toString()
                                    onSaveTimerAndReminder(mins, reminderEnabled, reminderHour, reminderMinute)
                                },
                                isActive = isSelected,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("timer_preset_${mins}m"),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${mins}m",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (isSelected) accentColor else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Custom Daily Goal Notification Schedule
                NeuInsetBox(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (reminderEnabled) palette.accentSecondary else palette.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Custom Daily Goal Notification",
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (reminderEnabled) {
                                            "Scheduled daily at $formattedTime"
                                        } else {
                                            "Daily alarm turned off for this goal"
                                        },
                                        color = palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = !reminderEnabled
                                    onSaveTimerAndReminder(selectedMinutes, reminderEnabled, reminderHour, reminderMinute)
                                },
                                isActive = reminderEnabled,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_reminder_toggle_button")
                            ) {
                                Text(
                                    text = if (reminderEnabled) "ON" else "OFF",
                                    color = if (reminderEnabled) palette.accentSecondary else palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Fine-Tune Custom Hour, Custom Minute & AM/PM Steppers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = true
                                    reminderHour = (reminderHour + 23) % 24
                                    onSaveTimerAndReminder(selectedMinutes, true, reminderHour, reminderMinute)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp)
                            ) {
                                Text(
                                    text = "-1 Hr",
                                    color = palette.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = true
                                    reminderHour = (reminderHour + 1) % 24
                                    onSaveTimerAndReminder(selectedMinutes, true, reminderHour, reminderMinute)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp)
                            ) {
                                Text(
                                    text = "+1 Hr",
                                    color = accentColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = true
                                    reminderMinute = (reminderMinute + 59) % 60
                                    onSaveTimerAndReminder(selectedMinutes, true, reminderHour, reminderMinute)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp)
                            ) {
                                Text(
                                    text = "-1 Min",
                                    color = palette.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = true
                                    reminderMinute = (reminderMinute + 1) % 60
                                    onSaveTimerAndReminder(selectedMinutes, true, reminderHour, reminderMinute)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp)
                            ) {
                                Text(
                                    text = "+1 Min",
                                    color = palette.accentSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            NeuPillButton(
                                onClick = {
                                    reminderEnabled = true
                                    reminderMinute = (reminderMinute + 5) % 60
                                    onSaveTimerAndReminder(selectedMinutes, true, reminderHour, reminderMinute)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp)
                            ) {
                                Text(
                                    text = "+5 Min",
                                    color = palette.accentSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Native Clock TimePickerDialog Button for Any Custom Time
                        NeuPillButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, pickedHour, pickedMinute ->
                                        reminderEnabled = true
                                        reminderHour = pickedHour
                                        reminderMinute = pickedMinute
                                        onSaveTimerAndReminder(selectedMinutes, true, pickedHour, pickedMinute)
                                    },
                                    reminderHour,
                                    reminderMinute,
                                    false
                                ).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_custom_clock_picker_button"),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = palette.accentSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Pick Custom Notification Time on Clock ($formattedTime)",
                                    color = palette.accentSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Send Instant Test Notification for this Goal
                        NeuPillButton(
                            onClick = onSendGoalTestAlert,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_goal_test_alert_button"),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Send \"${habit.title}\" Timer Notification Now",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
