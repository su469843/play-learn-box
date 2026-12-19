package xyz.doaluan.data.repo

import kotlinx.coroutines.flow.Flow
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.TokenUsageEntity

class UsageRepository(db: AppDatabase) {
    private val dao = db.usageDao()

    val usage: Flow<List<TokenUsageEntity>> = dao.observeAll()

    suspend fun record(capability: String, provider: String, model: String, prompt: Long, completion: Long, total: Long) {
        dao.insert(
            TokenUsageEntity(
                createdAt = System.currentTimeMillis(),
                capability = capability,
                provider = provider,
                model = model,
                promptTokens = prompt,
                completionTokens = completion,
                totalTokens = if (total > 0) total else prompt + completion,
            )
        )
    }

    suspend fun clear() = dao.clear()
}
