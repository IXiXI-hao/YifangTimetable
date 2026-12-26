package com.yifang.timetable.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object AppDatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reminder_tasks` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `targetWeek` INTEGER NOT NULL,
                    `targetWeekday` INTEGER NOT NULL,
                    `offsetDays` INTEGER NOT NULL,
                    `remindTime` TEXT NOT NULL,
                    `enabled` INTEGER NOT NULL,
                    `courseId` INTEGER,
                    FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reminder_tasks_courseId` ON `reminder_tasks` (`courseId`)",
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `course_reminders` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `courseId` INTEGER NOT NULL,
                    `offsetMinutes` INTEGER NOT NULL,
                    `enabled` INTEGER NOT NULL,
                    FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_course_reminders_courseId` ON `course_reminders` (`courseId`)",
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `courses` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0",
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `semesters` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0",
            )
            db.execSQL(
                "ALTER TABLE `semesters` ADD COLUMN `archivedAtEpochDay` INTEGER",
            )
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `homework_notes` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `courseId` INTEGER,
                    `courseName` TEXT NOT NULL,
                    `noteDateEpochDay` INTEGER NOT NULL,
                    `content` TEXT,
                    `imagePaths` TEXT,
                    `remindAtEpochMillis` INTEGER,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_homework_notes_courseId` ON `homework_notes` (`courseId`)",
            )
        }
    }
}