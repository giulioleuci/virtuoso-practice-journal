package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy

/** A value kept current: worked out when it is first asked for, and again only once a table of the journal or a state it was read from has changed. */
fun <T> live(read: () -> T): State<T> = derivedStateOf(structuralEqualityPolicy(), read)
