package com.mochi.app.runtime

/** Pure allow-list policy kept separate so the trust boundary can be unit-tested. */
internal object RuntimeCallerPolicy {
    const val ALLOWED_PACKAGE = "com.instagram.android"

    /** Fail closed if the UID is shared; only Instagram's dedicated UID is trusted. */
    fun isAllowed(packagesForUid: Array<String>?): Boolean =
        packagesForUid?.let { it.size == 1 && it[0] == ALLOWED_PACKAGE } == true
}
