package com.inventra.android.di

import android.content.Context
import androidx.room.Room
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.dao.*
import com.inventra.android.data.remote.SupabaseProvider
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
    fun provideDatabase(@ApplicationContext context: Context): InventraDatabase {
        return Room.databaseBuilder(
            context,
            InventraDatabase::class.java,
            "inventra.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides fun provideStoreDao(db: InventraDatabase): StoreDao = db.storeDao()
    @Provides fun provideProductDao(db: InventraDatabase): ProductDao = db.productDao()
    @Provides fun provideStockDao(db: InventraDatabase): StockDao = db.stockDao()
    @Provides fun provideSaleDao(db: InventraDatabase): SaleDao = db.saleDao()
    @Provides fun provideCustomerDao(db: InventraDatabase): CustomerDao = db.customerDao()
    @Provides fun provideShiftDao(db: InventraDatabase): ShiftDao = db.shiftDao()
    @Provides fun providePurchasingDao(db: InventraDatabase): PurchasingDao = db.purchasingDao()
    @Provides fun provideFinanceDao(db: InventraDatabase): FinanceDao = db.financeDao()
    @Provides fun provideEmployeeDao(db: InventraDatabase): EmployeeDao = db.employeeDao()
    @Provides fun provideAiDao(db: InventraDatabase): AiDao = db.aiDao()

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient = SupabaseProvider.client
}
