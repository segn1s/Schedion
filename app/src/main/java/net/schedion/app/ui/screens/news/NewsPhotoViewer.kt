package net.schedion.app.ui.screens.news

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.schedion.app.R
import net.schedion.app.ui.components.GlideImageContent
import net.schedion.app.ui.components.Glyph
import net.schedion.app.ui.components.LineIcon
import net.schedion.app.ui.theme.SchedionColors as C
import net.schedion.app.ui.theme.SchedionDimens as D
import net.schedion.app.ui.theme.SchedionType as T

@Composable
internal fun NewsPhotoViewer(
    photos: List<String>,
    initialPage: Int,
    onClose: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = initialPage) { photos.size }
    val closeLabel = stringResource(R.string.common_close)
    val controlColor = C.PhotoViewer.copy(alpha = 0.8f)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(C.PhotoViewer).safeDrawingPadding()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { photos[it] },
            ) { page ->
                ZoomableNewsPhoto(photos[page], stringResource(R.string.news_article_image, page + 1))
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd).padding(D.Ml)
                    .background(controlColor, CircleShape)
                    .semantics { contentDescription = closeLabel },
            ) {
                LineIcon(Glyph.Close, tint = C.White, size = D.NavIcon)
            }
            if (photos.size > 1) {
                Text(
                    text = stringResource(R.string.news_photo_position, pagerState.currentPage + 1, photos.size),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(D.Page)
                        .background(controlColor, CircleShape).padding(horizontal = D.Ml, vertical = D.Sm),
                    color = C.White,
                    style = T.Label,
                )
            }
        }
    }
}

@Composable
private fun ZoomableNewsPhoto(url: String, description: String) {
    GlideImageContent(url, Modifier.fillMaxSize(), enlargeForZoom = true) { image ->
        val viewport = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val imageSize = Size(image.width.toFloat(), image.height.toFloat())
        val fit = ContentScale.Fit.computeScaleFactor(imageSize, viewport).scaleX
        var zoom by remember(image, viewport) { mutableFloatStateOf(1f) }
        var pan by remember(image, viewport) { mutableStateOf(Offset.Zero) }

        fun transform(scale: Float, offset: Offset) {
            zoom = scale.coerceIn(1f, 4f)
            val maxX = ((imageSize.width * fit * zoom - viewport.width) / 2f).coerceAtLeast(0f)
            val maxY = ((imageSize.height * fit * zoom - viewport.height) / 2f).coerceAtLeast(0f)
            pan = Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
        }

        val gestureState = rememberTransformableState { zoomChange, panChange, _ ->
            transform(zoom * zoomChange, pan + panChange)
        }
        Box(
            Modifier.fillMaxSize().clipToBounds()
                .transformable(gestureState, canPan = { zoom > 1f }, lockRotationOnZoomPan = true)
                .pointerInput(image, viewport) {
                    detectTapGestures(onDoubleTap = { tap ->
                        if (zoom > 1f) {
                            transform(1f, Offset.Zero)
                        } else {
                            val center = Offset(viewport.width / 2f, viewport.height / 2f)
                            transform(2.5f, (center - tap) * 1.5f)
                        }
                    })
                },
        ) {
            Image(
                bitmap = image,
                contentDescription = description,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = pan.x
                    translationY = pan.y
                },
                contentScale = ContentScale.Fit,
            )
        }
    }
}
