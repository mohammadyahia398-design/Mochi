package com.mochi.app.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeCallerPolicyTest {
    @Test fun acceptsOnlyTheExactInstagramPackage() {
        assertTrue(RuntimeCallerPolicy.isAllowed(arrayOf("com.instagram.android")))
        assertFalse(RuntimeCallerPolicy.isAllowed(arrayOf("com.instagram.android:remote")))
        assertFalse(RuntimeCallerPolicy.isAllowed(arrayOf("com.example.other")))
        assertFalse(RuntimeCallerPolicy.isAllowed(emptyArray()))
        assertFalse(RuntimeCallerPolicy.isAllowed(null))
    }

    @Test fun rejectsUidSharedWithUnrelatedPackagesUnlessInstagramIsPresent() {
        assertFalse(RuntimeCallerPolicy.isAllowed(arrayOf("com.example.one", "com.example.two")))
        assertTrue(RuntimeCallerPolicy.isAllowed(arrayOf("com.example.shared", "com.instagram.android")))
    }
}
