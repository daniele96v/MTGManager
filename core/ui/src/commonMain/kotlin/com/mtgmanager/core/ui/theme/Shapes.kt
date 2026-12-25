package com.mtgmanager.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Archidekt-inspired crisp architectural shape tokens
val ArchidektMicroShape = RoundedCornerShape(3.dp)
val ArchidektControlShape = RoundedCornerShape(4.dp)
val ArchidektMenuShape = RoundedCornerShape(4.dp)
val ArchidektCardShape = RoundedCornerShape(6.dp)
val ArchidektDialogShape = RoundedCornerShape(8.dp)

val MtgShapes = Shapes(
    extraSmall = ArchidektMicroShape,
    small = ArchidektControlShape,
    medium = ArchidektCardShape,
    large = ArchidektDialogShape,
    extraLarge = RoundedCornerShape(10.dp),
)
