package com.android.practice.food.app

import android.app.Application
import com.android.practice.food.core.network.NetworkClient

class FoodApplication: Application() {

    override fun onCreate() {
        super.onCreate()
        NetworkClient.init(this)
    }
}
