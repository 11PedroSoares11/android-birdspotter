package com.example.cmu_8230289_8230125_8230178.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.cmu_8230289_8230125_8230178.data.local.dao.BirdDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.ObservationDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.UserDao

import com.example.cmu_8230289_8230125_8230178.data.local.entity.BirdEntity
import com.example.cmu_8230289_8230125_8230178.data.local.entity.ObservationEntity
import com.example.cmu_8230289_8230125_8230178.data.local.entity.UserEntity

@Database(
    entities = [
        BirdEntity::class,
        ObservationEntity::class,
        UserEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun birdDao(): BirdDao

    abstract fun observationDao(): ObservationDao

    abstract fun userDao(): UserDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE observations " +
                            "ADD COLUMN location TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "UPDATE observations " +
                            "SET location = comments, comments = '' " +
                            "WHERE comments IS NOT NULL AND comments != ''"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE users " +
                            "ADD COLUMN language TEXT NOT NULL DEFAULT 'pt'"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE users " +
                            "ADD COLUMN languageChoice TEXT NOT NULL DEFAULT 'pt'"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bird_spotter_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()

                INSTANCE = instance

                instance
            }
        }
    }
}