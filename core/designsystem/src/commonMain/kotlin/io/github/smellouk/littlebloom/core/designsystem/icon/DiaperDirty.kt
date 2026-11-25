/*
 * Copyright 2026 The Little Bloom Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.smellouk.littlebloom.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * In-house "dirty diaper" glyph (gap in Material Symbols): a diaper outline with a small
 * circle cluster. Drawn on the Material Symbols grid: 24 dp, 2 dp stroke, rounded caps and joins.
 */
internal val DiaperDirtyIcon: ImageVector by lazy {
    ImageVector
        .Builder(
            name = "LittleBloom.DiaperDirty",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Diaper outline: waistband on top, tapering to the crotch.
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(9f)
                curveTo(20f, 13f, 17.5f, 16.2f, 15f, 17.2f)
                verticalLineTo(19f)
                horizontalLineTo(9f)
                verticalLineTo(17.2f)
                curveTo(6.5f, 16.2f, 4f, 13f, 4f, 9f)
                close()
            }
            // Circle cluster.
            circle(cx = 10f, cy = 10f, r = 1.4f)
            circle(cx = 14f, cy = 10f, r = 1.4f)
            circle(cx = 12f, cy = 13.2f, r = 1.4f)
        }.build()
}

private fun ImageVector.Builder.circle(cx: Float, cy: Float, r: Float) {
    path(fill = SolidColor(Color.Black)) {
        moveTo(cx - r, cy)
        arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = 2 * r, dy1 = 0f)
        arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2 * r, dy1 = 0f)
        close()
    }
}
