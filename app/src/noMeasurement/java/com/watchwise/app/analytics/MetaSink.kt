package com.watchwise.app.analytics

import android.app.Application

internal object MetaSink {
    fun send(app: Application, action: Action) = Unit
    fun stop() = Unit
}
