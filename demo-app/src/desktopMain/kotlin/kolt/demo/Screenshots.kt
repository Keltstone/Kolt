package kolt.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.ImageComposeScene
import kolt.composekmp.theme.AppleTheme
import kolt.composekmp.theme.CompositionBaseProvider
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/** Headless renders of the theme gallery and type roles: `./gradlew :demo-app:desktopRun -DmainClass=kolt.demo.ScreenshotsKt --args=<outDir>`. */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/screenshots").also { it.mkdirs() }
    fun shot(name: String, width: Int, height: Int, content: @androidx.compose.runtime.Composable () -> Unit) {
        val scene = ImageComposeScene(width, height) { CompositionBaseProvider(isDarkTheme = false) { Column(Modifier.background(Color(0xFFEEEEEE)).padding(16.dp)) { content() } } }
        repeat(3) { scene.render(it * 100_000_000L) }
        File(out, "$name.png").writeBytes(scene.render(400_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }
    shot("themes-gallery", 1100, 880) { ThemeGallery() }
    shot("type-m3", 760, 620) { TypeRolesSheet(apple = false) }
    shot("type-apple", 520, 480) { AppleTheme(isDarkTheme = false) { TypeRolesSheet(apple = true) } }
}
