package org.reelpeer.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import org.reelpeer.app.data.AppPrefs
import org.reelpeer.app.data.ReelpeerApi

class ReelpeerApp : Application(), ImageLoaderFactory {
    lateinit var prefs: AppPrefs
        private set
    lateinit var api: ReelpeerApi
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        api = ReelpeerApi(prefs)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
}
