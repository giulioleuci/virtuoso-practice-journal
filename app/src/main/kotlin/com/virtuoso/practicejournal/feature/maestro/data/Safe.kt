package com.virtuoso.practicejournal.feature.maestro.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val STORE = "AndroidKeyStore"
private const val ALIAS = "maestro"
private const val AES = "AES/GCM/NoPadding"
private const val IV = 12

/** How the key of the provider is kept from being read off the device: `seal` before it is written, `unseal` (null when it no longer can) only to make a request. `forget` throws away what opens it. */
class Safe(val seal: (String) -> String, val unseal: (String) -> String?, val forget: () -> Unit)

private fun keys() = KeyStore.getInstance(STORE).apply { load(null) }

/** The one of this phone: AES-256 with a key that never leaves the Android Keystore. It asks for no unlocking, as the automations work while the app is open. */
val KEYSTORE = Safe(
    seal = { text ->
        val key = keys().getKey(ALIAS, null) as SecretKey? ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
        // The Keystore chooses a new IV each time.
        val cipher = Cipher.getInstance(AES).apply { init(Cipher.ENCRYPT_MODE, key) }
        Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP)
    },
    unseal = { sealed ->
        try {
            val all = Base64.decode(sealed, Base64.NO_WRAP)
            (keys().getKey(ALIAS, null) as SecretKey?)?.let { key -> Cipher.getInstance(AES).apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, all, 0, IV)) }.doFinal(all, IV, all.size - IV).decodeToString() }
        } catch (_: Exception) { null } // whatever the system did to its key, the musician pastes theirs again
    },
    forget = { keys().deleteEntry(ALIAS) },
)
