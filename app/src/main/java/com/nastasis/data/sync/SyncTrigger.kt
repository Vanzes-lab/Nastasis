package com.nastasis.data.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncTrigger @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun requestSync() {
        SyncScheduler.triggerImmediateSync(context)
    }
}
