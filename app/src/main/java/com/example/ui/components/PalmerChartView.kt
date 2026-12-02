package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.util.MinaHaptics
import com.example.util.toPersianDigits

/**
 * Authentic 4-quadrant Palmer Dental Notation Chart (سیستم پالمر).
 * Anatomically oriented facing the patient:
 *   Upper Right (UR: 8..1) | Upper Left (UL: 1..8)
 *   -----------------------+----------------------
 *   Lower Right (LR: 8..1) | Lower Left (LL: 1..8)
 */
@Composable
fun PalmerDentalChart(
    toothStates: Map<String, String>,
    selectedKey: String?,
    accentColor: Color,
    onToothSelected: (quadrant: String, toothNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "چارت دندانی استاندارد پالمر (Palmer)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = "راست بیمار ⇄ چپ بیمار",
                    style = MaterialTheme.typography.labelSmall,
                    color = MinaInkSecondary
                )
            }

            Spacer(Modifier.height(10.dp))

            // Force LTR inside the anatomical cross so UR is left side of screen (patient's right) and UL is right side
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Upper Arch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PalmerQuadrantRow(
                            quadrant = "UR",
                            numbers = listOf(8, 7, 6, 5, 4, 3, 2, 1),
                            toothStates = toothStates,
                            selectedKey = selectedKey,
                            accentColor = accentColor,
                            onToothSelected = onToothSelected,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(2.dp)
                                .height(40.dp)
                                .background(accentColor.copy(alpha = 0.55f))
                        )
                        PalmerQuadrantRow(
                            quadrant = "UL",
                            numbers = listOf(1, 2, 3, 4, 5, 6, 7, 8),
                            toothStates = toothStates,
                            selectedKey = selectedKey,
                            accentColor = accentColor,
                            onToothSelected = onToothSelected,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Horizontal midline cross
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .height(2.dp)
                            .background(accentColor.copy(alpha = 0.55f))
                    )

                    // Lower Arch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PalmerQuadrantRow(
                            quadrant = "LR",
                            numbers = listOf(8, 7, 6, 5, 4, 3, 2, 1),
                            toothStates = toothStates,
                            selectedKey = selectedKey,
                            accentColor = accentColor,
                            onToothSelected = onToothSelected,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(2.dp)
                                .height(40.dp)
                                .background(accentColor.copy(alpha = 0.55f))
                        )
                        PalmerQuadrantRow(
                            quadrant = "LL",
                            numbers = listOf(1, 2, 3, 4, 5, 6, 7, 8),
                            toothStates = toothStates,
                            selectedKey = selectedKey,
                            accentColor = accentColor,
                            onToothSelected = onToothSelected,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("┘ بالا راست (UR)", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                Text("└ بالا چپ (UL)", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                Text("┐ پایین راست (LR)", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                Text("┌ پایین چپ (LL)", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
            }
        }
    }
}

@Composable
private fun PalmerQuadrantRow(
    quadrant: String,
    numbers: List<Int>,
    toothStates: Map<String, String>,
    selectedKey: String?,
    accentColor: Color,
    onToothSelected: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        numbers.forEach { num ->
            val key = "${quadrant}_$num"
            val status = toothStates[key]
            val isSelected = selectedKey == key
            val bgColor = when {
                isSelected -> accentColor
                !status.isNullOrBlank() -> palmerStatusColor(status)
                else -> Color(0xFFF2F4FA)
            }
            val fgColor = if (isSelected || !status.isNullOrBlank()) Color.White else MinaInk

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .clickable {
                        MinaHaptics.selectionTick(view)
                        onToothSelected(quadrant, num)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = num.toPersianDigits(),
                    fontSize = 11.sp,
                    fontWeight = if (isSelected || !status.isNullOrBlank()) FontWeight.Bold else FontWeight.Medium,
                    color = fgColor
                )
            }
        }
    }
}

private fun palmerStatusColor(status: String): Color = when {
    status.contains("ایمپلنت") -> Color(0xFF3949AB)
    status.contains("روکش") || status.contains("پروتز") -> Color(0xFFFF6D2E)
    status.contains("عصب") || status.contains("ریشه") -> Color(0xFFE91E63)
    status.contains("ترمیم") || status.contains("کامپوزیت") -> Color(0xFF00A878)
    status.contains("کشید") -> Color(0xFF607D8B)
    else -> Color(0xFF7C4DFF)
}
