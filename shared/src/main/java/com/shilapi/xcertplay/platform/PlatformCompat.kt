package com.shilapi.xcertplay.platform

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import java.io.File

/** Directories that exist on Android 4.4. [Context.getNoBackupFilesDir] is API 21. */
internal object AppStorage {
    fun noBackupDir(context: Context): File =
        if (Build.VERSION.SDK_INT >= 21) AppStorage21.noBackup(context) else context.filesDir
}

private object AppStorage21 {
    fun noBackup(context: Context): File = context.noBackupFilesDir
}

/**
 * PendingIntent flags. [PendingIntent.FLAG_IMMUTABLE] is API 23; referencing it from a class
 * that loads on Dalvik fails verification for the whole class.
 */
internal object PendingIntentCompat {
    fun broadcastFlags(): Int =
        if (Build.VERSION.SDK_INT >= 23) PendingIntentCompat23.flags() else PendingIntent.FLAG_UPDATE_CURRENT
}

private object PendingIntentCompat23 {
    fun flags(): Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}

/** [Context.RECEIVER_NOT_EXPORTED] is API 33. */
internal object BroadcastCompat {
    fun register(context: Context, receiver: BroadcastReceiver, filter: IntentFilter) {
        if (Build.VERSION.SDK_INT >= 33) BroadcastCompat33.register(context, receiver, filter)
        else context.registerReceiver(receiver, filter)
    }
}

private object BroadcastCompat33 {
    fun register(context: Context, receiver: BroadcastReceiver, filter: IntentFilter) {
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    }
}
