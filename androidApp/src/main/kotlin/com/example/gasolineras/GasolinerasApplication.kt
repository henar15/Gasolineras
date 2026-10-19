package com.example.gasolineras

import android.app.Application
import com.example.gasolineras.core.di.initKoin
import com.example.gasolineras.core.platform.AdsConfig
import com.example.gasolineras.core.platform.AndroidAppConfig
import com.example.gasolineras.core.platform.NotificationConfig
import org.koin.android.ext.koin.androidContext

class GasolinerasApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@GasolinerasApplication) }
        AndroidAppConfig.ads = AdsConfig(
            bannerUnitId = BuildConfig.ADMOB_BANNER,
            nativeUnitId = BuildConfig.ADMOB_NATIVO
        )
        AndroidAppConfig.notifications = NotificationConfig(smallIconRes = R.drawable.ic_launcher_monochrome)
    }
}
