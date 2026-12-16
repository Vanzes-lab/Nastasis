package com.nastasis.data.local.di

import android.content.Context
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.nastasis.data.local.AppDatabase
import com.nastasis.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.sqlcipher.database.SupportFactory
import java.io.File
import java.security.SecureRandom
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val SECURE_PREFS_NAME = "secure_db_prefs"
    private const val PASSPHRASE_KEY = "db_passphrase_key"
    private const val DATABASE_NAME = "nastasis_encrypted.db"

    private fun getOrCreatePassphrase(context: Context): ByteArray {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val sharedPreferences = EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        var passphraseString = sharedPreferences.getString(PASSPHRASE_KEY, null)
        if (passphraseString == null) {
            val randomBytes = ByteArray(32)
            SecureRandom().nextBytes(randomBytes)
            passphraseString = randomBytes.joinToString("") { "%02x".format(it) }
            sharedPreferences.edit().putString(PASSPHRASE_KEY, passphraseString).apply()
        }
        return passphraseString.toByteArray(Charsets.UTF_8)
    }

    private fun openOrRecreateDatabase(context: Context, passphrase: ByteArray): AppDatabase {
        fun buildDatabase(): AppDatabase {
            val factory = SupportFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration()
                .build()
        }

        return try {
            val db = buildDatabase()
            // Форсируем открытие базы данных для немедленной проверки ключа SQLCipher
            db.openHelper.writableDatabase
            db
        } catch (e: Exception) {
            val msg = e.message ?: ""
            if (e is SQLiteException || msg.contains("file is not a database", ignoreCase = true) || msg.contains("not a database", ignoreCase = true)) {
                Log.w("DatabaseModule", "SQLCipher passphrase mismatch or corrupt database file. Deleting and recreating...", e)
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                listOf(
                    dbFile,
                    File("${dbFile.absolutePath}-shm"),
                    File("${dbFile.absolutePath}-wal")
                ).forEach { file ->
                    if (file.exists()) {
                        file.delete()
                    }
                }
                buildDatabase()
            } else {
                throw e
            }
        }
    }

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        val passphrase = getOrCreatePassphrase(context)
        return openOrRecreateDatabase(context, passphrase)
    }

    @Provides
    fun provideMasterDao(db: AppDatabase): MasterDao = db.masterDao()

    @Provides
    fun provideClientDao(db: AppDatabase): ClientDao = db.clientDao()

    @Provides
    fun provideProcedureDao(db: AppDatabase): ProcedureDao = db.procedureDao()

    @Provides
    fun provideMasterScheduleDao(db: AppDatabase): MasterScheduleDao = db.masterScheduleDao()

    @Provides
    fun provideMasterScheduleExceptionDao(db: AppDatabase): MasterScheduleExceptionDao = db.masterScheduleExceptionDao()

    @Provides
    fun provideScheduleDao(db: AppDatabase): ScheduleDao = db.scheduleDao()

    @Provides
    fun provideRequestToBookDao(db: AppDatabase): RequestToBookDao = db.requestToBookDao()
}
