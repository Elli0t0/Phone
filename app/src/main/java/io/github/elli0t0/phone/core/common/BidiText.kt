package io.github.elli0t0.phone.core.common

import android.text.BidiFormatter
import androidx.compose.ui.text.style.TextAlign

/**
 * Unicode-wrap a display name or number for showing next to text in
 * the opposite direction. Without the isolate marks, the bidi
 * algorithm reorders RTL names that contain parentheses or sit next
 * to Latin digits (e.g. a Persian name followed by a phone number).
 */
fun bidiWrap(text: String): String = BidiFormatter.getInstance().unicodeWrap(text)

/**
 * A display name, always wrapped in first-strong isolates. Unlike
 * [bidiWrap], the order stays stable for an LTR name with digits in
 * an RTL layout (and the reverse), where the heuristic wrap leaves
 * it unwrapped and the digits jump to the wrong side. Names only:
 * numbers keep [bidiWrap], since an isolate around a bare number
 * can reorder its digit groups.
 */
fun bidiWrapName(name: String): String = "\u2068$name\u2069"

/**
 * Alignment for a name: always Start (0.4.0). It used to return End
 * for RTL-first names, which pushed Persian names to the far right,
 * away from the avatar — with Persian selected every screen must
 * look exactly like English, all text starting at the left. Kept
 * as a function so its three call sites need no change.
 */
fun textAlignFor(text: String): TextAlign = TextAlign.Start
