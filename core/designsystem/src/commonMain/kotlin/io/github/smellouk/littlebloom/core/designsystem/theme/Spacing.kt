package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 4 dp spacing grid and size tokens (DESIGN_SYSTEM.md §4.2). */
public object LbSpacing {
    public val s1: Dp = 4.dp
    public val s2: Dp = 8.dp
    public val s3: Dp = 12.dp
    public val s4: Dp = 16.dp
    public val s5: Dp = 20.dp
    public val s6: Dp = 24.dp
    public val s8: Dp = 32.dp
    public val s10: Dp = 40.dp
    public val s12: Dp = 48.dp

    /** Horizontal screen padding on compact widths. */
    public val screenPaddingCompact: Dp = s4

    /** Horizontal screen padding on medium widths (≥ 600 dp). */
    public val screenPaddingMedium: Dp = s6

    /** Gap between cards. */
    public val cardGap: Dp = s3

    /** Inner padding of cards. */
    public val cardPadding: Dp = s4

    /** Bottom padding of lists that sit under an extended FAB. */
    public val fabListBottomPadding: Dp = 88.dp
}

/** Minimum sizes (DESIGN_SYSTEM.md §4.2). */
public object LbSizes {
    /** Every touch target. */
    public val minTouchTarget: Dp = 48.dp

    /** Primary buttons. */
    public val primaryButtonHeight: Dp = 56.dp

    /** Home "Start left / right" buttons. */
    public val feedingStartButtonMinHeight: Dp = 72.dp

    /** Feeding timer side buttons. */
    public val feedingSideButtonMinHeight: Dp = 120.dp

    /** Call 112 button. */
    public val emergencyCallButtonMinHeight: Dp = 72.dp

    /** Secondary quick-action tiles. */
    public val quickActionTileMinHeight: Dp = 72.dp

    /** Timeline rows. */
    public val timelineRowMinHeight: Dp = 64.dp

    /** Stat cards. */
    public val statCardMinHeight: Dp = 88.dp
}

/**
 * Elevation levels (DESIGN_SYSTEM.md §4.3). The design is flat and tonal: surfaces use explicit
 * `surfaceContainer*` colours; tonal elevation is disabled in `LittleBloomTheme`. Only the FAB
 * casts a shadow, and never in Night.
 */
public object LbElevation {
    public val level0: Dp = 0.dp
    public val fabShadow: Dp = 3.dp
}
