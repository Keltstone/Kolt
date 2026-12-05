package __PACKAGE__.screenshots

/** One display combination. [id] is the folder name under docs/screenshots. */
data class Combo(
    val id: String,
    val widthDp: Int,
    val heightDp: Int,
    /** ldpi|mdpi|tvdpi|hdpi|xhdpi|xxhdpi|xxxhdpi */
    val density: String,
    val night: Boolean = false,
    val fontScale: Float = 1f,
    val locale: String = "en",
    /** null | "television" | "watch" */
    val uiMode: String? = null,
    val round: Boolean = false,
    /** true: every preview. false: only previews whose function name contains "Screen". */
    val all: Boolean = false,
) {
    /** Android's fixed qualifier order; Robolectric rejects any other. */
    val qualifiers: String
        get() = listOfNotNull(
            locale,
            "w${widthDp}dp",
            "h${heightDp}dp",
            if (round) "round" else null,
            if (widthDp > heightDp) "land" else "port",
            uiMode,
            if (night) "night" else "notnight",
            density,
        ).joinToString("-")
}

/** Picked from the screenshot-tests catalog. Pairwise, not cartesian: each axis stressed somewhere. */
object ScreenshotMatrix {
    val combos: List<Combo> = listOf(
        Combo("phone-xxhdpi-light", 411, 891, "xxhdpi", all = true),
        // __COMBOS__
    )
}
