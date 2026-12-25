package com.virtuoso.practicejournal.feature.settings.data

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** True when version `a` is newer than `b` (numeric parts only, optional leading "v"). */
fun isNewer(a: String, b: String): Boolean {
    val (x, y) = listOf(a, b).map { v -> v.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 } }
    return (0..2).map { x.getOrElse(it) { 0 } compareTo y.getOrElse(it) { 0 } }.firstOrNull { it != 0 } == 1
}
const val APK = "https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk"
/** Tag of the latest release, null when there is none. Throws when GitHub gives no answer. */
fun latestRelease(): String? {
    val connection = URI("https://api.github.com/repos/giulioleuci/virtuoso-practice-journal/releases/latest").toURL().openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000; connection.readTimeout = 10_000
    if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
    return connection.inputStream.bufferedReader().use { Json.parseToJsonElement(it.readText()).jsonObject.getValue("tag_name").jsonPrimitive.content }
}
