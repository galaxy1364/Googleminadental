package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand Core — MinaDental Light Lavender & Amethyst
val MinaPrimary = Color(0xFF6D4AFF)
val MinaPrimaryLight = Color(0xFFEDE7F6)
val MinaSecondary = Color(0xFF00B4D8)
val MinaTertiary = Color(0xFFFF5C8D)
val MinaSurface = Color(0xFFF7F8FC)
val MinaCardSurface = Color(0xFFFFFFFF)
val MinaInk = Color(0xFF1A1B2E)
val MinaInkSecondary = Color(0xFF5D6278)
val MinaBorder = Color(0xFFE7E9F4)

/**
 * Every module in MinaDental has its own STRICTLY UNIQUE, non-repeating color palette
 * used both on its QBank curved-corner tile and as its Gemini-style flowing screen gradient.
 */
data class ModulePalette(
    val primary: Color,
    val softTint: Color,
    val glowWave: Color,
    val arrowBg: Color
)

object ModulePalettes {
    // 1. داشبورد (Amethyst Lavender)
    val Dashboard = ModulePalette(
        primary = Color(0xFF7C4DFF),
        softTint = Color(0xFFF1ECFF),
        glowWave = Color(0xFFE0D4FF),
        arrowBg = Color(0xFF7C4DFF)
    )
    // 2. نوبت‌دهی (Sky Azure Cyan)
    val Appointments = ModulePalette(
        primary = Color(0xFF0288D1),
        softTint = Color(0xFFE3F5FF),
        glowWave = Color(0xFFC2E8FF),
        arrowBg = Color(0xFF039BE5)
    )
    // 3. بیماران (Rose Pink)
    val Patients = ModulePalette(
        primary = Color(0xFFE91E63),
        softTint = Color(0xFFFFEBF2),
        glowWave = Color(0xFFFFCFE0),
        arrowBg = Color(0xFFEC407A)
    )
    // 4. درمان و پالمر (Emerald Mint)
    val Treatments = ModulePalette(
        primary = Color(0xFF00A878),
        softTint = Color(0xFFE5FBF3),
        glowWave = Color(0xFFBDF5E0),
        arrowBg = Color(0xFF00B884)
    )
    // 5. لابراتوار رفت و برگشت (Warm Tangerine Coral)
    val Lab = ModulePalette(
        primary = Color(0xFFFF6D2E),
        softTint = Color(0xFFFFF0E8),
        glowWave = Color(0xFFFFD8C4),
        arrowBg = Color(0xFFFF7A40)
    )
    // 6. ایمپلنت و مراحل (Royal Cobalt Indigo)
    val Implants = ModulePalette(
        primary = Color(0xFF3949AB),
        softTint = Color(0xFFEAEFFF),
        glowWave = Color(0xFFCCD7FF),
        arrowBg = Color(0xFF3F51B5)
    )
    // 7. مالی، چک و اقساط (Golden Amber Ochre)
    val Financials = ModulePalette(
        primary = Color(0xFFD98A00),
        softTint = Color(0xFFFFF7E2),
        glowWave = Color(0xFFFFE7B3),
        arrowBg = Color(0xFFED9B0C)
    )
    // 8. تقویم ایرانی (Deep Turquoise Teal)
    val Calendar = ModulePalette(
        primary = Color(0xFF00897B),
        softTint = Color(0xFFE3F9F6),
        glowWave = Color(0xFFBCEEE7),
        arrowBg = Color(0xFF009688)
    )
    // 9. یادآوری هوشمند (Vibrant Crimson Ruby)
    val Reminders = ModulePalette(
        primary = Color(0xFFD81B48),
        softTint = Color(0xFFFFE9EE),
        glowWave = Color(0xFFFFC7D4),
        arrowBg = Color(0xFFE52A58)
    )
    // 10. انبار و مواد مصرفی (Fresh Lime Olive)
    val Inventory = ModulePalette(
        primary = Color(0xFF558B2F),
        softTint = Color(0xFFF0F9E8),
        glowWave = Color(0xFFD8F0C2),
        arrowBg = Color(0xFF689F38)
    )
    // 11. پیام و پیگیری (Electric Magenta Orchid)
    val Messages = ModulePalette(
        primary = Color(0xFFAB23B8),
        softTint = Color(0xFFFCEBFF),
        glowWave = Color(0xFFF3C6FA),
        arrowBg = Color(0xFFBA34C7)
    )
    // 12. تبلیغات و باشگاه مشتریان (Sunset Peach Terracotta)
    val Marketing = ModulePalette(
        primary = Color(0xFFE65100),
        softTint = Color(0xFFFFF1E6),
        glowWave = Color(0xFFFFD6B8),
        arrowBg = Color(0xFFF56516)
    )
    // 13. هوش مصنوعی مینادنتال (Neon Periwinkle Gemini)
    val AiAssistant = ModulePalette(
        primary = Color(0xFF536DFE),
        softTint = Color(0xFFECEFFF),
        glowWave = Color(0xFFC9D4FF),
        arrowBg = Color(0xFF5C74FF)
    )
    // 14. تنظیمات و پرسنل (Steel Sapphire Slate)
    val Settings = ModulePalette(
        primary = Color(0xFF455A64),
        softTint = Color(0xFFECF2F6),
        glowWave = Color(0xFFD2E0E8),
        arrowBg = Color(0xFF546E7A)
    )
    // 15. بخش بیشتر (Plum Iris)
    val More = ModulePalette(
        primary = Color(0xFF8E24AA),
        softTint = Color(0xFFF6EBFA),
        glowWave = Color(0xFFE4C9F0),
        arrowBg = Color(0xFF9C27B0)
    )
    // 16. کیوبانک الگوهای درمان (Royal Sapphire Blue)
    val QBank = ModulePalette(
        primary = Color(0xFF1565C0),
        softTint = Color(0xFFE5F0FF),
        glowWave = Color(0xFFC2DCFF),
        arrowBg = Color(0xFF1E88E5)
    )
}
