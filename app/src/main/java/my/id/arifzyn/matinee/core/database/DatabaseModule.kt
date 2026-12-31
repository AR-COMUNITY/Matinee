package my.id.arifzyn.matinee.core.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import my.id.arifzyn.matinee.history.data.HistoryDao
import my.id.arifzyn.matinee.library.data.FavoriteDao
import my.id.arifzyn.matinee.online.data.SavedLinkDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MatineeDatabase =
        Room.databaseBuilder<MatineeDatabase>(context, "matinee.db")
            .setDriver(AndroidSQLiteDriver())
            .build()

    @Provides
    fun provideSavedLinks(database: MatineeDatabase): SavedLinkDao = database.savedLinks()

    @Provides
    fun provideHistory(database: MatineeDatabase): HistoryDao = database.history()

    @Provides
    fun provideFavorites(database: MatineeDatabase): FavoriteDao = database.favorites()
}
