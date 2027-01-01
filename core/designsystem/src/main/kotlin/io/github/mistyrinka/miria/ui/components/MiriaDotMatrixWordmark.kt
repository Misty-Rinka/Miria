package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark

private val miriaDotGrid = listOf(
    "#.....#.#......#.....",
    "##...##..............",
    "#.#.#.#.#.#.##.#..##.",
    "#..#..#.#.##...#....#",
    "#.....#.#.#....#..###",
    "#.....#.#.#....#.#..#",
    "#.....#.#.#....#..###",
)

private val miriaDots = miriaDotGrid.flatMapIndexed { y, row ->
    row.mapIndexedNotNull { x, cell -> if (cell == '#') Offset(x + 0.5f, y + 0.5f) else null }
}

/** Original dot-matrix lettering designed for the name Miria. */
@Composable
fun MiriaDotMatrixWordmark(
    modifier: Modifier = Modifier,
    dark: Boolean = LocalMiriaDark.current,
    dotPitch: Dp = 5.dp
) {
    val color = if (dark) Color(0xFFF2F4F8) else Color(0xFF202436)
    val columns = miriaDotGrid.first().length
    val rows = miriaDotGrid.size
    Canvas(
        modifier = modifier
            .size(width = dotPitch * columns, height = dotPitch * rows)
            .semantics { contentDescription = "Miria" }
    ) {
        val pitch = minOf(size.width / columns, size.height / rows)
        val origin = Offset(
            (size.width - pitch * columns) / 2f,
            (size.height - pitch * rows) / 2f
        )
        miriaDots.forEach { dot ->
            drawCircle(
                color = color,
                radius = pitch * 0.37f,
                center = Offset(origin.x + dot.x * pitch, origin.y + dot.y * pitch)
            )
        }
    }
}
