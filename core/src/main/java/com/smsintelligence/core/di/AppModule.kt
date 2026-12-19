package com.smsintelligence.core.di

import android.content.Context
import androidx.room.Room
import com.smsintelligence.core.database.SmsDatabase
import com.smsintelligence.core.database.dao.*
import com.smsintelligence.core.database.migration.DatabaseMigrations
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import com.smsintelligence.core.data.repository.MessageRepository
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine
import com.smsintelligence.core.engine.extractor.EntityExtractor
import com.smsintelligence.core.engine.privacy.PrivacyEngine
import com.smsintelligence.core.engine.sender.SenderIdentificationEngine
import com.smsintelligence.core.engine.SmsProcessor
import com.smsintelligence.core.export.ExportEngine
import com.smsintelligence.core.sync.SyncApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SmsDatabase {
        return Room.databaseBuilder(
            context,
            SmsDatabase::class.java,
            SmsDatabase.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.getAllMigrations())
            .build()
    }

    @Provides
    fun provideSmsMessageDao(database: SmsDatabase): SmsMessageDao {
        return database.smsMessageDao()
    }

    @Provides
    fun provideSmsSenderDao(database: SmsDatabase): SmsSenderDao {
        return database.smsSenderDao()
    }

    @Provides
    fun provideExtractedUrlDao(database: SmsDatabase): ExtractedUrlDao {
        return database.extractedUrlDao()
    }

    @Provides
    fun provideSenderOrgMappingDao(database: SmsDatabase): SenderOrganizationMappingDao {
        return database.senderOrganizationMappingDao()
    }

    @Provides
    fun provideMessageCategoryDao(database: SmsDatabase): MessageCategoryDao {
        return database.messageCategoryDao()
    }

    @Provides
    fun provideCollectionStatisticsDao(database: SmsDatabase): CollectionStatisticsDao {
        return database.collectionStatisticsDao()
    }

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): PreferencesDataStore {
        return PreferencesDataStore(context)
    }

    @Provides
    @Singleton
    fun provideSenderIdentificationEngine(): SenderIdentificationEngine {
        return SenderIdentificationEngine()
    }

    @Provides
    @Singleton
    fun provideMessageClassificationEngine(): MessageClassificationEngine {
        return MessageClassificationEngine()
    }

    @Provides
    @Singleton
    fun provideEntityExtractor(): EntityExtractor {
        return EntityExtractor()
    }

    @Provides
    @Singleton
    fun providePrivacyEngine(): PrivacyEngine {
        return PrivacyEngine()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("http://localhost:8080/") // Placeholder - configured at runtime
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideSyncApiService(retrofit: Retrofit): SyncApiService {
        return retrofit.create(SyncApiService::class.java)
    }
}