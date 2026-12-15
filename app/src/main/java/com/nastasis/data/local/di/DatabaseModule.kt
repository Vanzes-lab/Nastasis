package com.nastasis.data.local.di

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.nastasis.data.local.AppDatabase
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.MasterScheduleDao
import com.nastasis.data.local.dao.MasterScheduleExceptionDao
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.dao.RequestToBookDao
import com.nastasis.data.local.dao.ScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
//import net.sqlcipher.database.SupportOpenHelperFactory
import net.sqlcipher.database.SupportFactory
import java.security.SecureRandom
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "nastasis_encrypted.db"
    private const val SECURE_PREFS_NAME = "db_encryption_prefs"
    private const val PASSPHRASE_KEY = "sqlcipher_passphrase"

    /**
     * Безопасно генерирует при первом запуске 256-битный (32 байта) криптографический случайный ключ
     * и сохраняет его в EncryptedSharedPreferences (с использованием Android Keystore MasterKey).
     */
    private fun getOrCreatePassphrase(context: Context): ByteArray {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val encryptedPrefs = EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        var passphraseBase64 = encryptedPrefs.getString(PASSPHRASE_KEY, null)
        if (passphraseBase64 == null) {
            val randomBytes = ByteArray(32)
            SecureRandom().nextBytes(randomBytes)
            passphraseBase64 = Base64.encodeToString(randomBytes, Base64.NO_WRAP)
            encryptedPrefs.edit().putString(PASSPHRASE_KEY, passphraseBase64).apply()
        }

        return Base64.decode(passphraseBase64, Base64.NO_WRAP)
    }

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        val passphrase = getOrCreatePassphrase(context)
        //val factory = SupportOpenHelperFactory(passphrase)
        val factory = SupportFactory(passphrase)

        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DATABASE_NAME
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration()
            .build()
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
