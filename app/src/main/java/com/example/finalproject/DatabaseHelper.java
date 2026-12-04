package com.example.finalproject;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final int DATABASE_VERSION = 2;
    public static final String DATABASE_NAME = "attendance.db";

    private static final String SQL_CREATE_ACCOUNTS =
            "CREATE TABLE " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
                    AttendanceContract.AccountEntry._ID + " INTEGER PRIMARY KEY," +
                    AttendanceContract.AccountEntry.COLUMN_USERNAME + " TEXT," +
                    AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " TEXT)";

    private static final String SQL_CREATE_SECTIONS =
            "CREATE TABLE " + AttendanceContract.SectionEntry.TABLE_NAME + " (" +
                    AttendanceContract.SectionEntry._ID + " INTEGER PRIMARY KEY," +
                    AttendanceContract.SectionEntry.COLUMN_NAME + " TEXT)";

    private static final String SQL_CREATE_STUDENTS =
            "CREATE TABLE " + AttendanceContract.StudentEntry.TABLE_NAME + " (" +
                    AttendanceContract.StudentEntry._ID + " INTEGER PRIMARY KEY," +
                    AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " INTEGER," +
                    AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " INTEGER," +
                    AttendanceContract.StudentEntry.COLUMN_NAME + " TEXT, " + "UNIQUE (" +
                    AttendanceContract.StudentEntry.COLUMN_SECTION_ID + ", " +
                    AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " ))";

    private static final String SQL_CREATE_ATTENDANCE =
            "CREATE TABLE " + AttendanceContract.AttendanceEntry.TABLE_NAME + " (" +
                    AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " INTEGER," +
                    AttendanceContract.AttendanceEntry.COLUMN_DATE + " TEXT," +
                    AttendanceContract.AttendanceEntry.COLUMN_STATUS + " INTEGER, " +
                    "PRIMARY KEY (" + AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + ", " +
                    AttendanceContract.AttendanceEntry.COLUMN_DATE + "))";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ACCOUNTS);
        db.execSQL(SQL_CREATE_SECTIONS);
        db.execSQL(SQL_CREATE_STUDENTS);
        db.execSQL(SQL_CREATE_ATTENDANCE);

        // SEED DATA FOR TESTING
        db.execSQL("INSERT INTO " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
                AttendanceContract.AccountEntry.COLUMN_USERNAME + ", " +
                AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + ") VALUES " +
                "('nbutaslac', 'NJ SOMEROS BUTASLAC'), " +
                "('jcueto', 'JANINE MAE CUETO'), " +
                "('jmunsayac', 'JILLIANE MARGARET V. MUNSAYAC'), " +
                "('noblan', 'NEO ACHILLES C. OBLAN'), " +
                "('student', 'Demo Student')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("INSERT INTO " + AttendanceContract.AccountEntry.TABLE_NAME + " (" +
                    AttendanceContract.AccountEntry.COLUMN_USERNAME + ", " +
                    AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + ") " +
                    "SELECT 'student', 'Demo Student' WHERE NOT EXISTS (SELECT 1 FROM " +
                    AttendanceContract.AccountEntry.TABLE_NAME + " WHERE " +
                    AttendanceContract.AccountEntry.COLUMN_USERNAME + " = 'student')");
        }
    }

    // SECTION

    public long addSection(String name) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(AttendanceContract.SectionEntry.COLUMN_NAME, name);
        return db.insertWithOnConflict(AttendanceContract.SectionEntry.TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<Section> getSections() {
        List<Section> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                AttendanceContract.SectionEntry.TABLE_NAME,
                null,
                null, null, null, null,
                AttendanceContract.SectionEntry.COLUMN_NAME + " COLLATE NOCASE ASC");

        while (cursor.moveToNext()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(AttendanceContract.SectionEntry._ID));
            String name = cursor.getString(cursor.getColumnIndexOrThrow(AttendanceContract.SectionEntry.COLUMN_NAME));
            list.add(new Section(id, name));
        }
        cursor.close();
        return list;
    }

    public void deleteSection(long sectionId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Delete attendance for all students in this section
            db.execSQL("DELETE FROM " + AttendanceContract.AttendanceEntry.TABLE_NAME +
                            " WHERE " + AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID +
                            " IN (SELECT " + AttendanceContract.StudentEntry._ID +
                            " FROM " + AttendanceContract.StudentEntry.TABLE_NAME +
                            " WHERE " + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?)",
                    new Object[]{sectionId});

            // Delete the roster rows
            db.delete(AttendanceContract.StudentEntry.TABLE_NAME,
                    AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?",
                    new String[]{String.valueOf(sectionId)});

            // Delete the section itself
            db.delete(AttendanceContract.SectionEntry.TABLE_NAME,
                    AttendanceContract.SectionEntry._ID + " = ?",
                    new String[]{String.valueOf(sectionId)});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ENROLLMENT

    public List<Account> getEnrollableAccounts(long sectionId) {
        List<Account> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String query = "SELECT a." + AttendanceContract.AccountEntry._ID + ", a." +
                AttendanceContract.AccountEntry.COLUMN_USERNAME + ", a." +
                AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " FROM " +
                AttendanceContract.AccountEntry.TABLE_NAME + " a LEFT JOIN " +
                AttendanceContract.StudentEntry.TABLE_NAME + " s ON a." +
                AttendanceContract.AccountEntry._ID + " = s." +
                AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID +
                " AND s." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? " +
                " WHERE s." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " IS NULL " +
                " ORDER BY a." + AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " COLLATE NOCASE ASC";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(sectionId)});

        while (cursor.moveToNext()) {
            list.add(new Account(cursor.getLong(0), cursor.getString(1), cursor.getString(2)));
        }

        cursor.close();
        return list;
    }

    public void enrollAccounts(long sectionId, List<Long> accountIds) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (long accountId : accountIds) {
                db.execSQL(
                        "INSERT INTO " + AttendanceContract.StudentEntry.TABLE_NAME + " (" +
                                AttendanceContract.StudentEntry.COLUMN_SECTION_ID + ", " +
                                AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + ", " +
                                AttendanceContract.StudentEntry.COLUMN_NAME + ") " +
                                "SELECT ?, " + AttendanceContract.AccountEntry._ID + ", " +
                                AttendanceContract.AccountEntry.COLUMN_DISPLAY_NAME + " FROM " +
                                AttendanceContract.AccountEntry.TABLE_NAME + " WHERE " +
                                AttendanceContract.AccountEntry._ID + " = ?",
                        new Object[]{sectionId, accountId});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ATTENDANCE

    public List<Student> getStudents(long sectionId, String date) {
        List<Student> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String query = "SELECT s." + AttendanceContract.StudentEntry._ID + ", " +
                "s." + AttendanceContract.StudentEntry.COLUMN_NAME + ", " +
                "IFNULL(a." + AttendanceContract.AttendanceEntry.COLUMN_STATUS + ", 0) " +
                "FROM " + AttendanceContract.StudentEntry.TABLE_NAME + " s " +
                "LEFT JOIN " + AttendanceContract.AttendanceEntry.TABLE_NAME + " a " +
                "ON a." + AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = s." + AttendanceContract.StudentEntry._ID +
                " AND a." + AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ? " +
                "WHERE s." + AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? " +
                "ORDER BY s." + AttendanceContract.StudentEntry.COLUMN_NAME + " COLLATE NOCASE";

        Cursor cursor = db.rawQuery(query, new String[]{date, String.valueOf(sectionId)});

        while (cursor.moveToNext()) {
            list.add(new Student(cursor.getLong(0), cursor.getString(1), cursor.getInt(2)));
        }
        cursor.close();
        return list;
    }

    public void setStatus(long studentId, String date, int status) {
        SQLiteDatabase db = getWritableDatabase();

        if (status == 0) {
            String selection = AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ? AND " +
                    AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ?";
            db.delete(AttendanceContract.AttendanceEntry.TABLE_NAME, selection,
                    new String[]{String.valueOf(studentId), date});
        } else {
            ContentValues values = new ContentValues();
            values.put(AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID, studentId);
            values.put(AttendanceContract.AttendanceEntry.COLUMN_DATE, date);
            values.put(AttendanceContract.AttendanceEntry.COLUMN_STATUS, status);
            db.insertWithOnConflict(AttendanceContract.AttendanceEntry.TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public void removeFromRoster(long studentId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(AttendanceContract.AttendanceEntry.TABLE_NAME,
                AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ?",
                new String[]{String.valueOf(studentId)});
        db.delete(AttendanceContract.StudentEntry.TABLE_NAME,
                AttendanceContract.StudentEntry._ID + " = ?",
                new String[]{String.valueOf(studentId)});
    }

    public void markAllPresent(long sectionId, String date) {
        getWritableDatabase().execSQL(
                "INSERT OR REPLACE INTO " + AttendanceContract.AttendanceEntry.TABLE_NAME + " (" +
                        AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + ", " +
                        AttendanceContract.AttendanceEntry.COLUMN_DATE + ", " +
                        AttendanceContract.AttendanceEntry.COLUMN_STATUS + ") " +
                        "SELECT " + AttendanceContract.StudentEntry._ID + ", ?, 1 FROM " +
                        AttendanceContract.StudentEntry.TABLE_NAME + " WHERE " +
                        AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ?",
                new Object[]{date, sectionId});
    }

    public List<Section> getEnrolledSections(String username) {
        List<Section> result = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT DISTINCT sec." + AttendanceContract.SectionEntry._ID + ", sec." +
                        AttendanceContract.SectionEntry.COLUMN_NAME + " FROM " +
                        AttendanceContract.SectionEntry.TABLE_NAME + " sec JOIN " +
                        AttendanceContract.StudentEntry.TABLE_NAME + " stu ON stu." +
                        AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = sec." +
                        AttendanceContract.SectionEntry._ID + " JOIN " +
                        AttendanceContract.AccountEntry.TABLE_NAME + " a ON a." +
                        AttendanceContract.AccountEntry._ID + " = stu." +
                        AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " WHERE a." +
                        AttendanceContract.AccountEntry.COLUMN_USERNAME + " = ? ORDER BY sec." +
                        AttendanceContract.SectionEntry.COLUMN_NAME + " COLLATE NOCASE", new String[]{username});
        while (cursor.moveToNext()) result.add(new Section(cursor.getLong(0), cursor.getString(1)));
        cursor.close();
        return result;
    }

    public long getStudentId(long sectionId, String username) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT stu." + AttendanceContract.StudentEntry._ID + " FROM " +
                        AttendanceContract.StudentEntry.TABLE_NAME + " stu JOIN " +
                        AttendanceContract.AccountEntry.TABLE_NAME + " a ON a." +
                        AttendanceContract.AccountEntry._ID + " = stu." +
                        AttendanceContract.StudentEntry.COLUMN_ACCOUNT_ID + " WHERE stu." +
                        AttendanceContract.StudentEntry.COLUMN_SECTION_ID + " = ? AND a." +
                        AttendanceContract.AccountEntry.COLUMN_USERNAME + " = ? LIMIT 1",
                new String[]{String.valueOf(sectionId), username});
        long id = cursor.moveToFirst() ? cursor.getLong(0) : -1;
        cursor.close();
        return id;
    }

    public int getStatus(long studentId, String date) {
        Cursor cursor = getReadableDatabase().query(AttendanceContract.AttendanceEntry.TABLE_NAME,
                new String[]{AttendanceContract.AttendanceEntry.COLUMN_STATUS},
                AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ? AND " +
                        AttendanceContract.AttendanceEntry.COLUMN_DATE + " = ?",
                new String[]{String.valueOf(studentId), date}, null, null, null);
        int status = cursor.moveToFirst() ? cursor.getInt(0) : 0;
        cursor.close();
        return status;
    }

    public int[] getStatusCounts(long studentId) {
        int[] counts = new int[4];
        Cursor cursor = getReadableDatabase().query(AttendanceContract.AttendanceEntry.TABLE_NAME,
                new String[]{AttendanceContract.AttendanceEntry.COLUMN_STATUS, "COUNT(*)"},
                AttendanceContract.AttendanceEntry.COLUMN_STUDENT_ID + " = ?",
                new String[]{String.valueOf(studentId)},
                AttendanceContract.AttendanceEntry.COLUMN_STATUS, null, null);
        while (cursor.moveToNext()) {
            int status = cursor.getInt(0);
            if (status >= 1 && status <= 3) counts[status] = cursor.getInt(1);
        }
        cursor.close();
        return counts;
    }
}
