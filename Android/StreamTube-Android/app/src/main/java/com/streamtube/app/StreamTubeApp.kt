package com.streamtube.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.allowRgb565
import com.streamtube.app.data.net.Http
import com.streamtube.app.data.net.NewPipeDownloader
import org.schabi.newpipe.extractor.NewPipe

class StreamTubeApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Http.init(this)
        NewPipe.init(NewPipeDownloader())
        container = AppContainer(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { Http.client }))
        }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.1).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("images")).maxSizeBytes(100L * 1024 * 1024).build() }
        // Half the memory of a normal picture; thumbnails have no transparency.
        .allowRgb565(true)
        .build()
}
