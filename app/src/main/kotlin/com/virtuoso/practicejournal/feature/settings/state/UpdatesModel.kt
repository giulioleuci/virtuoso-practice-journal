package com.virtuoso.practicejournal.feature.settings.state

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.feature.settings.data.APK
import com.virtuoso.practicejournal.feature.settings.data.isNewer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val OFF = "virtuoso-updates-off"
private const val IGNORED = "virtuoso-updates-ignored"

/**
 * New versions of the app installed from GitHub; one from a store has none of this. The choices are of this installation, not of the journal: they stay on the device, out of
 * the backups. `latest`: the tag of the latest release, null when there is none; it throws without an answer.
 */
@Stable
class UpdatesModel(private val storage: Storage, private val profiles: ProfileRepository, val version: String, private val latest: () -> String?, private val feedback: Feedback, private val t: Texts) {
    private var off by mutableStateOf(storage[OFF] != null)
    /** Whether every launch asks GitHub. */
    var atLaunch get() = !off; set(on) { off = !on; storage[OFF] = if (on) null else "1" }
    /** What a launch found, until the page it began on says whether it is still there to offer it. */
    var found by mutableStateOf<String?>(null); private set
    /** The version the screen shows. */
    var offered by mutableStateOf<String?>(null); private set
    var checking by mutableStateOf(false); private set

    private suspend fun newer() = withContext(Dispatchers.IO) { latest() }?.removePrefix("v")?.takeIf { isNewer(it, version) }
    suspend fun launch() {
        if (off || profiles.profile?.onboarded != true) return
        try { found = newer()?.takeIf { it != storage[IGNORED] } } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("Virtuoso", e) }
    }
    /** Offers what the launch found, unless the musician has already begun something: then the next launch does. */
    fun settle(free: Boolean) { if (free) offered = found; found = null }
    /** Asked for: it always answers, also with a version ignored before. */
    suspend fun check() {
        if (checking) return
        checking = true
        try { offered = newer(); if (offered == null) feedback.toast(t("update.latest", "version" to version)) }
        catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("Virtuoso", e); feedback.toast(t("update.failed")) } finally { checking = false }
    }

    /** `open` gets the address of the APK. */
    fun download(open: (String) -> Unit) { if (feedback.attempt { open(APK) }) close() }
    fun ignore() { storage[IGNORED] = offered; close() }
    fun close() { offered = null; found = null }
}
