package com.virtuoso.practicejournal.core.data

import java.io.File

/** The audio of the recordings: files of their own, so that backups and data wipes of the tables never see them. */
class ClipStore(private val folder: File) {
    fun file(uid: String) = File(folder, "$uid.m4a")
    fun discard(uids: List<String>) = uids.forEach { file(it).delete() }
    fun clear() { folder.deleteRecursively() }
}
