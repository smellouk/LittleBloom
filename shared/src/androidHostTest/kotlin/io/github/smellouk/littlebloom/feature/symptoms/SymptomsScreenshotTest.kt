package io.github.smellouk.littlebloom.feature.symptoms

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val today = LocalDate(2026, 11, 25)
private val now = Instant.parse("2026-11-25T10:00:00Z")

internal object SymptomsFixtures {
    val empty = SymptomsListUiState(loading = false, today = today, hasAny = false)

    val typical =
        SymptomsListUiState(
            loading = false,
            today = today,
            hasAny = true,
            infoVisible = true,
            days =
                listOf(
                    ObservationDay(
                        today,
                        listOf(
                            ObservationListItem(
                                RecordId("1"),
                                ObservationCategory.NOISY_BREATHING,
                                "Louder when lying on her back after the evening feed, quieter when upright.",
                                LocalDateTime(today, LocalTime(10, 5)),
                                photos = 0,
                                audios = 1,
                                videos = 0,
                            ),
                            ObservationListItem(
                                RecordId("2"),
                                ObservationCategory.COUGHING_DURING_FEEDING,
                                "Short cough at the start of the feed.",
                                LocalDateTime(today, LocalTime(7, 30)),
                                photos = 2,
                                audios = 0,
                                videos = 1,
                            ),
                        ),
                    ),
                    ObservationDay(
                        LocalDate(2026, 11, 24),
                        listOf(
                            ObservationListItem(
                                RecordId("3"),
                                ObservationCategory.REFLUX_VOMITING,
                                "Spit up a small amount after burping.",
                                LocalDateTime(LocalDate(2026, 11, 24), LocalTime(21, 40)),
                                0,
                                0,
                                0,
                            ),
                        ),
                    ),
                ),
        )

    private val obsId = RecordId("obs")
    val attachments =
        listOf(
            Attachment(RecordId("p"), obsId, AttachmentKind.PHOTO, "image/jpeg", 1_843_200, now),
            Attachment(RecordId("a"), obsId, AttachmentKind.AUDIO, "audio/mp4", 245_760, now),
        )

    val formWithErrors =
        ObservationEditUiState(
            isNew = true,
            loading = false,
            category = null,
            date = today,
            time = LocalTime(10, 5),
            description = "",
            attachments = attachments,
            errors = setOf(ObservationFormError.CATEGORY_MISSING, ObservationFormError.DESCRIPTION_MISSING),
        )

    val formRecording =
        ObservationEditUiState(
            isNew = false,
            loading = false,
            category = ObservationCategory.NOISY_BREATHING,
            date = today,
            time = LocalTime(10, 5),
            description = "Louder when lying on her back.",
            recording = 42.seconds,
            attachmentProblem = AttachmentProblem.MIC_PERMISSION_DENIED,
        )

    val detail =
        ObservationDetailUiState(
            loading = false,
            observation =
                ObservationDetail(
                    obsId,
                    ObservationCategory.NOISY_BREATHING,
                    LocalDateTime(today, LocalTime(10, 5)),
                    "Louder when lying on her back after the evening feed, quieter when upright.",
                    "Paediatrician appointment on Friday.",
                    attachments + Attachment(RecordId("v"), obsId, AttachmentKind.VIDEO, "video/mp4", 12_582_912, now),
                ),
            playingAudio = RecordId("a"),
        )
}

class SymptomsScreenshotTest : LbScreenshotTest() {
    @Test
    fun listEmpty() =
        captureThemed("symptoms/list_empty", padding = 0) {
            SymptomsListScreen(SymptomsFixtures.empty, {}, {}, {}, {}, {})
        }

    @Test
    fun listTypical() =
        captureThemed("symptoms/list_typical", padding = 0) {
            SymptomsListScreen(SymptomsFixtures.typical, {}, {}, {}, {}, {})
        }

    @Test
    fun formErrors() =
        captureThemed("symptoms/form_errors", padding = 0, fontScales = listOf(1f, 2f)) {
            ObservationEditScreen(SymptomsFixtures.formWithErrors, {}, {}, {}, {}, {}, {}, {})
        }

    @Test
    fun formRecording() =
        captureThemed("symptoms/form_recording", padding = 0) {
            ObservationEditScreen(SymptomsFixtures.formRecording, {}, {}, {}, {}, {}, {}, {})
        }

    @Test
    fun detail() =
        captureThemed("symptoms/detail", padding = 0) {
            ObservationDetailScreen(SymptomsFixtures.detail, {}, {}, {}, {})
        }
}
