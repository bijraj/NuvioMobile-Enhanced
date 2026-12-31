import com.nuvio.app.features.addons.AddonStorage
import com.nuvio.app.features.plugins.runtime.withPluginThread
import com.nuvio.app.features.plugins.runtime.pluginDispatcher
import com.nuvio.app.features.trailer.TrailerExtractionPlatform
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.coroutineContext
fun main(args:Array<String>) {
    runBlocking {
        if (args.isEmpty()) {
            AddonStorage.savePendingEdits(1,"queue-1")
            AddonStorage.savePendingEdits(2,"queue-2")
            check(AddonStorage.loadPendingEdits(1)=="queue-1")
            AddonStorage.savePendingEdits(1,null)
        }
        check(AddonStorage.loadPendingEdits(1)==null)
        check(AddonStorage.loadPendingEdits(2)=="queue-2")
        check(AddonStorage.loadPendingEdits(3)==null)
        check(withPluginThread { kotlin.coroutines.coroutineContext[ContinuationInterceptor] === pluginDispatcher })
        val sample = "https://example.invalid/probe"
        check(TrailerExtractionPlatform.resolvePlayableUrl(sample)==sample)
    }
    println("PASS add-on profile queue, plugin dispatch, local trailer URL check, restart="+args.isNotEmpty())
}
