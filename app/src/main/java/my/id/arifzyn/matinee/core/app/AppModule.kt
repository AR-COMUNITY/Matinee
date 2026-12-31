package my.id.arifzyn.matinee.core.app

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import my.id.arifzyn.matinee.BuildConfig

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideAppInfo(): AppInfo = AppInfo(versionName = BuildConfig.VERSION_NAME)
}
