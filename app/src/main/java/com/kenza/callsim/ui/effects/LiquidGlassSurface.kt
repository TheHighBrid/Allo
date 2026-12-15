package com.kenza.callsim.ui.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kenza.callsim.ui.theme.IOSColors

@Composable
internal fun LiquidGlassSurface(
    shape: Shape,
    backdrop: GlassBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(IOSColors.SecondaryBackground)
            .border(
                1.dp,
                Brush.verticalGradient(listOf(IOSColors.GlassStroke, Color.White.copy(alpha = 0.06f))),
                shape,
            ),
    ) {
        if (backdrop != null) Box(backdrop.sample().matchParentSize())
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xC6333B45), Color(0xE214171D)),
                    ),
                ),
        )
        content()
    }
}
