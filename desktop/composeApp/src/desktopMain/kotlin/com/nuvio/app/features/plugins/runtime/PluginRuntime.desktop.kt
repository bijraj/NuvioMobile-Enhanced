package com.nuvio.app.features.plugins.runtime

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val pluginDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

internal suspend fun <T> withPluginThread(block: suspend () -> T): T =
    withContext(pluginDispatcher) { block() }

internal fun QuickJs.configurePluginRuntime() = Unit
