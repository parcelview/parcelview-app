package dev.parcelview.androidapp

import android.app.Application
import dev.parcelview.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class ParcelViewApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@ParcelViewApplication)
        }
    }
}
