package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.resource
import kotlinx.serialization.Serializable

// The models offered for each provider, as the files of `resources/models` say.

/** What is known of a model. `freePerDay`: requests a day with a free key; `paid`: no free key reaches it; `usdIn`, `usdOut`: dollars per million tokens. */
@Serializable class ModelInfo(val id: String, val kind: String? = null, val freePerDay: Int? = null, val paid: Boolean = false, val usdIn: Double? = null, val usdOut: Double? = null)
/** `decisions`: the models that only decide, the first to try first. `default`: the model proposed; `lighter`: the one to try when the free quota ends; `freePerDay`, of the whole provider: requests to its free models. */
@Serializable class Catalog(val checked: String = "", val default: String = "", val lighter: String? = null, val freePerDay: Int? = null, val freePerDayWithCredits: Int? = null, val models: List<ModelInfo> = emptyList(), val decisions: List<ModelInfo> = emptyList())

private val catalogs by lazy { Provider.entries.associateWith { if (it == Provider.other) Catalog() else resource<Catalog>("models/${it.name}.json") } }
fun catalog(of: Provider): Catalog = catalogs.getValue(of)
private fun known(of: Provider, model: String) = catalog(of).let { c -> (c.models + c.decisions).find { it.id == model } }

/** Stands for the model the app picks (`suggested`). No model can be called so (`isModel`). */
const val SUGGESTED = "*"
/** For each job the models worth asking, `provider:model`, the best for its price first: one order, without ties (`resources/models/suggested.json`). */
@Serializable class Rankings(val checked: String = "", val main: List<String> = emptyList(), val score: List<String> = emptyList(), val quick: List<String> = emptyList())
private val rankings by lazy { resource<Rankings>("models/suggested.json") }
/** The spare is picked from the models for the texts. */
fun ranking(job: Job): List<Endpoint> = when (job) { Job.main, Job.spare -> rankings.main; Job.score -> rankings.score; Job.quick, Job.quickSpare -> rankings.quick }
    .map { Endpoint(Provider.valueOf(it.substringBefore(':')), model = it.substringAfter(':'), decides = job.decides) }

private val GOOGLE_FREE = Regex("flash|gemma|decision")
/** Whether a model can be asked without paying. Google says it nowhere for a name the app does not know: its small ones are the free ones. A server of one's own charges nothing here. */
fun isFree(of: Provider, model: String) = when (of) {
    Provider.openrouter -> model.endsWith(":free") || model == "openrouter/free"
    Provider.google -> known(of, model).let { if (it == null) GOOGLE_FREE.containsMatchIn(model) else !it.paid && it.freePerDay != null }
    Provider.other -> true
}

/** Dollars for so many tokens: 0 when nothing is billed, null when the app knows no price. With a Google key what is free is billed only where paying is allowed; a server of one's own charges nothing here. */
fun price(to: Endpoint, input: Int, output: Int, paid: Boolean): Double? = if (isFree(to.provider, to.model) && !(to.provider == Provider.google && paid)) 0.0
    else known(to.provider, to.model)?.let { m -> m.usdIn?.let { i -> m.usdOut?.let { o -> (input * i + output * o) / 1_000_000 } } }

/** The first of the ranking that may be asked: its provider has a key, and it costs nothing or paying is allowed there. `besides`: the model already in use, which is left out, its provider last. */
fun suggestion(job: Job, keyed: (Provider) -> Boolean, paid: (Provider) -> Boolean, agreed: (Endpoint) -> Boolean = { true }, besides: Endpoint? = null): Endpoint? {
    val may = ranking(job).filter { keyed(it.provider) && (paid(it.provider) || isFree(it.provider, it.model)) && !(it.provider == besides?.provider && it.model == besides.model) }.sortedBy { it.provider == besides?.provider }
    return may.firstOrNull(agreed) ?: may.firstOrNull()
}
