package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/** How records are written, in the database, in backups and in shared files. */
@OptIn(ExperimentalSerializationApi::class)
val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
