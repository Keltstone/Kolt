plugins {
    id("io.github.keltstone.kolt.kmp.library-compose")
    id("io.github.keltstone.kolt.publish")
    alias(libs.plugins.dokka)
}

// Tiny, standalone: no utils/logutils needed.
kmp {
    enableUtils.set(false)
    enableDesktop.set(true)   // debugScreensMain; iOS entry comes with the iOS baseline
}

android {
    namespace = "kolt.debugscreens"
}

dependencies {
    // Android entry exposes ComponentActivity; everything else is Compose Multiplatform from the convention.
    "androidMainApi"("androidx.activity:activity-compose:1.10.1")
}

mavenPublishing {
    coordinates(artifactId = "debug-screens")
    pom {
        name = "Kolt Debug Screens"
        description = "Launch any registered Compose screen with fixed fake data via an adb intent, for screenshot baselines."
        url = "https://github.com/keltstone/Kolt"
    }
}
