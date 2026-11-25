/*
 * Path data from Material Symbols Rounded "breastfeeding" (weight 400, grade 0, optical size 24,
 * fill 0), https://github.com/google/material-design-icons
 *
 * Copyright 2022 Google LLC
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

private const val BREASTFEEDING_PATH =
    "M477-80q-42 0-81.5-9T324-112q-46-20-75-48.5T220-224v-231q0-31 23.5-57t60.5-46q38-20 83.5-31" +
        "t92.5-11q47 0 92.5 11t83.5 31q38 20 61 46t23 57v231q0 17-7.5 33T711-161q-14 14-32.5 26.5" +
        "T637-112q1-5 3-28 0-58-41-99t-99-41q-43 0-76 23t-50 59q32 8 58.5 11t46.5 3q17 0 27.5-1" +
        "t13.5-1v104q-11 1-21.5 1.5T477-80Zm123-220q33 0 56.5-23.5T680-380q0-33-23.5-56.5T600-460" +
        "q-33 0-56.5 23.5T520-380q0 33 23.5 56.5T600-300ZM480-640q50 0 85-34.5t35-85.5q0-50-35-85" +
        "t-85-35q-51 0-85.5 35T360-760q0 51 34.5 85.5T480-640Z"

/** Material Symbols Rounded `breastfeeding` (not part of the frozen Material Icons set). */
internal val BreastfeedingIcon: ImageVector by lazy {
    ImageVector
        .Builder(
            name = "Rounded.Breastfeeding",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            // The Symbols viewBox is "0 -960 960 960".
            group(translationY = 960f) {
                addPath(pathData = addPathNodes(BREASTFEEDING_PATH), fill = SolidColor(Color.Black))
            }
        }.build()
}
