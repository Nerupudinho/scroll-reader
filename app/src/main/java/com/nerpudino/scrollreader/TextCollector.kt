package com.nerpudino.scrollreader

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/** One readable block of text and where it sits on screen. */
data class Line(val text: String, val bounds: Rect, val batch: Int)

/**
 * Walks one app window's accessibility tree and returns the visible text in
 * reading order (top-to-bottom as the app lays it out).
 *
 * The status bar is never in this tree: it belongs to a separate system
 * window, and ReaderService only hands us the app's own window. As a second
 * guard, anything that sits entirely inside the status-bar strip at the top
 * of the screen is dropped too.
 *
 * Nothing is classified or filtered as "header" or "ad": all visible text is
 * read, and the user skips with the Skip button.
 *
 * Buttons and icons (Reply, Forward, Archive, Delete, Mark unread, Gemini...)
 * are skipped when skipControls is on. That uses what the app itself reports,
 * not a guess about the content:
 *  - anything the app marks as a button with a short label (Button, ImageButton,
 *    Material/Compose buttons and HTML <button>s report a "...Button" class), and
 *  - icons: a tappable element with only a short hidden label and no visible text.
 * Long labels (6+ words or 40+ characters) are always read: some apps, like
 * Reddit, mark a whole post card as a button or put its text in a hidden label.
 * From v1.7.0, in an app's own screens (not web content), any tappable element
 * whose whole text is 3 words or fewer is also treated as a control: Gmail's
 * Reply / Forward pills, the bottom tabs, Unsubscribe. Inside web content (an
 * email body, a page) links are kept so sentences stay whole.
 *
 * Image names that are file names or codes ("IMG_8823", "a7f3e2b9.png") are
 * never read; real descriptions are, unless "Read image descriptions" is off.
 *
 * Plain text, links in web content, tappable list rows (e.g. inbox emails) and
 * meaningful image descriptions are still read.
 */
object TextCollector {

    private const val MAX_DEPTH = 80

    /** Labels this long are content (a post title, a summary), not a control's name. */
    fun isLong(label: String): Boolean = label.length >= 40 || label.split(' ').size >= 6

    /** A tappable element whose whole text is this short is a control (Reply, Forward, Chat). */
    private fun isShortLabel(all: String): Boolean = all.length <= 30 && all.split(' ').size <= 3

    private val FILE_EXT = Regex("""\.(png|jpe?g|gif|webp|svg|bmp|heic)$""", RegexOption.IGNORE_CASE)

    /**
     * File names and codes used as image names: "IMG_8823", "a7f3e2b9", "banner-1200x600.png",
     * "3f2a…-uuid". One word with letters and digits mixed, an underscore, or an image
     * extension. Real descriptions ("Man holding a newspaper") and plain numbers are kept.
     */
    fun looksLikeCode(label: String): Boolean {
        if (FILE_EXT.containsMatchIn(label)) return true
        if (label.contains(' ')) return false
        if (label.length < 5) return false
        val letters = label.any { it.isLetter() }
        val digits = label.any { it.isDigit() }
        return (letters && digits) || label.contains('_')
    }

    fun collect(
        root: AccessibilityNodeInfo,
        statusBarBottom: Int,
        batch: Int,
        skipControls: Boolean,
        readImages: Boolean = true,
    ): List<Line> {
        val out = LinkedHashMap<String, Line>() // keeps order, drops exact repeats on one screen
        Walker(out, statusBarBottom, batch, skipControls, readImages)
            .walk(root, parentTappable = false, inWeb = false, depth = 0)
        return out.values.toList()
    }

    private class Walker(
        val out: MutableMap<String, Line>,
        val statusBarBottom: Int,
        val batch: Int,
        val skipControls: Boolean,
        val readImages: Boolean,
    ) {
        /** Returns how many blocks this node and its children added. */
        fun walk(node: AccessibilityNodeInfo, parentTappable: Boolean, inWeb: Boolean, depth: Int): Int {
            if (depth > MAX_DEPTH) return 0
            if (!node.isVisibleToUser || node.isPassword) return 0

            val cls = node.className?.toString().orEmpty()
            val web = inWeb || cls.contains("WebView")
            val image = cls.endsWith("Image") || cls.endsWith("ImageView")

            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            fun add(label: String): Int {
                val insideStatusBar = bounds.bottom <= statusBarBottom
                if (insideStatusBar || bounds.isEmpty || label in out) return 0
                if (looksLikeCode(label)) return 0          // file names / codes are never read
                if (image && !readImages) return 0
                out[label] = Line(label, bounds, batch)
                return 1
            }

            val text = node.text?.toString()?.let(::clean)
            val desc = node.contentDescription?.toString()?.let(::clean)
            val tappable = node.isClickable || node.isLongClickable

            if (skipControls) {
                if (cls.endsWith("Button")) {
                    val label = text ?: desc
                    if (label != null) {
                        // Short label ("Reply", "Archive") = a real button: skip it and its insides.
                        // Long label = a whole card marked as a button (e.g. a Reddit post): read it.
                        return if (isLong(label)) add(label) else 0
                    }
                }
                // App controls outside web content: a tappable element whose whole text is
                // short (Reply, Forward, Chat, Unsubscribe, tabs). Inside web content (an email
                // body, a web page) links are left alone so sentences stay whole.
                if (tappable && !web) {
                    val all = gatherText(node, 0)
                    if (all.isNotEmpty() && isShortLabel(all)) return 0
                }
            }

            var added = 0
            if (text != null) added += add(text)

            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                added += walk(child, tappable || parentTappable, web, depth + 1)
            }

            // Hidden label: icon names ("Archive"), image descriptions, or a card's whole text
            // (Reddit puts post text here). Used only when nothing inside was readable.
            if (text == null && added == 0 && desc != null) {
                val isIconLike = skipControls && (tappable || parentTappable) && !isLong(desc)
                if (!isIconLike) added += add(desc)
            }
            return added
        }

        /** All visible text and labels under [node], joined, stopping early once it's long. */
        private fun gatherText(node: AccessibilityNodeInfo, depth: Int): String {
            if (depth > 8) return ""
            val parts = ArrayList<String>()
            node.text?.toString()?.let(::clean)?.let { parts += it }
            if (parts.isEmpty()) node.contentDescription?.toString()?.let(::clean)?.let { parts += it }
            var len = parts.sumOf { it.length }
            for (i in 0 until node.childCount) {
                if (len > 40) break
                val child = node.getChild(i) ?: continue
                val t = gatherText(child, depth + 1)
                if (t.isNotEmpty()) {
                    parts += t
                    len += t.length
                }
            }
            return parts.joinToString(" ")
        }
    }

    fun clean(raw: String): String? {
        val s = raw.replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return null
        // Skip pure symbols / separators like "•", "|", "›".
        if (s.none { it.isLetterOrDigit() }) return null
        return s
    }
}
