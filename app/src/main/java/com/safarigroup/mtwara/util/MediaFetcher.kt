package com.safarigroup.mtwara.util

import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import com.safarigroup.mtwara.data.repo.MediaRepository
import okio.Path.Companion.toOkioPath


class MediaFetcher(private val uri: Uri, private val media: MediaRepository, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val file = media.file(uri.toString())
        return SourceResult(
            source = ImageSource(file.toOkioPath()),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val media: () -> MediaRepository) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (data.scheme == MediaRepository.SCHEME) MediaFetcher(data, media(), options) else null
    }
}
