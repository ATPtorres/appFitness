package com.tapelog.app.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.TapeBg
import com.tapelog.app.ui.common.ScreenScaffold

@Composable
fun PhotoViewerScreen(photoId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    var relativePath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(photoId) {
        relativePath = container.repository.getPhoto(photoId)?.relativePath
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 6f)
        offsetX += panChange.x
        offsetY += panChange.y
    }

    ScreenScaffold(title = "Foto de progreso", onBack = onBack) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .background(TapeBg)
                .padding(padding)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            val path = relativePath
            if (path != null) {
                AsyncImage(
                    model = container.photoManager.resolve(path),
                    contentDescription = "Visor de foto",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY,
                        )
                        .transformable(transformableState),
                )
            }
        }
    }
}
