package my.id.arifzyn.matinee.download.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import my.id.arifzyn.matinee.core.playback.OfflineVideos

@Module
@InstallIn(SingletonComponent::class)
interface DownloadModule {

    @Binds
    fun offlineVideos(repository: DownloadRepository): OfflineVideos
}
