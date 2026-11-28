package com.mochi.app.runtime

/** Pure allow-list policy kept separate so the trust boundary can be unit-tested. */
internal object RuntimeCallerPolicy {
    const val ALLOWED_PACKAGE = "com.instagram.android"

    fun isAllowed(packagesForUid: Array<String>?): Boolean =
        packagesForUid?.any { it == ALLOWED_PACKAGE } == true
}
