package com.example.ui.screens.pdfstudio

/** Chunk 4G-2: heights of the phone inspector sheet. Short landscape screens skip HALF. */
internal enum class InspectorDetent {
    PEEK, HALF, FULL;

    /** The next height after a swipe on the header; null means close the sheet. */
    fun swiped(up: Boolean, landscape: Boolean): InspectorDetent? = when (fitted(landscape)) {
        PEEK -> if (up) opening(landscape) else null
        HALF -> if (up) FULL else PEEK
        FULL -> if (up) FULL else if (landscape) PEEK else HALF
    }

    fun fitted(landscape: Boolean): InspectorDetent = if (landscape && this == HALF) FULL else this

    companion object {
        fun opening(landscape: Boolean): InspectorDetent = if (landscape) FULL else HALF
    }
}
