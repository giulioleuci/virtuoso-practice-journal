package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.json.Json

/** How records are written, in the database, in backups and in shared files. */
val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
