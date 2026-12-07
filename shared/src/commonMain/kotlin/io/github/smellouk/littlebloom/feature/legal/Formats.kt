package io.github.smellouk.littlebloom.feature.legal

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Short date for meta lines (DESIGN_SYSTEM.md §9.3): EN "25 Nov 2026", DE "25.11.2026". */
fun formatDate(
    date: LocalDate,
    language: AppLanguage,
): String =
    when (language) {
        AppLanguage.DE -> "${date.day.pad()}.${date.month.number.pad()}.${date.year}"
        AppLanguage.FR, AppLanguage.AR -> "${date.day.pad()}/${date.month.number.pad()}/${date.year}"
        AppLanguage.EN -> "${date.day} ${EnglishMonths[date.month.number - 1]} ${date.year}"
    }

private fun Int.pad(): String = toString().padStart(2, '0')

private val EnglishMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
