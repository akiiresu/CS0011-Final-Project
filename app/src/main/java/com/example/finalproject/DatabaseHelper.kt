package com.example.finalproject

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    companion object {
        const val DATABASE_VERSION = 2
        const val DATABASE_NAME = "attendance.db"
        private val SQL_CREATE_ACCOUNTS = "CREATE TABLE " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
            AttendanceContract.AccountEntry._ID + " INTEGER PRIMARY KEY," +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + " TEXT," +
            AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " TEXT)"
        private val SQL_CREATE_SECTIONS = "CREATE TABLE " + AttendanceContract.SectionEntry.TABLE_NAME + " (" +
            AttendanceContract.SectionEntry._ID + " INTEGER PRIMARY KEY," +
            AttendanceContract.SectionEntry.COLUMN_NAME + " TEXT)"
        private val SQL_CREATE_STUDENTS = "CREATE TABLE " + AttendanceContract.StudentEntry.TABLE_NAME + " (" +
            AttendanceContract.StudentEntry._ID + " INTEGER PRIMARY KEY," +
            AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " INTEGER," +
            AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " INTEGER," +
            AttendanceContract.StudentEntry.COLUMN_NAME + " TEXT, UNIQUE (" +
            AttendanceContract.StudentEntry.COLUMN_SECTION_ID + ", " +
            AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " ))"
        private val SQL_CREATE_ATTENDANCE = "CREATE TABLE " + AttendanceContract.AttendanceEntry.TABLE_NAME + " (" +
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " INTEGER," +
            AttendanceContract.AttendanceEntry.COLUMN_DATE + " TEXT," +
            AttendanceContract.AttendanceEntry.COLUMN_STATUS + " INTEGER, PRIMARY KEY (" +
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + ", " +
            AttendanceContract.AttendanceEntry.COLUMN_DATE + "))"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CREATE_ACCOUNTS); db.execSQL(SQL_CREATE_SECTIONS)
        db.execSQL(SQL_CREATE_STUDENTS); db.execSQL(SQL_CREATE_ATTENDANCE)
        db.execSQL("INSERT INTO " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + ", " +
            AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + ") VALUES " +
            "('nbutaslac', 'NJ SOMEROS BUTASLAC'), ('jcueto', 'JANINE MAE CUETO'), " +
            "('jmunsayac', 'JILLIANE MARGARET V. MUNSAYAC'), ('noblan', 'NEO ACHILLES C. OBLAN'), " +
            "('student', 'Demo Student')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("INSERT INTO " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + ", " +
            AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + ") SELECT 'student', 'Demo Student' " +
            "WHERE NOT EXISTS (SELECT 1 FROM " + AttendanceContract.AccountEntry.TABLE_NAME + " WHERE " +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + " = 'student')")
    }

    fun addSection(name: String): Long {
        val values = ContentValues().apply { put(AttendanceContract.SectionEntry.COLUMN_NAME, name) }
        return writableDatabase.insertWithOnConflict(AttendanceContract.SectionEntry.TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun getSections(): List<Section> {
        val result = mutableListOf<Section>()
        val cursor = readableDatabase.query(AttendanceContract.SectionEntry.TABLE_NAME, null, null, null, null, null,
            AttendanceContract.SectionEntry.COLUMN_NAME + " COLLATE NOCASE ASC")
        cursor.use {
            while (it.moveToNext()) result += Section(
                it.getLong(it.getColumnIndexOrThrow(AttendanceContract.SectionEntry._ID)),
                it.getString(it.getColumnIndexOrThrow(AttendanceContract.SectionEntry.COLUMN_NAME)))
        }
        return result
    }

    fun deleteSection(sectionId: Long) {
        val db = writableDatabase; db.beginTransaction()
        try {
            db.execSQL("DELETE FROM " + AttendanceContract.AttendanceEntry.TABLE_NAME + " WHERE " +
                AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " IN (SELECT " +
                AttendanceContract.StudentEntry._ID + " FROM " + AttendanceContract.StudentEntry.TABLE_NAME +
                " WHERE " + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?)", arrayOf(sectionId))
            db.delete(AttendanceContract.StudentEntry.TABLE_NAME, AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?", arrayOf(sectionId.toString()))
            db.delete(AttendanceContract.SectionEntry.TABLE_NAME, AttendanceContract.SectionEntry._ID + " = ?", arrayOf(sectionId.toString()))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun getEnrollableAccounts(sectionId: Long): List<Account> {
        val result = mutableListOf<Account>()
        val query = "SELECT a." + AttendanceContract.AccountEntry._ID + ", a." +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + ", a." +
            AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " FROM " +
            AttendanceContract.AccountEntry.TABLE_NAME + " a LEFT JOIN " +
            AttendanceContract.StudentEntry.TABLE_NAME + " s ON a." +
            AttendanceContract.AccountEntry._ID + " = s." + AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID +
            " AND s." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? WHERE s." +
            AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " IS NULL ORDER BY a." +
            AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " COLLATE NOCASE ASC"
        readableDatabase.rawQuery(query, arrayOf(sectionId.toString())).use {
            while (it.moveToNext()) result += Account(it.getLong(0), it.getString(1), it.getString(2))
        }
        return result
    }

    fun enrollAccounts(sectionId: Long, accountIds: List<Long>) {
        val db = writableDatabase; db.beginTransaction()
        try {
            accountIds.forEach { accountId ->
                db.execSQL("INSERT INTO " + AttendanceContract.StudentEntry.TABLE_NAME + " (" +
                    AttendanceContract.StudentEntry.COLUMN_SECTION_ID + ", " +
                    AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + ", " +
                    AttendanceContract.StudentEntry.COLUMN_NAME + ") SELECT ?, " +
                    AttendanceContract.AccountEntry._ID + ", " + AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME +
                    " FROM " + AttendanceContract.AccountEntry.TABLE_NAME + " WHERE " +
                    AttendanceContract.AccountEntry._ID + " = ?", arrayOf(sectionId, accountId))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun getStudents(sectionId: Long, date: String): List<Student> {
        val result = mutableListOf<Student>()
        val query = "SELECT s." + AttendanceContract.StudentEntry._ID + ", s." +
            AttendanceContract.StudentEntry.COLUMN_NAME + ", IFNULL(a." +
            AttendanceContract.AttendanceEntry.COLUMN_STATUS + ", 0) FROM " +
            AttendanceContract.StudentEntry.TABLE_NAME + " s LEFT JOIN " +
            AttendanceContract.AttendanceEntry.TABLE_NAME + " a ON a." +
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = s." + AttendanceContract.StudentEntry._ID +
            " AND a." + AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ? WHERE s." +
            AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? ORDER BY s." +
            AttendanceContract.StudentEntry.COLUMN_NAME + " COLLATE NOCASE"
        readableDatabase.rawQuery(query, arrayOf(date, sectionId.toString())).use {
            while (it.moveToNext()) result += Student(it.getLong(0), it.getString(1), it.getInt(2))
        }
        return result
    }

    fun setStatus(studentId: Long, date: String, status: Int) {
        val db = writableDatabase
        if (status == 0) db.delete(AttendanceContract.AttendanceEntry.TABLE_NAME,
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ? AND " + AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ?",
            arrayOf(studentId.toString(), date))
        else db.insertWithOnConflict(AttendanceContract.AttendanceEntry.TABLE_NAME, null, ContentValues().apply {
            put(AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID, studentId)
            put(AttendanceContract.AttendanceEntry.COLUMN_DATE, date)
            put(AttendanceContract.AttendanceEntry.COLUMN_STATUS, status)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removeFromRoster(studentId: Long) {
        val db = writableDatabase
        db.delete(AttendanceContract.AttendanceEntry.TABLE_NAME, AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ?", arrayOf(studentId.toString()))
        db.delete(AttendanceContract.StudentEntry.TABLE_NAME, AttendanceContract.StudentEntry._ID + " = ?", arrayOf(studentId.toString()))
    }

    fun markAllPresent(sectionId: Long, date: String) {
        writableDatabase.execSQL("INSERT OR REPLACE INTO " + AttendanceContract.AttendanceEntry.TABLE_NAME + " (" +
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + ", " + AttendanceContract.AttendanceEntry.COLUMN_DATE + ", " +
            AttendanceContract.AttendanceEntry.COLUMN_STATUS + ") SELECT " + AttendanceContract.StudentEntry._ID +
            ", ?, 1 FROM " + AttendanceContract.StudentEntry.TABLE_NAME + " WHERE " +
            AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?", arrayOf(date, sectionId))
    }

    fun getEnrolledSections(username: String): List<Section> {
        val result = mutableListOf<Section>()
        val query = "SELECT DISTINCT sec." + AttendanceContract.SectionEntry._ID + ", sec." +
            AttendanceContract.SectionEntry.COLUMN_NAME + " FROM " + AttendanceContract.SectionEntry.TABLE_NAME + " sec JOIN " +
            AttendanceContract.StudentEntry.TABLE_NAME + " stu ON stu." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID +
            " = sec." + AttendanceContract.SectionEntry._ID + " JOIN " + AttendanceContract.AccountEntry.TABLE_NAME +
            " a ON a." + AttendanceContract.AccountEntry._ID + " = stu." + AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID +
            " WHERE a." + AttendanceContract.AccountEntry.COLUMN_USERNAME + " = ? ORDER BY sec." +
            AttendanceContract.SectionEntry.COLUMN_NAME + " COLLATE NOCASE"
        readableDatabase.rawQuery(query, arrayOf(username)).use {
            while (it.moveToNext()) result += Section(it.getLong(0), it.getString(1))
        }
        return result
    }

    fun getStudentId(sectionId: Long, username: String): Long {
        val query = "SELECT stu." + AttendanceContract.StudentEntry._ID + " FROM " +
            AttendanceContract.StudentEntry.TABLE_NAME + " stu JOIN " + AttendanceContract.AccountEntry.TABLE_NAME +
            " a ON a." + AttendanceContract.AccountEntry._ID + " = stu." + AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID +
            " WHERE stu." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? AND a." +
            AttendanceContract.AccountEntry.COLUMN_USERNAME + " = ? LIMIT 1"
        readableDatabase.rawQuery(query, arrayOf(sectionId.toString(), username)).use {
            return if (it.moveToFirst()) it.getLong(0) else -1
        }
    }

    fun getStatus(studentId: Long, date: String): Int {
        readableDatabase.query(AttendanceContract.AttendanceEntry.TABLE_NAME,
            arrayOf(AttendanceContract.AttendanceEntry.COLUMN_STATUS),
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ? AND " + AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ?",
            arrayOf(studentId.toString(), date), null, null, null).use {
            return if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    fun getStatusCounts(studentId: Long): IntArray {
        val counts = IntArray(4)
        readableDatabase.query(AttendanceContract.AttendanceEntry.TABLE_NAME,
            arrayOf(AttendanceContract.AttendanceEntry.COLUMN_STATUS, "COUNT(*)"),
            AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ?", arrayOf(studentId.toString()),
            AttendanceContract.AttendanceEntry.COLUMN_STATUS, null, null).use {
            while (it.moveToNext()) {
                val status = it.getInt(0)
                if (status in 1..3) counts[status] = it.getInt(1)
            }
        }
        return counts
    }
}
