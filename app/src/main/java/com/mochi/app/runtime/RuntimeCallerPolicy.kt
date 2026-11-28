package com.mochi.app.runtime

/** Pure allow-list policy kept separate so the trust boundary can be unit-tested. */
internal object RuntimeCallerPolicy {
    const val ALLOWED_PACKAGE = "com.instagram.android"

    /** Require Android's verified calling package and a dedicated (non-shared) UID. */
    fun isAllowed(callingPackage: String?, packagesForUid: Array<String>?): Boolean =
        callingPackage == ALLOWED_PACKAGE &&
            packagesForUid?.let { it.size == 1 && it[0] == ALLOWED_PACKAGE } == true
}
