package com.nastasis.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nastasis.data.local.converter.DateConverters
import com.nastasis.data.local.dao.*
import com.nastasis.data.local.entity.*

@Database(
    entities = [
        MasterEntity::class,
        ClientEntity::class,
        ProcedureEntity::class,
        MasterScheduleEntity::class,
        MasterScheduleExceptionEntity::class,
        ScheduleEntity::class,
        RequestToBookEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(DateConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun masterDao(): MasterDao
    abstract fun clientDao(): ClientDao
    abstract fun procedureDao(): ProcedureDao
    abstract fun masterScheduleDao(): MasterScheduleDao
    abstract fun masterScheduleExceptionDao(): MasterScheduleExceptionDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun requestToBookDao(): RequestToBookDao
}
