package com.example.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AVAILABLE_COLORS
import com.example.model.AVAILABLE_ICONS
import com.example.model.GOAL_TIMER_PRESETS_MINUTES
import com.example.model.Habit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.parseHexColor

@Composable
fun CreateHabitModal(
    selectedIcon: String,
    selectedColorHex: String,
    onSelectIcon: (String) -> Unit,
    onSelectColor: (String) -> Unit,
    onDismiss: () -> Unit,
    onSaveHabit: (
        title: String,
        subtitle: String,
        timerMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val palette = LocalEvoPalette.current
    var titleText by remember { mutableStateOf("") }
    var subtitleText by remember { mutableStateOf("") }
    var selectedTimerMinutes by remember { mutableIntStateOf(25) }
    var customMinutesInput by remember { mutableStateOf("25") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var reminderHour by remember { mutableIntStateOf(20) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    val selectedAccent = remember(selectedColorHex) { parseHexColor(selectedColorHex, palette.accentPrimary) }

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
                .testTag("create_habit_sheet"),
            cornerRadius = 28.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(cardPad)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Drag Handle
                NeuInsetBox(
                    modifier = Modifier
                        .width(48.dp)
                        .height(6.dp)
                        .align(Alignment.CenterHorizontally),
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {}

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create New Habit",
                            color = palette.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Build your daily ritual with soft tactile tracking",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    NeuCircleButton(
                        onClick = onDismiss,
                        size = 36.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Habit Title Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HABIT TITLE",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    NeuInsetBox(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HabitIcon(
                                iconName = selectedIcon,
                                tint = selectedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (titleText.isEmpty()) {
                                    Text(
                                        text = "e.g., Read 20 Pages, Meditation...",
                                        color = palette.textMuted,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                BasicTextField(
                                    value = titleText,
                                    onValueChange = { if (it.length <= 42) titleText = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        color = palette.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    cursorBrush = SolidColor(palette.accentPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("habit_title_input")
                                )
                            }
                        }
                    }
                }

                // Category / Target Note Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CATEGORY / TARGET NOTE",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    NeuInsetBox(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (subtitleText.isEmpty()) {
                                Text(
                                    text = "e.g., 45 mins focus • Mind & Craft",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            BasicTextField(
                                value = subtitleText,
                                onValueChange = { if (it.length <= 34) subtitleText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(palette.accentPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("habit_subtitle_input")
                            )
                        }
                    }
                }

                // Icon Picker Grid (2 rows of 6)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CHOOSE ICON",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    AVAILABLE_ICONS.chunked(6).forEach { rowIcons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowIcons.forEach { ic ->
                                val isSel = ic == selectedIcon
                                NeuPillButton(
                                    onClick = { onSelectIcon(ic) },
                                    isActive = isSel,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    HabitIcon(
                                        iconName = ic,
                                        tint = if (isSel) selectedAccent else palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Accent Color Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GLOW ACCENT COLOR",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AVAILABLE_COLORS.forEach { colorOpt ->
                            val isSel = colorOpt.hex.equals(selectedColorHex, ignoreCase = true)
                            val col = parseHexColor(colorOpt.hex)
                            Box(
                                modifier = Modifier
                                    .size(if (isSel) 38.dp else 34.dp)
                                    .clip(CircleShape)
                                    .background(col, CircleShape)
                                    .then(
                                        if (isSel) {
                                            Modifier.border(BorderStroke(2.5.dp, Color.White), CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onSelectColor(colorOpt.hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = colorOpt.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom Goal Focus Timer Duration Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = selectedAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "CUSTOM FOCUS TIMER (MINS)",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Text(
                            text = "${selectedTimerMinutes} min countdown",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = selectedAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Custom Minutes Input + Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeuPillButton(
                            onClick = {
                                selectedTimerMinutes = (selectedTimerMinutes - 5).coerceIn(1, 240)
                                customMinutesInput = selectedTimerMinutes.toString()
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 7.dp)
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
                                selectedTimerMinutes = (selectedTimerMinutes - 1).coerceIn(1, 240)
                                customMinutesInput = selectedTimerMinutes.toString()
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 7.dp)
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
                                .height(34.dp),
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
                                        selectedTimerMinutes = parsed
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = selectedAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(selectedAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        NeuPillButton(
                            onClick = {
                                selectedTimerMinutes = (selectedTimerMinutes + 1).coerceIn(1, 240)
                                customMinutesInput = selectedTimerMinutes.toString()
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 7.dp)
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
                                selectedTimerMinutes = (selectedTimerMinutes + 5).coerceIn(1, 240)
                                customMinutesInput = selectedTimerMinutes.toString()
                            },
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 7.dp)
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
                            val isSelected = selectedTimerMinutes == mins
                            NeuPillButton(
                                onClick = {
                                    selectedTimerMinutes = mins
                                    customMinutesInput = mins.toString()
                                },
                                isActive = isSelected,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("create_habit_timer_${mins}m"),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${mins}m",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (isSelected) selectedAccent else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Custom Daily Goal Notification Time Picker
                NeuInsetBox(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    val amPm = if (reminderHour >= 12) "PM" else "AM"
                    val h12 = when {
                        reminderHour == 0 -> 12
                        reminderHour > 12 -> reminderHour - 12
                        else -> reminderHour
                    }
                    val minStr = reminderMinute.toString().padStart(2, '0')
                    val formattedTime = "${h12.toString().padStart(2, '0')}:$minStr $amPm"

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = "Custom Goal Notification Time",
                                        color = palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (reminderEnabled) "Notifies daily at $formattedTime" else "Daily notification disabled",
                                        color = palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            NeuPillButton(
                                onClick = { reminderEnabled = !reminderEnabled },
                                isActive = reminderEnabled,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (reminderEnabled) "ON" else "OFF",
                                    color = if (reminderEnabled) palette.accentSecondary else palette.textMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (reminderEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeuPillButton(
                                    onClick = { reminderHour = (reminderHour + 23) % 24 },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "-1 Hr",
                                        color = palette.textSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                NeuPillButton(
                                    onClick = { reminderHour = (reminderHour + 1) % 24 },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "+1 Hr",
                                        color = palette.accentPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                NeuPillButton(
                                    onClick = { reminderMinute = (reminderMinute + 59) % 60 },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "-1 Min",
                                        color = palette.textSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                NeuPillButton(
                                    onClick = { reminderMinute = (reminderMinute + 1) % 60 },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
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
                                        reminderHour = if (reminderHour >= 12) reminderHour - 12 else reminderHour + 12
                                    },
                                    modifier = Modifier.weight(0.95f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = amPm,
                                        color = selectedAccent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            NeuPillButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, pickedHour, pickedMinute ->
                                            reminderEnabled = true
                                            reminderHour = pickedHour
                                            reminderMinute = pickedMinute
                                        },
                                        reminderHour,
                                        reminderMinute,
                                        false
                                    ).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Pick Custom Time on Clock ($formattedTime)",
                                        color = palette.accentSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeuPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeuPillButton(
                        onClick = {
                            if (titleText.isNotBlank()) {
                                val resolvedSubtitle = subtitleText.trim().ifBlank {
                                    "${selectedTimerMinutes} mins focus • Daily Goal"
                                }
                                onSaveHabit(
                                    titleText.trim(),
                                    resolvedSubtitle,
                                    selectedTimerMinutes,
                                    reminderEnabled,
                                    reminderHour,
                                    reminderMinute
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_habit_button"),
                        backgroundBrush = Brush.linearGradient(
                            listOf(palette.accentPrimary, palette.accentSecondary)
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Save Habit",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialogModal(
    title: String,
    description: String,
    iconName: String = "fa-triangle-exclamation",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalEvoPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .clickable(enabled = false, onClick = {}),
            cornerRadius = 28.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeuInsetBox(
                    modifier = Modifier.size(48.dp),
                    isCircle = true
                ) {
                    HabitIcon(
                        iconName = iconName,
                        tint = palette.accentFlame,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = description,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeuPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeuPillButton(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_dialog_action_button"),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text(
                            text = "Confirm",
                            color = palette.accentFlame,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImportJsonDialogModal(
    onImportJson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalEvoPalette.current
    var jsonText by remember { mutableStateOf("") }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth.coerceAtMost(400.dp))
                .heightIn(max = maxHeight)
                .clickable(enabled = false, onClick = {}),
            cornerRadius = 28.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Import Backup JSON",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Paste your exported Evo Habit or NeuHabit JSON backup below to restore habits and streaks:",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                NeuInsetBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (jsonText.isEmpty()) {
                            Text(
                                text = "{\n  \"app\": \"EvoHabit\",\n  \"habits\": [...]\n}",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        BasicTextField(
                            value = jsonText,
                            onValueChange = { jsonText = it },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textPrimary,
                                fontSize = 11.sp
                            ),
                            cursorBrush = SolidColor(palette.accentPrimary),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeuPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    NeuPillButton(
                        onClick = {
                            if (jsonText.isNotBlank()) {
                                onImportJson(jsonText.trim())
                            }
                        },
                        modifier = Modifier.weight(1f),
                        backgroundBrush = Brush.linearGradient(
                            listOf(palette.accentPrimary, palette.accentSecondary)
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = "Restore Backup",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineSyncCenterModal(
    habits: List<Habit>,
    isSyncingNow: Boolean,
    lastSyncedLabel: String,
    onSyncNow: () -> Unit,
    onExportBackup: () -> Unit,
    onOpenImportDialog: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalEvoPalette.current
    val totalCheckins = remember(habits) { habits.sumOf { it.completedDates.size } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth.coerceAtMost(460.dp))
                .heightIn(max = maxHeight)
                .clickable(enabled = false, onClick = {})
                .testTag("offline_sync_center_modal"),
            cornerRadius = 28.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(if (maxWidth < 340.dp) 16.dp else 22.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        NeuInsetBox(
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 14.dp
                        ) {
                            Icon(
                                imageVector = if (isSyncingNow) Icons.Default.Sync else Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Offline Sync Center",
                                color = palette.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isSyncingNow) {
                                    "Saving habits & logs to offline storage..."
                                } else {
                                    "Last synced: $lastSyncedLabel"
                                },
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
                            contentDescription = "Close Offline Sync Center",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Live Storage Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeuInsetBox(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = habits.size.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "HABITS CACHED",
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    NeuInsetBox(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = totalCheckins.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentSecondary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "CHECK-INS SAVED",
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Storage Mode & Persistence Status Box
                NeuInsetBox(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "100% On-Device Persistent Offline Storage",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "All habit check-ins, streaks, and theme preferences are stored directly on your device so you can track habits anywhere without an internet connection.",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Single Offline Sync Now Button
                NeuPillButton(
                    onClick = onSyncNow,
                    isActive = isSyncingNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modal_sync_now_button"),
                    backgroundBrush = Brush.linearGradient(
                        listOf(palette.accentSecondary, palette.accentPrimary)
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSyncingNow) Icons.Default.Sync else Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (isSyncingNow) {
                                "Synchronizing Offline Cache..."
                            } else {
                                "Offline Sync Now"
                            },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Quick Offline Export / Import Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeuPillButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = palette.accentPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Export JSON",
                                color = palette.accentPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    NeuPillButton(
                        onClick = {
                            onDismiss()
                            onOpenImportDialog()
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Import JSON",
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
}
