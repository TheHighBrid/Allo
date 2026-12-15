package com.kenza.callsim.ui.effects

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

/** Shares one recorded content layer between the page and its floating controls. */
internal class GlassBackdrop(private val layer: GraphicsLayer) {
    private var sourceOrigin by mutableStateOf<Offset?>(null)

    fun source(modifier: Modifier): Modifier = modifier
        .onGloballyPositioned { sourceOrigin = it.positionInRoot() }
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }

    @Composable
    fun sample(): Modifier {
        var sampleOrigin by remember { mutableStateOf<Offset?>(null) }
        return Modifier
            .onGloballyPositioned { sampleOrigin = it.positionInRoot() }
            .blur(14.dp, BlurredEdgeTreatment.Unbounded)
            .drawWithContent {
                val source = sourceOrigin
                val sample = sampleOrigin
                if (source != null && sample != null) {
                    translate(source.x - sample.x, source.y - sample.y) { drawLayer(layer) }
                }
            }
    }
}

@Composable
internal fun rememberGlassBackdrop(): GlassBackdrop? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}
