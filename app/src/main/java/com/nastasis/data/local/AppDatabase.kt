package com.nastasis.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nastasis.data.local.converter.DateConverters
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.MasterScheduleDao
import com.nastasis.data.local.dao.MasterScheduleExceptionDao
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.dao.RequestToBookDao
import com.nastasis.data.local.dao.ScheduleDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity
import com.nastasis.data.local.entity.MasterScheduleEntity
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.data.local.entity.RequestToBookEntity
import com.nastasis.data.local.entity.ScheduleEntity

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
    version = 1,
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
