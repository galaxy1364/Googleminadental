package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.ui.theme.ModulePalette
import com.example.util.MinaHaptics
import com.example.util.toPersianDigits
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature QBank curved-corner notched card shape.
 * Smooth cubic Bezier concave cutout at the bottom-end corner (bottom-left in RTL)
 * with ZERO sharp edges so the spring action arrow orb nests seamlessly.
 */
class QBankNotchedTileShape(
    private val cornerRadius: Dp = 26.dp,
    private val notchRadius: Dp = 42.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }.coerceAtMost(size.minDimension / 3f)
        val n = with(density) { notchRadius.toPx() }.coerceAtMost(size.minDimension * 0.45f)
        val w = size.width
        val h = size.height
        val s = n * 0.36f // smooth fillet transition into the concave notch

        val path = Path().apply {
            if (layoutDirection == LayoutDirection.Rtl) {
                // Bottom-left concave notch for RTL
                moveTo(r, 0f)
                lineTo(w - r, 0f)
                quadraticTo(w, 0f, w, r)
                lineTo(w, h - r)
                quadraticTo(w, h, w - r, h)
                // Approach bottom-left notch smoothly along bottom edge
                lineTo(n + s, h)
                cubicTo(n + s * 0.25f, h, n, h - s * 0.25f, n, h - s)
                // Concave organic arc around bottom-left action orb
                cubicTo(n, h - n * 0.88f, n * 0.88f, h - n, s, h - n)
                // Smooth exit onto left edge
                cubicTo(s * 0.25f, h - n, 0f, h - n - s * 0.25f, 0f, h - n - s)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            } else {
                // Bottom-right concave notch for LTR
                moveTo(r, 0f)
                lineTo(w - r, 0f)
                quadraticTo(w, 0f, w, r)
                lineTo(w, h - n - s)
                cubicTo(w, h - n - s * 0.25f, w - s * 0.25f, h - n, w - s, h - n)
                cubicTo(w - n * 0.88f, h - n, w - n, h - n * 0.88f, w - n, h - s)
                cubicTo(w - n, h - s * 0.25f, w - n - s * 0.25f, h, w - n - s, h)
                lineTo(r, h)
                quadraticTo(0f, h, 0f, h - r)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            }
        }
        return Outline.Generic(path)
    }
}

/**
 * Gemini-inspired liquid animated gradient background that flows gently like water
 * between luminous white and the active module's unique color palette.
 */
@Composable
fun GeminiFluidBackground(
    palette: ModulePalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "gemini_fluid")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fluid_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val cx1 = size.width * (0.25f + 0.22f * cos(phase))
                val cy1 = size.height * (0.14f + 0.08f * sin(phase))
                val cx2 = size.width * (0.78f + 0.18f * sin(phase * 0.8f))
                val cy2 = size.height * (0.55f + 0.14f * cos(phase * 0.8f))

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            palette.softTint.copy(alpha = 0.88f),
                            Color.White
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowWave.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(cx1, cy1),
                        radius = size.width * 0.82f
                    ),
                    radius = size.width * 0.82f,
                    center = Offset(cx1, cy1)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(cx2, cy2),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(cx2, cy2)
                )
            },
        content = content
    )
}

/**
 * Signature MinaDental QBank Tile:
 * - Concave curved-corner notch (no sharp edges)
 * - Liquid animated white-to-module-color sheen
 * - Tactile keyboard-key press physics (depresses smoothly inward on press and springs back)
 * - Separate icon badge and numeric counter pill (numbers NEVER overlap the logo/icon)
 * - Colorful animated spring arrow orb seated neatly inside the curved corner notch
 */
@Composable
fun QBankModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    palette: ModulePalette,
    badgeCount: Int? = null,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed) MinaHaptics.selectionTick(view)
    }

    val keyPressOffsetY by animateFloatAsState(
        targetValue = if (pressed) 5f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 540f),
        label = "key_press_y"
    )
    val keyScale by animateFloatAsState(
        targetValue = if (pressed) 0.962f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "key_scale"
    )

    val infinite = rememberInfiniteTransition(label = "tile_wave_$tag")
    val waveShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_shift"
    )
    val arrowBounce by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_spring"
    )

    val tileShape = remember { QBankNotchedTileShape(cornerRadius = 26.dp, notchRadius = 40.dp) }

    Box(
        modifier = modifier
            .height(144.dp)
            .graphicsLayer {
                translationY = keyPressOffsetY
                scaleX = keyScale
                scaleY = keyScale
            }
            .testTag(tag)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    MinaHaptics.tapKey(view)
                    onClick()
                }
            )
    ) {
        // Main curved-notch Liquid Glass tile body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (pressed) 2.dp else 10.dp,
                    shape = tileShape,
                    ambientColor = palette.primary.copy(alpha = 0.24f),
                    spotColor = palette.primary.copy(alpha = 0.28f)
                )
                .clip(tileShape)
                .drawBehind {
                    val startX = size.width * (0.1f + 0.35f * waveShift)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                palette.softTint,
                                palette.glowWave.copy(alpha = 0.78f)
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(size.width - startX, size.height)
                        )
                    )
                }
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            palette.primary.copy(alpha = 0.26f)
                        )
                    ),
                    shape = tileShape
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Icon Badge (Start) + Separate Count Pill (End) — never overlapping!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.primary, palette.primary.copy(alpha = 0.78f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    if (badgeCount != null && badgeCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = badgeCount.toPersianDigits(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Bottom Text Block (inset from bottom-end notch cleanly)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 40.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MinaInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MinaInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Colorful spring-animated directional arrow orb seated inside the curved notch
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(34.dp)
                .graphicsLayer {
                    translationY = if (pressed) 3f else arrowBounce
                }
                .shadow(4.dp, CircleShape, spotColor = palette.arrowBg.copy(alpha = 0.45f))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(palette.arrowBg, palette.primary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "ورود به $title",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Colorful swinging notification bell that rocks left & right like a real bell when alerts exist.
 */
@Composable
fun AnimatedNotificationBell(
    alertCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val infinite = rememberInfiniteTransition(label = "bell_swing")
    val swingAngle by infinite.animateFloat(
        initialValue = if (alertCount > 0) -14f else 0f,
        targetValue = if (alertCount > 0) 14f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell_angle"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .testTag("notification_bell_button")
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF6B9D), Color(0xFFFF9A3D))
                )
            )
            .clickable {
                MinaHaptics.tapKey(view)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = "اعلان‌ها و یادآوری‌ها",
            tint = Color.White,
            modifier = Modifier
                .size(23.dp)
                .rotate(swingAngle)
        )
        if (alertCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1B2E))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = alertCount.coerceAtMost(99).toPersianDigits(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Unified Module Shell used by EVERY opened module in MinaDental:
 * 1. Flowing Gemini-style gradient matching the module's unique color
 * 2. Compact header with Back button + Module Title + Animated Magnifying-Glass Search + Add button
 * 3. Horizontally scrollable RTL chip bar housing ALL sub-sections & inline settings of that module
 */
@Composable
fun MinaModuleShell(
    title: String,
    subtitle: String,
    icon: ImageVector,
    palette: ModulePalette,
    sections: List<String>,
    selectedSectionIndex: Int,
    onSelectSection: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    onAddClick: (() -> Unit)? = null,
    addLabel: String = "ثبت جدید",
    content: @Composable ColumnScope.() -> Unit
) {
    var searchExpanded by remember { mutableStateOf(false) }

    GeminiFluidBackground(palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("module_back_button")
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.88f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = palette.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MinaInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MinaInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Animated Expandable Search Magnifying Glass
                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("module_search_toggle")
                        .clip(CircleShape)
                        .background(
                            if (searchExpanded) palette.primary else Color.White.copy(alpha = 0.90f)
                        )
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "جستجو",
                        tint = if (searchExpanded) Color.White else palette.primary
                    )
                }

                if (onAddClick != null) {
                    FilledTonalButton(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = palette.primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("module_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = addLabel,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = addLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Expandable Search Field
            AnimatedVisibility(
                visible = searchExpanded,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MinaInk),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("module_search_input"),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "جستجو در $title...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MinaInkSecondary.copy(alpha = 0.7f)
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            // Horizontally Scrollable Section Chips (RTL left-right)
            if (sections.isNotEmpty()) {
                val view = LocalView.current
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(sections) { index, label ->
                        val selected = index == selectedSectionIndex
                        val bg by animateColorAsState(
                            if (selected) palette.primary else Color.White.copy(alpha = 0.88f),
                            label = "chip_bg"
                        )
                        val fg by animateColorAsState(
                            if (selected) Color.White else MinaInk,
                            label = "chip_fg"
                        )
                        Surface(
                            onClick = {
                                MinaHaptics.selectionTick(view)
                                onSelectSection(index)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            border = if (selected) null else BorderStroke(1.dp, palette.primary.copy(alpha = 0.22f)),
                            shadowElevation = if (selected) 4.dp else 0.dp,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("module_chip_$index")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }

            // Module Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                content = content
            )
        }
    }
}

/**
 * Interactive Live Pipeline Stage Track (خط روند زنده) used on Patient, Lab, Implant, and Treatment cards.
 */
@Composable
fun StagePipelineTrack(
    stages: List<Pair<String, String>>,
    currentStageCode: String,
    accentColor: Color,
    onStageClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val activeIdx = stages.indexOfFirst { it.first == currentStageCode }.coerceAtLeast(0)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { idx, (code, label) ->
                val reached = idx <= activeIdx
                val isCurrent = idx == activeIdx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (onStageClick != null) Modifier.clickable {
                                MinaHaptics.confirmSuccess(view)
                                onStageClick(code)
                            }
                            else Modifier
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 22.dp else 18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> accentColor
                                    reached -> accentColor.copy(alpha = 0.72f)
                                    else -> Color(0xFFE1E4F0)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reached && !isCurrent) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) accentColor else MinaInkSecondary,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Collapsible / Expandable Frosted Clinic Card so rich cards remain clean & compact and expand smoothly on click.
 */
@Composable
fun ExpandableClinicCard(
    accentColor: Color,
    headerContent: @Composable RowScope.() -> Unit,
    summaryContent: @Composable ColumnScope.() -> Unit,
    expandedContent: @Composable ColumnScope.() -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.78f, stiffness = 420f))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    content = headerContent
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "بستن جزئیات" else "نمایش جزئیات",
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            summaryContent()
            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                )
                expandedContent()
            }
        }
    }
}

@Composable
fun EmptyModuleState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(accentColor.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MinaInk
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MinaInkSecondary
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}
