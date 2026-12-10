package com.otterbau.wartmal.di

import android.content.Context
import androidx.room.Room
import com.otterbau.wartmal.data.RoomMachineRepository
import com.otterbau.wartmal.data.local.MachineDao
import com.otterbau.wartmal.data.local.WartMalDatabase
import com.otterbau.wartmal.domain.MachineRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WartMalDatabase =
        Room.databaseBuilder(context, WartMalDatabase::class.java, "wartmal.db").build()

    @Provides
    fun provideMachineDao(database: WartMalDatabase): MachineDao = database.machineDao()

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMachineRepository(
        implementation: RoomMachineRepository
    ): MachineRepository
}
