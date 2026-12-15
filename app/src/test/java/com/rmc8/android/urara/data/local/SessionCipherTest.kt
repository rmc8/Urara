package com.rmc8.android.urara.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCipherTest {

    @Test
    fun `decrypt returns legacy plaintext unchanged`() {
        val cipher = AndroidKeyStoreSessionCipher()
        val legacy = """[{"did":"did:plc:me","handle":"me.bsky.social"}]"""

        assertEquals(legacy, cipher.decrypt(legacy))
    }
}
