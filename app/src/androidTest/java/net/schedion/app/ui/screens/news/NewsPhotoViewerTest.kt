package net.schedion.app.ui.screens.news

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import net.schedion.app.R
import net.schedion.app.ui.theme.SchedionTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewsPhotoViewerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun startsAtTappedPhotoAndPagesAfterZoomIsReset() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val photos = listOf(testPhoto(48, 64), testPhoto(64, 48))
        val secondPhoto = context.getString(R.string.news_article_image, 2)
        val close = context.getString(R.string.common_close)
        try {
            compose.setContent {
                var open by remember { mutableStateOf(true) }
                SchedionTheme {
                    if (open) NewsPhotoViewer(photos.map { it.absolutePath }, initialPage = 1, onClose = { open = false })
                }
            }
            compose.onNodeWithText(context.getString(R.string.news_photo_position, 2, 2)).assertIsDisplayed()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription(secondPhoto).fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNodeWithContentDescription(secondPhoto).performTouchInput { doubleClick() }
            compose.onNodeWithContentDescription(secondPhoto).performTouchInput { swipeRight() }
            compose.onNodeWithText(context.getString(R.string.news_photo_position, 2, 2)).assertIsDisplayed()

            compose.onNodeWithContentDescription(secondPhoto).performTouchInput { doubleClick() }
            compose.onNodeWithContentDescription(secondPhoto).performTouchInput { swipeRight() }
            compose.onNodeWithText(context.getString(R.string.news_photo_position, 1, 2)).assertIsDisplayed()

            val firstPhoto = context.getString(R.string.news_article_image, 1)
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription(firstPhoto).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription(firstPhoto).performTouchInput { swipeLeft() }
            compose.onNodeWithText(context.getString(R.string.news_photo_position, 2, 2)).assertIsDisplayed()
            compose.onNodeWithContentDescription(close).performClick()
            compose.onNodeWithContentDescription(close).assertDoesNotExist()
        } finally {
            photos.forEach { it.delete() }
        }
    }

    private fun testPhoto(width: Int, height: Int): File {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("news-photo-", ".png", cache)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
        return file
    }
}
