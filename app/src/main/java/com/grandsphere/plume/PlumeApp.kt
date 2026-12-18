package com.grandsphere.plume

import android.app.Application
import com.grandsphere.plume.data.Repository

class PlumeApp : Application() {
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Repository(this)
    }
}
