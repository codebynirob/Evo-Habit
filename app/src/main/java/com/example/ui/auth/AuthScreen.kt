package com.example.ui.auth

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AVAILABLE_COLORS
import com.example.model.AVAILABLE_ICONS
import com.example.ui.components.HabitIcon
import com.example.ui.components.NeuCard
import com.example.ui.components.NeuInsetBox
import com.example.ui.components.NeuPillButton
import com.example.ui.theme.EvoHabitTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.parseHexColor

data class FirstTimeHabitDraft(
    val title: String,
    val subtitle: String,
    val icon: String,
    val colorHex: String,
    val timerMinutes: Int,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int
)

private val STEP_TIMER_OPTIONS = listOf(5, 15, 25, 45, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onCompleteFirstTimeSetup: (List<FirstTimeHabitDraft>) -> Unit,
    onContinueOfflineSync: () -> Unit = { onCompleteFirstTimeSetup(emptyList()) }
) {
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(1) } // 1 = Goal Name, 2 = Style, 3 = Custom Timer & Custom Alert Time

    var titleText by remember { mutableStateOf("") }
    var subtitleText by remember { mutableStateOf("") }
    var showTitleError by remember { mutableStateOf(false) }

    var selectedIcon by remember { mutableStateOf("fa-code") }
    var selectedColorHex by remember { mutableStateOf("#6c5ce7") }
    var selectedTimerMinutes by remember { mutableIntStateOf(25) }
    var customMinutesInput by remember { mutableStateOf("25") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var reminderHour by remember { mutableIntStateOf(20) }
    var reminderMinute by remember { mutableIntStateOf(0) }

    val addedDrafts = remember { mutableStateListOf<FirstTimeHabitDraft>() }

    BackHandler(enabled = currentStep > 1) {
        currentStep -= 1
    }

    EvoHabitTheme(themeMode = "minimalism") {
        val palette = LocalEvoPalette.current
        val selectedAccent = remember(selectedColorHex) {
            parseHexColor(selectedColorHex, palette.accentPrimary)
        }

        val stepProgress by animateFloatAsState(
            targetValue = currentStep / 3f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "onboardingStepProgress"
        )

        val isPm = reminderHour >= 12
        val displayHour12 = when {
            reminderHour == 0 -> 12
            reminderHour > 12 -> reminderHour - 12
            else -> reminderHour
        }
        val formattedCustomTime =
            "${displayHour12.toString().padStart(2, '0')}:${reminderMinute.toString().padStart(2, '0')} ${if (isPm) "PM" else "AM"}"

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgMain)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val isTightWidth = maxWidth < 350.dp
            val isCompactHeight = maxHeight < 520.dp
            val outerHPad = if (isTightWidth) 12.dp else 18.dp
            val outerVPad = if (isCompactHeight) 8.dp else 14.dp
            val cardPad = if (isTightWidth || isCompactHeight) 16.dp else 24.dp
            val maxCardWidth = if (maxWidth >= 600.dp) 500.dp else 440.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxCardWidth)
                    .padding(horizontal = outerHPad, vertical = outerVPad),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                // Top Bar: Matches Main UI EvoHeaderBar + Always-Available Skip Action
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentPrimary, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "EVO HABIT",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            )
                        }
                        Text(
                            text = "First-Time Setup",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    NeuPillButton(
                        onClick = {
                            if (addedDrafts.isNotEmpty()) {
                                onCompleteFirstTimeSetup(addedDrafts.toList())
                            } else {
                                onContinueOfflineSync()
                            }
                        },
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Skip",
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Skip First-Time Setup",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Main Step-by-Step Card
                NeuCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .testTag("first_time_setup_card"),
                    cornerRadius = 28.dp,
                    elevation = 10.dp,
                    contentPadding = PaddingValues(cardPad)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 18.dp)
                    ) {
                        // Stepper Header & Smooth Progress Bar (Main UI Minimalism Style)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NeuInsetBox(
                                    cornerRadius = 999.dp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "STEP $currentStep OF 3",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = palette.accentPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                }

                                // 3 Interactive Step Pills (Carbon Ink Active, Emerald Done)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        1 to "1. Goal",
                                        2 to "2. Style",
                                        3 to "3. Time"
                                    ).forEach { (stepNum, label) ->
                                        val isCurrent = currentStep == stepNum
                                        val isDone = currentStep > stepNum
                                        val chipShape = RoundedCornerShape(999.dp)
                                        Box(
                                            modifier = Modifier
                                                .clip(chipShape)
                                                .background(
                                                    when {
                                                        isCurrent -> palette.accentPrimary
                                                        isDone -> palette.accentSecondary.copy(alpha = 0.14f)
                                                        else -> palette.surfaceControl
                                                    },
                                                    chipShape
                                                )
                                                .border(
                                                    BorderStroke(
                                                        1.dp,
                                                        when {
                                                            isCurrent -> palette.accentPrimary
                                                            isDone -> palette.accentSecondary.copy(alpha = 0.4f)
                                                            else -> palette.controlBorder
                                                        }
                                                    ),
                                                    chipShape
                                                )
                                                .clickable {
                                                    if (stepNum == 1) {
                                                        currentStep = 1
                                                    } else if (titleText.isNotBlank()) {
                                                        showTitleError = false
                                                        currentStep = stepNum
                                                    } else {
                                                        showTitleError = true
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = when {
                                                    isCurrent -> Color.White
                                                    isDone -> palette.accentSecondary
                                                    else -> palette.textSecondary
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }

                            // Smooth Animated Progress Bar (Carbon Ink -> Emerald)
                            NeuInsetBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(0.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(stepProgress)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(palette.accentPrimary, palette.accentSecondary)
                                            ),
                                            RoundedCornerShape(999.dp)
                                        )
                                )
                            }
                        }

                        // Queued Habits Banner (only shown if user clicked "Save & Add Another Habit")
                        if (addedDrafts.isNotEmpty()) {
                            NeuInsetBox(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${addedDrafts.size} habit(s) ready",
                                        color = palette.accentSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        addedDrafts.takeLast(2).forEach { draft ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(palette.bgElevated, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = draft.title.take(10),
                                                    color = palette.textPrimary,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier
                                                        .size(11.dp)
                                                        .clickable { addedDrafts.remove(draft) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Animated Step Body
                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(180)))
                                } else {
                                    (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(180)))
                                }
                            },
                            label = "stepBodyTransition"
                        ) { step ->
                            when (step) {
                                // =========================================================
                                // STEP 1: TYPE YOUR OWN HABIT NAME & NOTE (NO STARTER PACKS)
                                // =========================================================
                                1 -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ill_onboarding_goal),
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Name your habit",
                                                    color = palette.textPrimary,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "Start small, stay daily",
                                                    color = palette.textSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        // Custom Habit Name Input
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "HABIT NAME *",
                                                    color = if (showTitleError && titleText.isBlank()) palette.accentFlame else palette.textSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp
                                                )
                                                if (showTitleError && titleText.isBlank()) {
                                                    Text(
                                                        text = "Please enter a habit name",
                                                        color = palette.accentFlame,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            NeuInsetBox(
                                                modifier = Modifier.fillMaxWidth(),
                                                cornerRadius = 16.dp,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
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
                                                                text = "Type your habit name here...",
                                                                color = palette.textMuted,
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                        BasicTextField(
                                                            value = titleText,
                                                            onValueChange = {
                                                                if (it.length <= 42) {
                                                                    titleText = it
                                                                    if (it.isNotBlank()) showTitleError = false
                                                                }
                                                            },
                                                            singleLine = true,
                                                            textStyle = TextStyle(
                                                                fontFamily = PlusJakartaSansFontFamily,
                                                                color = palette.textPrimary,
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            cursorBrush = SolidColor(selectedAccent),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("first_habit_title_input")
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Short Daily Target / Note Input
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "DAILY TARGET OR NOTE (OPTIONAL)",
                                                color = palette.textSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                            NeuInsetBox(
                                                modifier = Modifier.fillMaxWidth(),
                                                cornerRadius = 16.dp,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    if (subtitleText.isEmpty()) {
                                                        Text(
                                                            text = "Add a short note or daily target...",
                                                            color = palette.textMuted,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = subtitleText,
                                                        onValueChange = { if (it.length <= 36) subtitleText = it },
                                                        singleLine = true,
                                                        textStyle = TextStyle(
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            color = palette.textPrimary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        cursorBrush = SolidColor(selectedAccent),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("first_habit_subtitle_input")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // =========================================================
                                // STEP 2: PICK ICON & GLOW ACCENT COLOR
                                // =========================================================
                                2 -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ill_onboarding_style),
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Pick icon & color",
                                                    color = palette.textPrimary,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "Make it yours",
                                                    color = palette.textSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        // Live Habit Card Preview
                                        NeuInsetBox(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 20.dp,
                                            contentPadding = PaddingValues(14.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(selectedAccent, selectedAccent.copy(alpha = 0.75f))
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    HabitIcon(
                                                        iconName = selectedIcon,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = titleText.ifBlank { "My Custom Habit" },
                                                        color = palette.textPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = subtitleText.ifBlank { "${selectedTimerMinutes} mins focus • Daily Goal" },
                                                        color = palette.textSecondary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(selectedAccent.copy(alpha = 0.15f))
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = "PREVIEW",
                                                        color = selectedAccent,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                        }

                                        // Icon Picker Grid (2 rows of 6)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Palette,
                                                    contentDescription = null,
                                                    tint = selectedAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "CHOOSE HABIT ICON",
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp
                                                )
                                            }
                                            AVAILABLE_ICONS.chunked(6).forEach { rowIcons ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    rowIcons.forEach { ic ->
                                                        val isSel = ic == selectedIcon
                                                        NeuPillButton(
                                                            onClick = { selectedIcon = ic },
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

                                        // Glow Color Swatches
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "CHOOSE GLOW ACCENT COLOR",
                                                color = palette.textSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AVAILABLE_COLORS.forEach { colorOpt ->
                                                    val isSel = colorOpt.hex.equals(selectedColorHex, ignoreCase = true)
                                                    val col = parseHexColor(colorOpt.hex)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (isSel) 40.dp else 34.dp)
                                                            .clip(CircleShape)
                                                            .background(col, CircleShape)
                                                            .then(
                                                                if (isSel) {
                                                                    Modifier.border(BorderStroke(2.5.dp, Color.White), CircleShape)
                                                                } else {
                                                                    Modifier
                                                                }
                                                            )
                                                            .clickable { selectedColorHex = colorOpt.hex },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (isSel) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = colorOpt.name,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // =========================================================
                                // STEP 3: CUSTOM FOCUS TIMER & CUSTOM NOTIFICATION TIME
                                // =========================================================
                                else -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ill_onboarding_timer),
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Timer & alert",
                                                    color = palette.textPrimary,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "Focus duration + custom nudge",
                                                    color = palette.textSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        // 1. Custom Focus Timer Duration Card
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
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Timer,
                                                            contentDescription = null,
                                                            tint = selectedAccent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Column {
                                                            Text(
                                                                text = "Custom Focus Timer (Minutes)",
                                                                color = palette.textPrimary,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                            Text(
                                                                text = "Type or adjust any custom minutes (1–240m)",
                                                                color = palette.textSecondary,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "${selectedTimerMinutes}m",
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        color = selectedAccent,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }

                                                // Custom Minute Input + Steppers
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
                                                            selectedTimerMinutes = (selectedTimerMinutes - 1).coerceIn(1, 240)
                                                            customMinutesInput = selectedTimerMinutes.toString()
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

                                                    // Direct Custom Minutes Input
                                                    NeuInsetBox(
                                                        modifier = Modifier
                                                            .weight(1.3f)
                                                            .height(36.dp),
                                                        cornerRadius = 12.dp,
                                                        contentPadding = PaddingValues(horizontal = 8.dp),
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
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                textAlign = TextAlign.Center
                                                            ),
                                                            cursorBrush = SolidColor(selectedAccent),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("custom_timer_minutes_input")
                                                        )
                                                    }

                                                    NeuPillButton(
                                                        onClick = {
                                                            selectedTimerMinutes = (selectedTimerMinutes + 1).coerceIn(1, 240)
                                                            customMinutesInput = selectedTimerMinutes.toString()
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
                                                            selectedTimerMinutes = (selectedTimerMinutes + 5).coerceIn(1, 240)
                                                            customMinutesInput = selectedTimerMinutes.toString()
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
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    STEP_TIMER_OPTIONS.forEach { mins ->
                                                        val isSel = selectedTimerMinutes == mins
                                                        NeuPillButton(
                                                            onClick = {
                                                                selectedTimerMinutes = mins
                                                                customMinutesInput = mins.toString()
                                                            },
                                                            isActive = isSel,
                                                            modifier = Modifier.weight(1f),
                                                            contentPadding = PaddingValues(vertical = 8.dp)
                                                        ) {
                                                            Text(
                                                                text = "${mins}m",
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                color = if (isSel) selectedAccent else palette.textSecondary,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // 2. Custom Daily Reminder Notification Time Card
                                        NeuInsetBox(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 18.dp,
                                            contentPadding = PaddingValues(14.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                                                text = "Custom Notification Time",
                                                                color = palette.textPrimary,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                            Text(
                                                                text = if (reminderEnabled) {
                                                                    "Daily alert at $formattedCustomTime"
                                                                } else {
                                                                    "Daily notification turned off"
                                                                },
                                                                color = palette.textSecondary,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }

                                                    NeuPillButton(
                                                        onClick = { reminderEnabled = !reminderEnabled },
                                                        isActive = reminderEnabled,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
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
                                                    // Custom Hour : Minute : AM/PM Interactive Dial Row
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        // Custom Hour Stepper Box
                                                        NeuInsetBox(
                                                            modifier = Modifier.weight(1f),
                                                            cornerRadius = 14.dp,
                                                            contentPadding = PaddingValues(8.dp)
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "HOUR",
                                                                    color = palette.textMuted,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold
                                                                )
                                                                Text(
                                                                    text = displayHour12.toString().padStart(2, '0'),
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    color = palette.textPrimary,
                                                                    fontSize = 20.sp,
                                                                    fontWeight = FontWeight.ExtraBold
                                                                )
                                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    NeuPillButton(
                                                                        onClick = {
                                                                            reminderHour = (reminderHour + 23) % 24
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                        contentPadding = PaddingValues(vertical = 5.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "-1h",
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = palette.textSecondary
                                                                        )
                                                                    }
                                                                    NeuPillButton(
                                                                        onClick = {
                                                                            reminderHour = (reminderHour + 1) % 24
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                        contentPadding = PaddingValues(vertical = 5.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "+1h",
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = palette.accentPrimary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        // Custom Minute Stepper Box
                                                        NeuInsetBox(
                                                            modifier = Modifier.weight(1.15f),
                                                            cornerRadius = 14.dp,
                                                            contentPadding = PaddingValues(8.dp)
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "MINUTE",
                                                                    color = palette.textMuted,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold
                                                                )
                                                                Text(
                                                                    text = reminderMinute.toString().padStart(2, '0'),
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    color = palette.accentSecondary,
                                                                    fontSize = 20.sp,
                                                                    fontWeight = FontWeight.ExtraBold
                                                                )
                                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    NeuPillButton(
                                                                        onClick = {
                                                                            reminderMinute = (reminderMinute + 59) % 60
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                        contentPadding = PaddingValues(vertical = 5.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "-1m",
                                                                            fontSize = 9.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = palette.textSecondary
                                                                        )
                                                                    }
                                                                    NeuPillButton(
                                                                        onClick = {
                                                                            reminderMinute = (reminderMinute + 1) % 60
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                        contentPadding = PaddingValues(vertical = 5.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "+1m",
                                                                            fontSize = 9.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = palette.accentSecondary
                                                                        )
                                                                    }
                                                                    NeuPillButton(
                                                                        onClick = {
                                                                            reminderMinute = (reminderMinute + 5) % 60
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                        contentPadding = PaddingValues(vertical = 5.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "+5m",
                                                                            fontSize = 9.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = palette.accentSecondary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        // AM / PM Toggle Column
                                                        Column(
                                                            modifier = Modifier.width(64.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            NeuPillButton(
                                                                onClick = {
                                                                    if (reminderHour >= 12) {
                                                                        reminderHour -= 12
                                                                    }
                                                                },
                                                                isActive = !isPm,
                                                                modifier = Modifier.fillMaxWidth(),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                Text(
                                                                    text = "AM",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = if (!isPm) selectedAccent else palette.textSecondary
                                                                )
                                                            }
                                                            NeuPillButton(
                                                                onClick = {
                                                                    if (reminderHour < 12) {
                                                                        reminderHour += 12
                                                                    }
                                                                },
                                                                isActive = isPm,
                                                                modifier = Modifier.fillMaxWidth(),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                Text(
                                                                    text = "PM",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = if (isPm) selectedAccent else palette.textSecondary
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Native Android Clock TimePickerDialog Button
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
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("open_custom_time_picker_button"),
                                                        contentPadding = PaddingValues(vertical = 10.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.AccessTime,
                                                                contentDescription = null,
                                                                tint = palette.accentSecondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Text(
                                                                text = "Open Clock Picker ($formattedCustomTime)",
                                                                color = palette.accentSecondary,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Optional: Save & Add Another Habit Button
                                        NeuPillButton(
                                            onClick = {
                                                if (titleText.isNotBlank()) {
                                                    addedDrafts.add(
                                                        FirstTimeHabitDraft(
                                                            title = titleText.trim(),
                                                            subtitle = subtitleText.trim().ifBlank {
                                                                "${selectedTimerMinutes} mins focus • Daily Goal"
                                                            },
                                                            icon = selectedIcon,
                                                            colorHex = selectedColorHex,
                                                            timerMinutes = selectedTimerMinutes,
                                                            reminderEnabled = reminderEnabled,
                                                            reminderHour = reminderHour,
                                                            reminderMinute = reminderMinute
                                                        )
                                                    )
                                                    titleText = ""
                                                    subtitleText = ""
                                                    currentStep = 1
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("queue_another_habit_button"),
                                            contentPadding = PaddingValues(vertical = 10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = palette.accentPrimary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Save & Add Another Habit",
                                                    color = palette.accentPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Bottom Step Navigation Buttons (Skip/Back + Next/Finish in Main UI Theme)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentStep == 1) {
                                NeuPillButton(
                                    onClick = {
                                        if (addedDrafts.isNotEmpty()) {
                                            onCompleteFirstTimeSetup(addedDrafts.toList())
                                        } else {
                                            onContinueOfflineSync()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .testTag("onboarding_step1_skip_button"),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Text(
                                        text = "Skip for now",
                                        color = palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                NeuPillButton(
                                    onClick = { currentStep -= 1 },
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .testTag("onboarding_back_button"),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Back",
                                            color = palette.textSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            if (currentStep < 3) {
                                NeuPillButton(
                                    onClick = {
                                        if (titleText.isBlank()) {
                                            showTitleError = true
                                        } else {
                                            showTitleError = false
                                            currentStep += 1
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .testTag("onboarding_next_button"),
                                    backgroundBrush = Brush.linearGradient(
                                        listOf(palette.accentPrimary, Color(0xFF27272A))
                                    ),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (currentStep == 1) "Next: Style" else "Next: Custom Time",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Next Step",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else {
                                NeuPillButton(
                                    onClick = {
                                        val finalDrafts = addedDrafts.toMutableList()
                                        if (titleText.isNotBlank()) {
                                            finalDrafts.add(
                                                FirstTimeHabitDraft(
                                                    title = titleText.trim(),
                                                    subtitle = subtitleText.trim().ifBlank {
                                                        "${selectedTimerMinutes} mins focus • Daily Goal"
                                                    },
                                                    icon = selectedIcon,
                                                    colorHex = selectedColorHex,
                                                    timerMinutes = selectedTimerMinutes,
                                                    reminderEnabled = reminderEnabled,
                                                    reminderHour = reminderHour,
                                                    reminderMinute = reminderMinute
                                                )
                                            )
                                        }
                                        if (finalDrafts.isEmpty()) {
                                            currentStep = 1
                                            showTitleError = true
                                        } else {
                                            onCompleteFirstTimeSetup(finalDrafts)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .testTag("start_with_first_habit_button"),
                                    backgroundBrush = Brush.linearGradient(
                                        listOf(palette.accentPrimary, palette.accentSecondary)
                                    ),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "Finish & Start App",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
