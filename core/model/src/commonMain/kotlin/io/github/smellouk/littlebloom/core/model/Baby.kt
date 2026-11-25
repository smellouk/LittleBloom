package io.github.smellouk.littlebloom.core.model

import kotlinx.datetime.LocalDate

public data class Baby(
    val id: RecordId,
    val name: String,
    val birthDate: LocalDate,
    val birthWeightGrams: Int? = null,
    val birthLengthMm: Int? = null,
)
