package com.mediflow.android

import android.app.Application

class MediFlowApp : Application() {
    lateinit var repository: MediFlowRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = MediFlowRepository(this)
    }
}
