package com.virtuoso.practicejournal.core.data

import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Profile

/** The musician's settings, which every feature may read. */
class ProfileRepository(private val row: Single<Profile>) {
    /** Null until the onboarding ends. */
    val profile get() = row.value
    fun shows(feature: Feature) = profile?.shows(feature) ?: !feature.optIn
    fun isOff(date: String) = profile?.isOff(date) == true
    fun update(change: (Profile) -> Profile) { profile?.let { row.value = change(it) } }
    fun start(profile: Profile) { row.value = profile }
}
