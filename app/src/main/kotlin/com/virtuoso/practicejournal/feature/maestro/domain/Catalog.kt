package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.resource
import kotlinx.serialization.Serializable

// The models offered for each provider, as the files of `resources/models` say.

/** What is known of a model. `freePerDay`: requests a day with a free key; `paid`: no free key reaches it; `usdIn`, `usdOut`: dollars per million tokens. */
@Serializable class ModelInfo(val id: String, val kind: String? = null, val freePerDay: Int? = null, val paid: Boolean = false, val usdIn: Double? = null, val usdOut: Double? = null)
/** `default`: the model proposed; `lighter`: the one to try when the free quota ends; `freePerDay`, of the whole provider: requests to its free models. */
@Serializable class Catalog(val checked: String = "", val default: String = "", val lighter: String? = null, val freePerDay: Int? = null, val freePerDayWithCredits: Int? = null, val models: List<ModelInfo> = emptyList())

private val catalogs by lazy { Provider.entries.associateWith { if (it == Provider.other) Catalog() else resource<Catalog>("models/${it.name}.json") } }
fun catalog(of: Provider): Catalog = catalogs.getValue(of)
