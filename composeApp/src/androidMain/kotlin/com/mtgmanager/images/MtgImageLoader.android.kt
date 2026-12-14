package com.mtgmanager.images

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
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

    return ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { imageHttpClient }))
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, percent = 0.15)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(context.cacheDir, "card_images").toOkioPath())
                .maxSizeBytes(250L * 1024L * 1024L) // 250 MB persistent disk cache on Android
                .build()
        }
        .crossfade(true)
        .build()
}
