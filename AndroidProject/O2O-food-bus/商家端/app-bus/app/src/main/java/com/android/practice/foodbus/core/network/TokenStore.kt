package com.android.practice.foodbus.core.network

import android.content.Context

object TokenStore {
    private const val PREF = "food_bus_auth"
    private const val KEY = "token"
    private const val KEY_USERNAME = "username"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_PHONE = "phone"

    private fun prefs(context: Context) = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun save(context: Context, token: String) {
        prefs(context).edit().putString(KEY, token).apply()
    }

    fun saveMerchant(context: Context, username: String?, nickname: String?, phone: String?) {
        prefs(context).edit()
            .putString(KEY_USERNAME, username)
            .putString(KEY_NICKNAME, nickname)
            .putString(KEY_PHONE, phone)
            .apply()
    }

    fun getUsername(context: Context): String? = prefs(context).getString(KEY_USERNAME, null)
    fun getNickname(context: Context): String? = prefs(context).getString(KEY_NICKNAME, null)
    fun getPhone(context: Context): String? = prefs(context).getString(KEY_PHONE, null)

    fun get(context: Context): String? = prefs(context).getString(KEY, null)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
