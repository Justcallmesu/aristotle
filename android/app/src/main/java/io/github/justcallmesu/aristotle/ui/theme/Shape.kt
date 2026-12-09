package io.github.justcallmesu.aristotle.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// docs/design.md §3 (Q75): the Soft scale. Each radius stays below half its control's height: no pills.
internal val AristotleShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Every Button / FilledTonalButton / OutlinedButton / TextButton passes this shape explicitly. */
val ButtonShape = RoundedCornerShape(12.dp)

/** Search fields (home, model sheet). */
val FieldShape = RoundedCornerShape(16.dp)

// Superseded by BlockShape (design.md §3), removed in RD5.
val ComposerShape = RoundedCornerShape(24.dp)

/** The 40 dp square icon buttons: Back, search, avatar, attach, Send, Stop. */
val SquareIconButtonShape = RoundedCornerShape(14.dp)

/** Every Home / Chat block (design.md §3, Q174). */
val BlockShape = RoundedCornerShape(28.dp)

/** The 48 dp buttons: New chat, Deny, Allow once. */
val LargeButtonShape = RoundedCornerShape(14.dp)

/** The floating bar, 64 dp tall. */
val BarShape = RoundedCornerShape(24.dp)

/** The active floating-bar item, a 48 dp square. */
val BarItemShape = RoundedCornerShape(16.dp)
