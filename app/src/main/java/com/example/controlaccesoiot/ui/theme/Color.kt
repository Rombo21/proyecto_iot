package com.example.controlaccesoiot.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta inspirada en los gradientes de Loading Lottie Animation:
// Cyan (#01DFD8) -> Azul (#0170D7), Violeta/Magenta (#8B42BB / #F54FDF), Coral/Ámbar (#D83964 / #FE9609)

// Modo Claro (alto contraste)
val LottieBluePrimaryLight = Color(0xFF0160C8)
val OnLottieBluePrimaryLight = Color(0xFFFFFFFF)
val LottieCyanContainerLight = Color(0xFFD6F3FF)
val OnLottieCyanContainerLight = Color(0xFF052E52)

val LottieVioletSecondaryLight = Color(0xFF6F2DBD)
val OnLottieVioletSecondaryLight = Color(0xFFFFFFFF)
val LottieVioletContainerLight = Color(0xFFF1E4FF)
val OnLottieVioletContainerLight = Color(0xFF340B63)

val LottieCoralTertiaryLight = Color(0xFFC8325D)
val OnLottieCoralTertiaryLight = Color(0xFFFFFFFF)
val LottieCoralContainerLight = Color(0xFFFFE1E9)
val OnLottieCoralContainerLight = Color(0xFF5A0B24)

val BackgroundLight = Color(0xFFF6F8FC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE7ECF6)
val OnSurfaceLight = Color(0xFF0E1324)
val OnSurfaceVariantLight = Color(0xFF475069)
val OutlineLight = Color(0xFFCBD4E6)

// Modo Oscuro (alto contraste sobre índigo profundo)
val LottieCyanPrimaryDark = Color(0xFF2AD3E8)
val OnLottieCyanPrimaryDark = Color(0xFF042638)
val LottieBlueContainerDark = Color(0xFF15346B)
val OnLottieBlueContainerDark = Color(0xFFD4F5FF)

val LottieMagentaSecondaryDark = Color(0xFFE07DF5)
val OnLottieMagentaSecondaryDark = Color(0xFF3A094A)
val LottieVioletContainerDark = Color(0xFF3F1D68)
val OnLottieVioletContainerDark = Color(0xFFF6E3FF)

val LottieAmberTertiaryDark = Color(0xFFFE9609)
val OnLottieAmberTertiaryDark = Color(0xFF331900)
val LottieAmberContainerDark = Color(0xFF4C2B08)
val OnLottieAmberContainerDark = Color(0xFFFFE5B8)

val BackgroundDark = Color(0xFF0A0D1C)
val SurfaceDark = Color(0xFF12172A)
val SurfaceVariantDark = Color(0xFF1E2540)
val OnSurfaceDark = Color(0xFFF1F5FB)
val OnSurfaceVariantDark = Color(0xFFA9B4CF)
val OutlineDark = Color(0xFF343E63)

// Colores semánticos de seguridad (Claro / Oscuro con alto contraste)
data class StatusColorPalette(
    val successSolid: Color,
    val onSuccessSolid: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val dangerSolid: Color,
    val onDangerSolid: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

val LightStatusPalette = StatusColorPalette(
    successSolid = Color(0xFF15803D),
    onSuccessSolid = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
    dangerSolid = Color(0xFFC82348),
    onDangerSolid = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFFFFE1E8),
    onDangerContainer = Color(0xFF7A0D27),
    warningContainer = Color(0xFFFFF0D4),
    onWarningContainer = Color(0xFF783900)
)

val DarkStatusPalette = StatusColorPalette(
    successSolid = Color(0xFF16A34A),
    onSuccessSolid = Color(0xFFFFFFFF),
    successContainer = Color(0xFF123522),
    onSuccessContainer = Color(0xFF86EFAC),
    dangerSolid = Color(0xFFD83964),
    onDangerSolid = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFF421424),
    onDangerContainer = Color(0xFFFFB3C6),
    warningContainer = Color(0xFF462A08),
    onWarningContainer = Color(0xFFFFD180)
)
