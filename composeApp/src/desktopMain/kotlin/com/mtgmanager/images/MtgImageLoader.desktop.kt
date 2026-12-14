package com.mtgmanager.images

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.mtgmanager.core.database.DesktopDatabaseDriverFactory
import com.mtgmanager.core.network.NetworkConfig
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.io.File

actual fun buildMtgImageLoader(context: PlatformContext): ImageLoader {
    val imageHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", NetworkConfig.USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

    val cacheDir = File(DesktopDatabaseDriverFactory.defaultStorageDirectory(), "image_cache").apply {
        mkdirs()
    }

    return ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { imageHttpClient }))
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, percent = 0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.toOkioPath())
                .maxSizeBytes(1500L * 1024L * 1024L) // 1.5 GB persistent disk cache
                .build()
        }
        .crossfade(true)
        .build()
}
