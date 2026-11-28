package com.happypuppy.simplerandomreminders.data.quotes

import android.content.Context
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AssetBundledQuotesLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : BundledQuotesLoader {

    private val mutex = Mutex()

    @Volatile
    private var cachedPacks: List<QuotePack>? = null

    override suspend fun loadQuotePacks(): List<QuotePack> {
        cachedPacks?.let { return it }
        return mutex.withLock {
            cachedPacks?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val fileNames = context.assets.list(BundledQuotesLoader.ASSET_DIR)
                    ?.filter { it.endsWith(".json") }
                    ?.sorted()
                    .orEmpty()

                val loaded = fileNames.map { fileName ->
                    val jsonString = context.assets.open("${BundledQuotesLoader.ASSET_DIR}/$fileName")
                        .bufferedReader()
                        .use { it.readText() }
                    QuotePackParser.parse(jsonString)
                }
                QuotePackParser.sortPacks(loaded).also { cachedPacks = it }
            }
        }
    }
}
