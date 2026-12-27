package com.safarigroup.mtwara

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.safarigroup.mtwara.util.MediaFetcher
import okhttp3.OkHttpClient

class SafariApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        if (BuildConfig.USE_FIREBASE_EMULATOR) {
            
            FirebaseAuth.getInstance().useEmulator(EMULATOR_HOST, 9099)
            FirebaseFirestore.getInstance().useEmulator(EMULATOR_HOST, 8080)
        }
        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    
                    chain.proceed(
                        chain.request().newBuilder()
                            .header("User-Agent", "SafariGroupMtwara/1.0 (Android)")
                            .build()
                    )
                }
                .build()
        }
        .components { add(MediaFetcher.Factory { container.mediaRepository }) }
        .crossfade(true)
        .build()

    companion object {
        const val EMULATOR_HOST = "10.0.2.2"
    }
}
