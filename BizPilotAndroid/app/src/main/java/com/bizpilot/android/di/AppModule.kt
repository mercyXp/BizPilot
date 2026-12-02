package com.bizpilot.android.di

import android.content.Context
import androidx.room.Room
import com.bizpilot.android.data.local.BizPilotDatabase
import com.bizpilot.android.data.local.dao.ProductDao
import com.bizpilot.android.data.local.dao.SaleDao
import com.bizpilot.android.data.local.dao.StockDao
import com.bizpilot.android.data.remote.SupabaseProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BizPilotDatabase {
        return Room.databaseBuilder(
            context,
            BizPilotDatabase::class.java,
            "bizpilot.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideProductDao(db: BizPilotDatabase): ProductDao = db.productDao()

    @Provides
    fun provideStockDao(db: BizPilotDatabase): StockDao = db.stockDao()

    @Provides
    fun provideSaleDao(db: BizPilotDatabase): SaleDao = db.saleDao()

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient = SupabaseProvider.client
}
