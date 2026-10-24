package com.example.gasolineras

import android.app.Application
import com.example.gasolineras.core.di.initKoin
import com.example.gasolineras.core.platform.AdsActivityTracker
import com.example.gasolineras.core.platform.AndroidAppConfig
import com.example.gasolineras.core.platform.NotificationConfig
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext

class GasolinerasApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@GasolinerasApplication) }
        // Creating the tracker registers its lifecycle callbacks, so it sees the first Activity.
        get<AdsActivityTracker>()
        AndroidAppConfig.notifications = NotificationConfig(smallIconRes = R.drawable.ic_launcher_monochrome)
    }
}
