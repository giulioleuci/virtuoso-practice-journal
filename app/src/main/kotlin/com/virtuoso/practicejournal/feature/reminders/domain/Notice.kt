package com.virtuoso.practicejournal.feature.reminders.domain

import java.time.LocalDateTime

/** A notification planned for later. The reminder has no words here: it finds them when it is shown. */
data class Notice(val id: Int, val at: LocalDateTime, val title: String = "", val body: String = "")
