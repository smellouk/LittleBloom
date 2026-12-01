package io.github.smellouk.littlebloom

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

@Suppress("FunctionName", "unused") // Called from Swift.
fun MainViewController(
    onSystemBarAppearance: (Boolean?) -> Unit,
): UIViewController = ComposeUIViewController { App(onSystemBarAppearance) }
