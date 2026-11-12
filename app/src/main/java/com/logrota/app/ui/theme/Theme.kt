package com.logrota.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.logrota.app.R

// ---------- Cores (design tokens) ----------
object Tm {
    val Brand = Color(0xFF6D28D9)
    val BrandEnd = Color(0xFF2563EB)
    val LogoEnd = Color(0xFF0EA5E9)
    val BrandSoft = Color(0xFFF3EEFF)
    val Ink = Color(0xFF0F172A)
    val Ink2 = Color(0xFF334155)
    val Muted = Color(0xFF64748B)
    val Subtle = Color(0xFF94A3B8)
    val Line = Color(0xFFE2E8F0)
    val InputBorder = Color(0xFFCBD5E1)
    val Track = Color(0xFFE8ECF2)
    val Background = Color(0xFFF5F6FA)
    val Card = Color(0xFFFFFFFF)
    val SegBg = Color(0xFFE8EBF2)
    val InfoBg = Color(0xFFE0F2FE)
    val InfoFg = Color(0xFF075985)

    // Status da entrega
    val PendFg = Color(0xFF475569); val PendBg = Color(0xFFF1F5F9); val PendFill = Color(0xFF94A3B8)
    val RotaFg = Color(0xFFC2410C); val RotaBg = Color(0xFFFFEDD5); val RotaFill = Color(0xFFF97316)
    val OkFg = Color(0xFF15803D); val OkBg = Color(0xFFDCFCE7); val OkFill = Color(0xFF16A34A)

    // Nível de ocupação
    val NormalFg = Color(0xFF15803D); val NormalBg = Color(0xFFDCFCE7); val NormalFill = Color(0xFF16A34A)
    val AtencaoFg = Color(0xFFA16207); val AtencaoBg = Color(0xFFFEF3C7); val AtencaoFill = Color(0xFFEAB308)
    val CriticoFg = Color(0xFFB91C1C); val CriticoBg = Color(0xFFFEE2E2); val CriticoFill = Color(0xFFDC2626)

    val AvatarMotorista = Color(0xFF0E7490)
    val AvatarSupervisor = Color(0xFF6D28D9)
    val AvatarGerente = Color(0xFF1D4ED8)

    val ButtonGradient = Brush.horizontalGradient(listOf(Brand, BrandEnd))
    val LogoGradient = Brush.linearGradient(listOf(Brand, LogoEnd))
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

private fun s(size: Int, w: FontWeight = FontWeight.Normal, lh: Int = (size * 1.35).toInt()) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, fontWeight = w, lineHeight = lh.sp)

private val TmTypography = Typography(
    headlineLarge = s(34, FontWeight.ExtraBold, 38),
    headlineMedium = s(22, FontWeight.Bold, 28),
    headlineSmall = s(20, FontWeight.ExtraBold, 26),
    titleLarge = s(18, FontWeight.Bold, 24),
    titleMedium = s(15, FontWeight.Bold, 20),
    titleSmall = s(14, FontWeight.SemiBold, 19),
    bodyLarge = s(15, FontWeight.Normal, 21),
    bodyMedium = s(14, FontWeight.Normal, 19),
    bodySmall = s(12, FontWeight.Normal, 16),
    labelLarge = s(16, FontWeight.Bold, 20),
    labelMedium = s(13, FontWeight.SemiBold, 17),
    labelSmall = s(12, FontWeight.SemiBold, 16),
)

@Composable
fun LogRotaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Tm.Brand,
            onPrimary = Color.White,
            secondary = Tm.BrandEnd,
            background = Tm.Background,
            surface = Tm.Card,
            onSurface = Tm.Ink,
            onBackground = Tm.Ink,
            outline = Tm.InputBorder,
            error = Tm.CriticoFg,
        ),
        typography = TmTypography,
        content = content,
    )
}
