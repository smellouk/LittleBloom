package io.github.smellouk.littlebloom.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType

/**
 * The app's icon vocabulary (DESIGN_SYSTEM.md §7): Material Rounded icons plus the in-house
 * glyphs where Material has a gap. Use these names instead of picking icons ad hoc so a concept
 * always has the same icon.
 */
public object LbIcons {
    public val Feeding: ImageVector get() = BreastfeedingIcon
    public val Diaper: ImageVector get() = Icons.Rounded.BabyChangingStation
    public val DiaperWet: ImageVector get() = Icons.Rounded.WaterDrop
    public val DiaperDirty: ImageVector get() = DiaperDirtyIcon
    public val Sleep: ImageVector get() = Icons.Rounded.Bedtime
    public val Symptom: ImageVector get() = Icons.Rounded.Air

    /** "Add observation": a neutral notebook, so it isn't read as gas or weather. */
    public val Library: ImageVector get() = Icons.AutoMirrored.Rounded.MenuBook
    public val Observation: ImageVector get() = Icons.Rounded.EditNote
    public val Weight: ImageVector get() = Icons.Rounded.MonitorWeight
    public val Length: ImageVector get() = Icons.Rounded.Straighten
    public val HeadCircumference: ImageVector get() = Icons.Rounded.Face
    public val Chart: ImageVector get() = Icons.AutoMirrored.Rounded.ShowChart
    public val Emergency: ImageVector get() = Icons.Rounded.Emergency
    public val Call: ImageVector get() = Icons.Rounded.Call
    public val Reminder: ImageVector get() = Icons.Rounded.Alarm
    public val ReminderOff: ImageVector get() = Icons.Rounded.AlarmOff
    public val ReminderPaused: ImageVector get() = Icons.Rounded.PauseCircle
    public val Warning: ImageVector get() = Icons.Rounded.Warning
    public val Timer: ImageVector get() = Icons.Rounded.Timer
    public val Stop: ImageVector get() = Icons.Rounded.StopCircle
    public val Pause: ImageVector get() = Icons.Rounded.Pause
    public val Resume: ImageVector get() = Icons.Rounded.PlayArrow
    public val SwitchSide: ImageVector get() = Icons.Rounded.SwapHoriz
    public val Photo: ImageVector get() = Icons.Rounded.PhotoCamera
    public val Audio: ImageVector get() = Icons.Rounded.Mic
    public val Video: ImageVector get() = Icons.Rounded.Videocam
    public val Attachment: ImageVector get() = Icons.Rounded.AttachFile
    public val NightMode: ImageVector get() = Icons.Rounded.DarkMode
    public val DayMode: ImageVector get() = Icons.Rounded.LightMode
    public val Info: ImageVector get() = Icons.Rounded.Info
    public val Terms: ImageVector get() = Icons.Rounded.Gavel
    public val Privacy: ImageVector get() = Icons.Rounded.Shield
    public val Source: ImageVector get() = Icons.Rounded.Code
    public val WhatsNew: ImageVector get() = Icons.Rounded.NewReleases
    public val Backup: ImageVector get() = Icons.Rounded.Backup
    public val Restore: ImageVector get() = Icons.Rounded.SettingsBackupRestore
    public val Encrypted: ImageVector get() = Icons.Rounded.Lock
    public val Home: ImageVector get() = Icons.Rounded.Home
    public val Growth: ImageVector get() = Chart
    public val Settings: ImageVector get() = Icons.Rounded.Settings
    public val More: ImageVector get() = Icons.Rounded.MoreVert
    public val Close: ImageVector get() = Icons.Rounded.Close
    public val Back: ImageVector get() = Icons.AutoMirrored.Rounded.ArrowBack

    /** Trailing affordance on cards and rows that open another screen. */
    public val Chevron: ImageVector get() = Icons.AutoMirrored.Rounded.KeyboardArrowRight

    /** The icon for a record type. */
    public fun forType(type: LbRecordType): ImageVector =
        when (type) {
            LbRecordType.Feeding -> Feeding
            LbRecordType.DiaperWet -> DiaperWet
            LbRecordType.DiaperDirty -> DiaperDirty
            LbRecordType.Sleep -> Sleep
            LbRecordType.Symptom -> Symptom
            LbRecordType.Growth -> Weight
        }
}
