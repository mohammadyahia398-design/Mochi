package com.mochi.app.runtime

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.util.Log
import com.mochi.adapter.instagram.MochiRuntimeContract
import com.mochi.app.data.DataStoreSettingsRepository
import com.mochi.app.settings.TargetApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

/**
 * Read-only, package-verified bridge. Instagram can retrieve only its own visual settings.
 * The DataStore observer keeps an immutable snapshot in memory, so Binder calls never wait
 * for disk I/O and never block Instagram's UI thread on a settings-file read.
 */
class MochiRuntimeConfigProvider : ContentProvider() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val currentSettings = AtomicReference<com.mochi.app.settings.AppGlassSettings?>(null)

    override fun onCreate(): Boolean {
        val appContext = context?.applicationContext ?: return false
        val repository = DataStoreSettingsRepository(appContext)
        scope.launch {
            repository.observeSettings()
                .map { it[TargetApp.INSTAGRAM] }
                .distinctUntilChanged()
                .catch { error ->
                    Log.w(TAG, "Settings stream unavailable; bridge remains disabled", error)
                    emit(com.mochi.app.settings.AppGlassSettings.defaultsFor(TargetApp.INSTAGRAM))
                }
                .collect { settings ->
                    currentSettings.set(settings)
                    appContext.contentResolver.notifyChange(MochiRuntimeContract.SETTINGS_URI, null)
                }
        }
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != MochiRuntimeContract.METHOD_READ_INSTAGRAM) return null

        val appContext = context?.applicationContext ?: return unavailableBundle()
        val trustedCaller = try {
            RuntimeCallerPolicy.isAllowed(
                getCallingPackage(),
                appContext.packageManager.getPackagesForUid(Binder.getCallingUid()),
            )
        } catch (_: Exception) {
            false
        }
        if (!trustedCaller) {
            Log.w(TAG, "Rejected runtime config request from an untrusted UID")
            return unavailableBundle()
        }

        val settings = currentSettings.get() ?: return unavailableBundle()
        val config = settings.toGlassConfig()
        return Bundle().apply {
            putInt(MochiRuntimeContract.KEY_SCHEMA, MochiRuntimeContract.SCHEMA_VERSION)
            putBoolean(MochiRuntimeContract.KEY_AVAILABLE, true)
            putBoolean(MochiRuntimeContract.KEY_ENABLED, settings.enabled)
            putFloat(MochiRuntimeContract.KEY_TRANSPARENCY, config.transparency)
            putFloat(MochiRuntimeContract.KEY_BLUR, config.blurDp)
            putFloat(MochiRuntimeContract.KEY_SATURATION, config.saturation)
            putInt(MochiRuntimeContract.KEY_COLOR, config.glassColor)
            putFloat(MochiRuntimeContract.KEY_HIGHLIGHT, config.highlightIntensity)
            putFloat(MochiRuntimeContract.KEY_SHADOW, config.shadowIntensity)
            putFloat(MochiRuntimeContract.KEY_REFLECTION, config.reflectionIntensity)
            putFloat(MochiRuntimeContract.KEY_CORNER, config.cornerRadiusDp)
            putFloat(MochiRuntimeContract.KEY_REFRACTION_HEIGHT, config.refractionHeightDp)
            putFloat(MochiRuntimeContract.KEY_REFRACTION_AMOUNT, config.refractionAmountDp)
            putFloat(MochiRuntimeContract.KEY_CHROMATIC, config.chromaticAberration)
            putFloat(MochiRuntimeContract.KEY_ANIMATION, config.animationIntensity)
            putFloat(MochiRuntimeContract.KEY_RESOLUTION, config.backdropResolutionScale)
        }
    }

    private fun unavailableBundle() = Bundle().apply {
        putInt(MochiRuntimeContract.KEY_SCHEMA, MochiRuntimeContract.SCHEMA_VERSION)
        putBoolean(MochiRuntimeContract.KEY_AVAILABLE, false)
        putBoolean(MochiRuntimeContract.KEY_ENABLED, false)
    }

    // This provider deliberately exposes no general-purpose query or write surface.
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun shutdown() {
        scope.cancel()
        super.shutdown()
    }

    private companion object {
        const val TAG = "MOCHI-RuntimeBridge"
    }
}
