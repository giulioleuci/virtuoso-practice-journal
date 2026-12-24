package com.virtuoso.practicejournal.feature.lessons.domain

/** Which lesson is being taken: one already logged, or the one of a teacher or of a subject on a `date`. */
data class LessonAddress(val lesson: Int? = null, val recurrence: Int? = null, val subject: Int? = null, val date: String? = null) {
    /** As the earlier versions of the app kept it on the device. */
    val text get() = PATH + listOfNotNull(lesson?.let { "lesson=$it" }, recurrence?.let { "recurrence=$it" }, subject?.let { "subject=$it" }, date?.let { "date=$it" }).joinToString("&")
    /** Names what is being typed for it. No date: one lesson at a time, and a new date must not hide the text. */
    val scope get() = lesson?.let { "lesson-$it" } ?: recurrence?.let { "recurrence-$it" } ?: "subject-$subject"
    companion object {
        private const val PATH = "/lessons/live?"
        fun of(text: String) = text.substringAfter('?', "").split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }.let { LessonAddress(it["lesson"]?.toIntOrNull(), it["recurrence"]?.toIntOrNull(), it["subject"]?.toIntOrNull(), it["date"]) }
    }
}
