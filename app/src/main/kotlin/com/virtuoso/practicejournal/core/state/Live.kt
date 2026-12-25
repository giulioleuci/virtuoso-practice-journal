package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy

/** A value kept current: worked out when it is first asked for, and again only once a table of the journal or a state it was read from has changed. */
fun <T> live(read: () -> T): State<T> = derivedStateOf(structuralEqualityPolicy(), read)

/** Whether a form differs from what it opened with. Goes after the fields it reads and what fills them: they are copied when it is made. */
fun changes(fields: () -> List<Any?>): State<Boolean> { val first = fields(); return live { fields() != first } }
