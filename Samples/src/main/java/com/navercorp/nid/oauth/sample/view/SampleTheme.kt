package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Material3 기본 팔레트는 보라 계열이라 surface, container 토큰까지 모두 덮어야 함
 * 일부만 바꾸면 카드 배경과 세그먼트 선택 색에 보라가 남음
 */
private val NaverGreen = Color(0xFF03C75A)
private val NaverGreenDeep = Color(0xFF02A54B)
private val NaverGreenPale = Color(0xFFE7F8EE)
private val NaverGreenBright = Color(0xFF0ADB68)

private val Ink = Color(0xFF1A1A1A)
private val InkMuted = Color(0xFF8A9099)
private val Fill = Color(0xFFF4F5F6)
private val Line = Color(0xFFE5E7EA)
private val Danger = Color(0xFFE5484D)

private val LightColors = lightColorScheme(
    primary = NaverGreen,
    onPrimary = Color.White,
    primaryContainer = NaverGreenPale,
    onPrimaryContainer = NaverGreenDeep,
    secondary = NaverGreenDeep,
    onSecondary = Color.White,
    secondaryContainer = NaverGreenPale,
    onSecondaryContainer = NaverGreenDeep,
    tertiary = InkMuted,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Fill,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Fill,
    surfaceContainerHigh = Fill,
    surfaceContainerHighest = Fill,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Danger,
)

private val DarkColors = darkColorScheme(
    primary = NaverGreenBright,
    onPrimary = Color(0xFF00210E),
    primaryContainer = Color(0xFF00522A),
    onPrimaryContainer = Color(0xFF8FF7BC),
    secondary = NaverGreenBright,
    onSecondary = Color(0xFF00210E),
    secondaryContainer = Color(0xFF1E3A2A),
    onSecondaryContainer = Color(0xFF8FF7BC),
    tertiary = Color(0xFFB4BCC5),
    onTertiary = Ink,
    background = Color(0xFF101214),
    onBackground = Color(0xFFE6E8EA),
    surface = Color(0xFF101214),
    onSurface = Color(0xFFE6E8EA),
    surfaceVariant = Color(0xFF1D2125),
    onSurfaceVariant = Color(0xFF8A9099),
    surfaceContainerLowest = Color(0xFF0B0D0F),
    surfaceContainerLow = Color(0xFF141719),
    surfaceContainer = Color(0xFF1D2125),
    surfaceContainerHigh = Color(0xFF23272B),
    surfaceContainerHighest = Color(0xFF282D31),
    outline = Color(0xFF343A40),
    outlineVariant = Color(0xFF282D31),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF3A0A0A),
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFB4B4),
)

@Composable
fun SampleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
