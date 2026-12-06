package com.android.practice.foodbus

import android.app.Application
import com.android.practice.foodbus.core.network.NetworkClient

class FoodBusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NetworkClient.init(this)
    }
}
