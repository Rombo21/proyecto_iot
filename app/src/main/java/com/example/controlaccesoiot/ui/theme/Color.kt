package com.example.controlaccesoiot.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta principal (Azul acero / Seguridad IoT)
val BluePrimaryLight = Color(0xFF155EEF)
val OnBluePrimaryLight = Color(0xFFFFFFFF)
val BlueContainerLight = Color(0xFFDCE7FE)
val OnBlueContainerLight = Color(0xFF0A2E7A)

val TealSecondaryLight = Color(0xFF0E7490)
val OnTealSecondaryLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFFCFFAFE)
val OnTealContainerLight = Color(0xFF083344)

val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE2E8F0)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)

// Paleta modo oscuro
val BluePrimaryDark = Color(0xFF60A5FA)
val OnBluePrimaryDark = Color(0xFF0A2558)
val BlueContainerDark = Color(0xFF1E3A8A)
val OnBlueContainerDark = Color(0xFFDBEAFE)

val TealSecondaryDark = Color(0xFF22D3EE)
val OnTealSecondaryDark = Color(0xFF083344)
val TealContainerDark = Color(0xFF164E63)
val OnTealContainerDark = Color(0xFFCFFAFE)

val BackgroundDark = Color(0xFF0B1120)
val SurfaceDark = Color(0xFF111827)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceDark = Color(0xFFF1F5F9)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF334155)

// Colores semánticos de alto contraste (Claro / Oscuro)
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
    dangerSolid = Color(0xFFC62828),
    onDangerSolid = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFFFEE2E2),
    onDangerContainer = Color(0xFF7F1D1D),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F)
)

val DarkStatusPalette = StatusColorPalette(
    successSolid = Color(0xFF16A34A),
    onSuccessSolid = Color(0xFFFFFFFF),
    successContainer = Color(0xFF123522),
    onSuccessContainer = Color(0xFF86EFAC),
    dangerSolid = Color(0xFFDC2626),
    onDangerSolid = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFF3F1518),
    onDangerContainer = Color(0xFFFCA5A5),
    warningContainer = Color(0xFF3B280D),
    onWarningContainer = Color(0xFFFCD34D)
)
