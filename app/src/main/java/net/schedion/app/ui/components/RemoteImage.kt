package net.schedion.app.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import net.schedion.app.R
import net.schedion.app.ui.theme.SchedionColors as C
import net.schedion.app.ui.theme.SchedionDimens as D
import net.schedion.app.ui.theme.SchedionType as T

@Composable
internal fun RemoteImage(
    url: String,
    description: String,
    modifier: Modifier = Modifier,
    scale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    fitHeightToImage: Boolean = false,
) {
    GlideImageContent(url, modifier.background(C.Cover), scale) { image ->
        val imageModifier = if (fitHeightToImage) {
            val imageHeight = maxWidth * (image.height.toFloat() / image.width)
            Modifier.fillMaxWidth().height(imageHeight.coerceAtMost(maxHeight))
        } else {
            Modifier.fillMaxSize()
        }
        Image(image, description, imageModifier, alignment = alignment, contentScale = scale)
    }
}

/** Загружает изображение под размеры контейнера и освобождает ресурс по выходе из композиции. */
@Composable
internal fun GlideImageContent(
    url: String,
    modifier: Modifier = Modifier,
    scale: ContentScale = ContentScale.Fit,
    enlargeForZoom: Boolean = false,
    content: @Composable BoxWithConstraintsScope.(ImageBitmap) -> Unit,
) {
    val context = LocalContext.current
    val requestManager = remember(context) { Glide.with(context) }
    var attempt by remember(url) { mutableIntStateOf(0) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = if (enlargeForZoom) galleryDecodeSize(constraints.maxWidth) else constraints.maxWidth.coerceAtLeast(1)
        val height = if (enlargeForZoom) galleryDecodeSize(constraints.maxHeight) else constraints.maxHeight.coerceAtLeast(1)
        var bitmap by remember(requestManager, url, width, height, scale, attempt) { mutableStateOf<ImageBitmap?>(null) }
        var failed by remember(requestManager, url, width, height, scale, attempt) { mutableStateOf(false) }

        DisposableEffect(requestManager, url, width, height, scale, attempt) {
            val target = object : CustomTarget<Bitmap>(width, height) {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    bitmap = resource.asImageBitmap()
                    failed = false
                }

                override fun onLoadFailed(errorDrawable: Drawable?) {
                    failed = true
                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    bitmap = null
                    failed = false
                }
            }
            val downsample = if (scale == ContentScale.Fit) DownsampleStrategy.FIT_CENTER else DownsampleStrategy.CENTER_OUTSIDE
            requestManager.asBitmap().load(url).downsample(downsample).dontTransform().into(target)
            onDispose { requestManager.clear(target) }
        }

        val image = bitmap
        when {
            image != null -> content(image)
            !failed -> SkeletonBox(modifier = Modifier.fillMaxSize(), height = D.NewsCover)
            else -> Text(
                stringResource(R.string.news_image_retry),
                Modifier.clickable { attempt++ }.padding(D.Sm),
                color = C.Primary, style = T.Small,
            )
        }
    }
}

/** Оставляет запас чёткости для приближения и ограничивает размер декодируемого кадра. */
private fun galleryDecodeSize(pixels: Int): Int = pixels.coerceIn(1, 1200) * 2
