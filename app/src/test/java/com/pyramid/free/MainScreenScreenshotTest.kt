package com.pyramid.free

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.test.core.app.ActivityScenario
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the main screen of the app on the JVM (Robolectric native graphics)
 * and saves it as a PNG. Used to capture screenshots without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class MainScreenScreenshotTest {

    @Suppress("DEPRECATION")
    private fun capture(name: String, width: Int, height: Int) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                shadowOf(Looper.getMainLooper()).idle()
                val root: View = activity.window.decorView
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                )
                root.layout(0, 0, width, height)
                shadowOf(Looper.getMainLooper()).idle()
                println(
                    "decorView size: ${root.width}x${root.height} " +
                            "(density=${activity.resources.displayMetrics.density}, " +
                            "fontScale=${activity.resources.configuration.fontScale})"
                )
                println(
                    "SYSTEM_BARS status=#${Integer.toHexString(activity.window.statusBarColor)} " +
                            "nav=#${Integer.toHexString(activity.window.navigationBarColor)}"
                )

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                root.draw(canvas)

                val outDir = File("build/outputs/main-screen")
                outDir.mkdirs()
                val outFile = File(outDir, "$name.png")
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                println("SCREENSHOT_SAVED=" + outFile.absolutePath)
            }
        }
    }

    /** Pixel phone profile: 1080x2400 px, 420 dpi (~411x914 dp), portrait. */
    @Test
    @Config(qualifiers = "w411dp-h914dp-420dpi")
    fun capturePixelPhone() = capture("main-phone", 1080, 2400)

    /** Tablet profile: 1600x2560 px, 320 dpi (800x1280 dp), portrait. */
    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun captureTablet() = capture("main-tablet", 1600, 2560)

    /** Pixel phone profile, landscape. */
    @Test
    @Config(qualifiers = "w914dp-h411dp-land-420dpi")
    fun capturePixelPhoneLandscape() = capture("main-phone-landscape", 2400, 1080)

    /** Tablet profile, landscape. */
    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun captureTabletLandscape() = capture("main-tablet-landscape", 2560, 1600)

    /** Pixel phone, dark theme. */
    @Test
    @Config(qualifiers = "w411dp-h914dp-night-420dpi")
    fun capturePixelPhoneDark() = capture("main-phone-dark", 1080, 2400)

    /** Tablet portrait, dark theme. */
    @Test
    @Config(qualifiers = "w800dp-h1280dp-night-xhdpi")
    fun captureTabletDark() = capture("main-tablet-dark", 1600, 2560)

    /** Pixel phone with large system font (150%). */
    @Test
    @Config(qualifiers = "w411dp-h914dp-420dpi", fontScale = 1.5f)
    fun capturePixelPhoneLargeFont() = capture("main-phone-font150", 1080, 2400)

    /** Tablet portrait with large system font (150%). */
    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi", fontScale = 1.5f)
    fun captureTabletLargeFont() = capture("main-tablet-font150", 1600, 2560)

    /** Tablet landscape with large system font (150%). */
    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi", fontScale = 1.5f)
    fun captureTabletLandscapeLargeFont() = capture("main-tablet-landscape-font150", 2560, 1600)
}
