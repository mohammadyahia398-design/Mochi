package com.mochi.adapter.instagram

import android.app.Activity
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import com.mochi.adapter.instagram.R
import com.mochi.glass.GlassBackdropSource
import com.mochi.glass.GlassConfig
import com.mochi.glass.GlassView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

/** The pill only changes when its selected tab or measured position changes. */
internal data class PillTargetUpdate(val x: Float, val y: Float, val animate: Boolean)

/**
 * Tracks the selected pill target so a pre-draw callback does not cancel an animation
 * on the very next frame by repeatedly assigning the same coordinates.
 */
internal class PillTargetTracker {
    private var selectedIndex = -1
    private var targetX = Float.NaN
    private var targetY = Float.NaN

    fun update(index: Int, x: Float, y: Float): PillTargetUpdate? {
        val selectionChanged = index != selectedIndex
        val positionChanged = x != targetX || y != targetY
        if (!selectionChanged && !positionChanged) return null

        val animate = selectionChanged && selectedIndex >= 0
        selectedIndex = index
        targetX = x
        targetY = y
        return PillTargetUpdate(x, y, animate)
    }
}

/** Instagram identifiers are resolved by resource name, never by unstable numeric IDs. */
internal object InstagramTarget {
    const val PACKAGE_NAME = "com.instagram.android"
    val navigationTabResourceNames = listOf("feed_tab", "clips_tab", "direct_tab", "search_tab", "profile_tab")
    fun isMainProcess(packageName: String?, processName: String?): Boolean =
        packageName == PACKAGE_NAME && processName == PACKAGE_NAME
    fun selectedIndex(states: List<Boolean>): Int {
        val selected = states.indexOfFirst { it }
        return if (selected >= 0) selected else 0
    }
}

/** Captures the content behind the tab bar for MOCHI's shared rendering engine. */
private class InstagramBackdropSource(
    private val host: ViewGroup,
    private val excludedBar: View,
    private val surface: View,
) : GlassBackdropSource {
    private val hostLocation = IntArray(2)
    private val surfaceLocation = IntArray(2)

    override fun hasBackdrop(): Boolean =
        host.isAttachedToWindow && surface.isAttachedToWindow &&
            surface.width > 0 && surface.height > 0

    override fun drawBackdrop(canvas: Canvas) {
        if (!hasBackdrop()) return
        host.getLocationInWindow(hostLocation)
        surface.getLocationInWindow(surfaceLocation)
        val oldAlpha = excludedBar.alpha
        val save = canvas.save()
        try {
            canvas.translate(
                (hostLocation[0] - surfaceLocation[0]).toFloat(),
                (hostLocation[1] - surfaceLocation[1]).toFloat(),
            )
            // Exclude the bar itself so neither its icons nor the glass are captured recursively.
            excludedBar.alpha = 0f
            host.draw(canvas)
        } finally {
            excludedBar.alpha = oldAlpha
            canvas.restoreToCount(save)
        }
    }
}

/**
 * Adds a glass capsule and selected-tab lens without replacing Instagram's controls.
 * If the expected hierarchy is missing, this adapter does not modify the target UI.
 */
private object InstagramTabBarAdapter {
    private const val MIN_RECOGNIZED_TABS = 4
    private const val PILL_INSET_DP = 4f
    private const val PILL_ANIMATION_MS = 250L

    fun install(activity: Activity, bar: ViewGroup, config: GlassConfig) {
        if (bar.getTag(R.id.mochi_instagram_installation) != null) return
        val host = bar.parent as? ViewGroup ?: return
        val tabs = InstagramTarget.navigationTabResourceNames.mapNotNull { name ->
            val id = bar.resources.getIdentifier(name, "id", InstagramTarget.PACKAGE_NAME)
            if (id == 0) null else bar.findViewById<View>(id)
        }
        if (tabs.size < MIN_RECOGNIZED_TABS || bar.width <= 0 || bar.height <= 0) return

        val installation = Installation(bar, host, tabs, config)
        bar.setTag(R.id.mochi_instagram_installation, installation)
        try {
            installation.attach()
        } catch (t: Throwable) {
            android.util.Log.w("MOCHI-Instagram", "Installation failed; restoring original bar", t)
            installation.dispose()
        }
    }

    fun applyConfig(activity: Activity, bar: ViewGroup, config: InstagramRuntimeConfig) {
        if (!config.shouldApply) {
            uninstall(bar)
            return
        }
        val installation = bar.getTag(R.id.mochi_instagram_installation) as? Installation
        if (installation != null) {
            installation.updateConfig(config.glass)
        } else {
            install(activity, bar, config.glass)
        }
    }

    fun uninstall(bar: ViewGroup) {
        (bar.getTag(R.id.mochi_instagram_installation) as? Installation)?.dispose()
    }

    private class Installation(
        private val bar: ViewGroup,
        host: ViewGroup,
        private val tabs: List<View>,
        initialConfig: GlassConfig,
    ) : View.OnAttachStateChangeListener {
        private val density = bar.resources.displayMetrics.density
        private val originalBackground = bar.background
        private val overlay = FrameLayout(bar.context).apply {
            clipChildren = false
            clipToPadding = false
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val glass = GlassView(bar.context).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            config = initialConfig.sanitized()
        }
        private val pill = GlassView(bar.context).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            config = initialConfig.sanitized()
        }
        private val preDraw = ViewTreeObserver.OnPreDrawListener {
            safeUpdatePill()
            true
        }
        private val pillTargetTracker = PillTargetTracker()
        private var disposed = false

        init {
            glass.backdropSource = InstagramBackdropSource(host, bar, glass)
            pill.backdropSource = InstagramBackdropSource(host, bar, pill)
        }

        fun updateConfig(config: GlassConfig) {
            if (disposed) return
            val safe = config.sanitized()
            glass.config = safe
            pill.config = safe
        }

        fun attach() {
            bar.background = ColorDrawable(Color.TRANSPARENT)
            overlay.addView(glass, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            ))
            overlay.addView(pill, FrameLayout.LayoutParams(1, 1))
            // Index zero draws glass below Instagram's original icons and touch targets.
            bar.addView(overlay, 0, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            ))
            bar.addOnAttachStateChangeListener(this)
            bar.viewTreeObserver.takeIf { it.isAlive }?.addOnPreDrawListener(preDraw)
            safeUpdatePill()
        }

        private fun safeUpdatePill() {
            if (disposed || !bar.isAttachedToWindow || tabs.isEmpty()) return
            try {
                val index = InstagramTarget.selectedIndex(tabs.map { it.isSelected || it.isActivated })
                val tab = tabs.getOrNull(index) ?: return
                if (!tab.isShown || tab.width <= 0 || tab.height <= 0) return

                val barLocation = IntArray(2)
                val tabLocation = IntArray(2)
                bar.getLocationInWindow(barLocation)
                tab.getLocationInWindow(tabLocation)

                val inset = (PILL_INSET_DP * density).roundToInt()
                val width = (tab.width - inset * 2).coerceAtLeast(1)
                val height = (tab.height - inset * 2).coerceAtLeast(1)
                val x = (tabLocation[0] - barLocation[0] + inset).toFloat()
                val y = (tabLocation[1] - barLocation[1] + inset).toFloat()

                val params = pill.layoutParams as? FrameLayout.LayoutParams
                    ?: FrameLayout.LayoutParams(width, height)
                if (params.width != width || params.height != height) {
                    params.width = width
                    params.height = height
                    pill.layoutParams = params
                }

                val target = pillTargetTracker.update(index, x, y) ?: return
                if (target.animate) {
                    pill.animate().cancel()
                    pill.animate().x(target.x).y(target.y)
                        .setDuration(PILL_ANIMATION_MS)
                        .setInterpolator(OvershootInterpolator(0.55f))
                        .start()
                } else {
                    pill.animate().cancel()
                    pill.x = target.x
                    pill.y = target.y
                }
            } catch (t: Throwable) {
                android.util.Log.w("MOCHI-Instagram", "Selected-tab update skipped safely", t)
            }
        }

        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) = dispose()

        fun dispose() {
            if (disposed) return
            disposed = true
            bar.viewTreeObserver.takeIf { it.isAlive }?.removeOnPreDrawListener(preDraw)
            bar.removeOnAttachStateChangeListener(this)
            pill.animate().cancel()
            (overlay.parent as? ViewGroup)?.removeView(overlay)
            bar.background = originalBackground
            if (bar.getTag(R.id.mochi_instagram_installation) === this) {
                bar.setTag(R.id.mochi_instagram_installation, null)
            }
            glass.release()
            pill.release()
        }
    }

/** Watches Instagram windows and attaches only when the expected bottom-tab hierarchy exists. */
private object InstagramRuntime {
    fun onActivityResumed(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val decor = activity.window?.decorView ?: return
        var watcher = decor.getTag(R.id.mochi_instagram_watcher) as? WindowWatcher
        if (watcher == null) {
            watcher = WindowWatcher(activity, decor)
            decor.setTag(R.id.mochi_instagram_watcher, watcher)
            decor.viewTreeObserver.takeIf { it.isAlive }?.addOnGlobalLayoutListener(watcher)
            decor.addOnAttachStateChangeListener(watcher)
            watcher.start()
        } else {
            watcher.refreshConfig()
            watcher.scan()
        }
    }

    fun onActivityDestroying(activity: Activity) {
        val decor = activity.window?.decorView ?: return
        (decor.getTag(R.id.mochi_instagram_watcher) as? WindowWatcher)?.dispose()
    }

    private class WindowWatcher(activity: Activity, decor: View) :
        ViewTreeObserver.OnGlobalLayoutListener, View.OnAttachStateChangeListener {
        private val activityRef = WeakReference(activity)
        private val decorRef = WeakReference(decor)
        private var currentBarRef: WeakReference<ViewGroup>? = null
        private var runtimeConfig = InstagramRuntimeConfig.unavailable()
        private var disposed = false
        private val configObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshConfig()
            }
        }

        fun start() {
            val activity = activityRef.get() ?: return dispose()
            try {
                activity.contentResolver.registerContentObserver(
                    MochiRuntimeContract.SETTINGS_URI,
                    false,
                    configObserver,
                )
            } catch (error: Exception) {
                android.util.Log.w("MOCHI-Instagram", "Could not observe MOCHI settings; will refresh on resume", error)
            }
            refreshConfig()
        }

        fun refreshConfig() {
            if (disposed) return
            val activity = activityRef.get() ?: return dispose()
            val next = InstagramRuntimeConfigClient.read(activity)
            if (next != runtimeConfig) {
                runtimeConfig = next
                scan()
            }
        }

        override fun onGlobalLayout() = scan()

        fun scan() {
            if (disposed) return
            val activity = activityRef.get() ?: return dispose()
            val decor = decorRef.get() ?: return dispose()
            if (activity.isFinishing || activity.isDestroyed) return dispose()

            val id = decor.resources.getIdentifier("tab_bar", "id", InstagramTarget.PACKAGE_NAME)
            val candidate = if (id == 0) null else decor.findViewById<View>(id) as? ViewGroup
            val current = currentBarRef?.get()
            if (candidate !== current) {
                current?.let(InstagramTabBarAdapter::uninstall)
                currentBarRef = null
            }
            if (candidate == null || !candidate.isAttachedToWindow ||
                candidate.width <= 0 || candidate.height <= 0
            ) return

            currentBarRef = WeakReference(candidate)
            if (!runtimeConfig.shouldApply) {
                InstagramTabBarAdapter.uninstall(candidate)
                return
            }

            // Tablet side rails are deferred; this batch handles phone bottom navigation only.
            val railId = decor.resources.getIdentifier("ls_nav_bar", "id", InstagramTarget.PACKAGE_NAME)
            val railVisible = railId != 0 && decor.findViewById<View>(railId)?.isShown == true
            val isWide = activity.resources.configuration.smallestScreenWidthDp >= 600
            if (railVisible || isWide) {
                InstagramTabBarAdapter.uninstall(candidate)
                return
            }
            InstagramTabBarAdapter.applyConfig(activity, candidate, runtimeConfig)
        }

        fun dispose() {
            if (disposed) return
            disposed = true
            val activity = activityRef.get()
            if (activity != null) {
                try {
                    activity.contentResolver.unregisterContentObserver(configObserver)
                } catch (_: Exception) {
                    // The observer may already have been detached by process teardown.
                }
            }
            val decor = decorRef.get()
            if (decor != null) {
                decor.viewTreeObserver.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(this)
                decor.removeOnAttachStateChangeListener(this)
                if (decor.getTag(R.id.mochi_instagram_watcher) === this) {
                    decor.setTag(R.id.mochi_instagram_watcher, null)
                }
            }
            currentBarRef?.get()?.let(InstagramTabBarAdapter::uninstall)
            currentBarRef = null
        }

        override fun onViewAttachedToWindow(v: View) = scan()
        override fun onViewDetachedFromWindow(v: View) = dispose()
    }
}

/** Xposed entry point: hooks only Instagram's main process and isolates hook failures. */
class InstagramHookEntry : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (!InstagramTarget.isMainProcess(lpparam.packageName, lpparam.processName)) return
        XposedBridge.log("MOCHI: Instagram adapter loaded in " + lpparam.processName)
        try {
            XposedHelpers.findAndHookMethod(
                Activity::class.java, "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        safe("Activity.onResume") { InstagramRuntime.onActivityResumed(activity) }
                    }
                },
            )
            XposedHelpers.findAndHookMethod(
                Activity::class.java, "onDestroy",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        safe("Activity.onDestroy") { InstagramRuntime.onActivityDestroying(activity) }
                    }
                },
            )
        } catch (t: Throwable) {
            XposedBridge.log("MOCHI: could not install Instagram lifecycle hooks: " + t)
        }
    }

    private inline fun safe(label: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            XposedBridge.log("MOCHI: " + label + " failed safely: " + t)
        }
    }
}
