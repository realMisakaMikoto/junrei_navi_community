package cn.anitabi.navigator.ui.settings

import cn.anitabi.navigator.data.network.direct.ProviderKeyCheck
import cn.anitabi.navigator.data.network.direct.ProviderUsageMeter
import cn.anitabi.navigator.data.network.direct.UsageCounter
import cn.anitabi.navigator.security.ApiKey
import cn.anitabi.navigator.security.ApiKeyStore
import cn.anitabi.navigator.security.ApiKeys
import cn.anitabi.navigator.security.KeyService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Everything [KeysScreen] can do, kept apart from it so that a test can stand in. */
interface KeyDesk {
    val keys: ApiKeys

    /** False when the phone could not store it; what was there before is kept. */
    suspend fun save(service: KeyService, key: ApiKey): Boolean
    suspend fun remove(service: KeyService)

    /** Returns when the stored key works and otherwise throws what is wrong. */
    suspend fun check(service: KeyService)
    suspend fun used(counter: UsageCounter): Int
}

class StoredKeyDesk(
    private val store: ApiKeyStore,
    private val usage: ProviderUsageMeter,
    private val keyCheck: ProviderKeyCheck,
) : KeyDesk {
    override val keys: ApiKeys get() = store

    override suspend fun save(service: KeyService, key: ApiKey): Boolean = withContext(Dispatchers.IO) { store.save(service, key) }
    override suspend fun remove(service: KeyService) = withContext(Dispatchers.IO) { store.remove(service) }
    override suspend fun check(service: KeyService) = keyCheck.check(service)
    override suspend fun used(counter: UsageCounter): Int = withContext(Dispatchers.IO) { usage.used(counter) }
}
