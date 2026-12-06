package com.android.practice.foodbus.core.network

import java.io.IOException

class ApiException(val httpCode: Int, message: String) : IOException(message)
