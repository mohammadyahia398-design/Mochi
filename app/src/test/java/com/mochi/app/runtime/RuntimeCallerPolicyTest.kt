package com.mochi.app.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeCallerPolicyTest {
    @Test fun acceptsOnlyTheVerifiedDedicatedInstagramUid() {
        assertTrue(RuntimeCallerPolicy.isAllowed("com.instagram.android", arrayOf("com.instagram.android")))
        assertFalse(RuntimeCallerPolicy.isAllowed("com.instagram.android:remote", arrayOf("com.instagram.android:remote")))
        assertFalse(RuntimeCallerPolicy.isAllowed("com.example.other", arrayOf("com.example.other")))
        assertFalse(RuntimeCallerPolicy.isAllowed(null, arrayOf("com.instagram.android")))
        assertFalse(RuntimeCallerPolicy.isAllowed("com.instagram.android", null))
        assertFalse(RuntimeCallerPolicy.isAllowed("com.instagram.android", emptyArray()))
    }

    @Test fun rejectsSharedUidsEvenWhenInstagramIsOneOfThePackages() {
        assertFalse(RuntimeCallerPolicy.isAllowed("com.instagram.android", arrayOf("com.example.shared", "com.instagram.android")))
    }
}
