package com.example.gasolineras.core.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/**
 * Remembers the most recent live [Activity] without keeping it alive, because UMP needs an Activity on every call
 * and the ads controller outlives any single one. Create it in `Application.onCreate` so the first Activity is seen.
 */
class AdsActivityTracker(app: Application) : Application.ActivityLifecycleCallbacks {
    private var ref: WeakReference<Activity>? = null

    init {
        app.registerActivityLifecycleCallbacks(this)
    }

    fun current(): Activity? = ref?.get()

    private fun remember(activity: Activity) {
        ref = WeakReference(activity)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = remember(activity)
    override fun onActivityStarted(activity: Activity) = remember(activity)
    override fun onActivityResumed(activity: Activity) = remember(activity)

    override fun onActivityDestroyed(activity: Activity) {
        if (ref?.get() === activity) ref = null
    }

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
