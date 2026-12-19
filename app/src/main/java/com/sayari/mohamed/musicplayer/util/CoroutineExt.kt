package com.sayari.mohamed.musicplayer.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * تشغيل عملية في IO ثم العودة إلى Main
 * @author SAYARI Mohamed
 */
fun <T> CoroutineScope.ioThenMain(
    ioBlock: suspend () -> T,
    onSuccess: (T) -> Unit,
    onError: (Throwable) -> Unit = {}
): Job = launch(Dispatchers.Main) {
    try {
        val result = withContext(Dispatchers.IO) { ioBlock() }
        onSuccess(result)
    } catch (e: Exception) {
        onError(e)
    }
}
