package com.example.finalproject;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    public DatabaseHelper(Context context) {
        super(context, "attendance.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE students (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL)");
        db.execSQL("CREATE TABLE attendance (student_id INTEGER, date TEXT, status INTEGER, "
                + "PRIMARY KEY (student_id, date))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS attendance");
        db.execSQL("DROP TABLE IF EXISTS students");
        onCreate(db);
    }

    public void addStudent(String name) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        getWritableDatabase().insert("students", null, cv);
    }

    public void deleteStudent(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("attendance", "student_id = ?", new String[]{String.valueOf(id)});
        db.delete("students", "id = ?", new String[]{String.valueOf(id)});
    }

    public List<Student> getStudents(String date) {
        List<Student> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.id, s.name, IFNULL(a.status, 0) FROM students s "
                        + "LEFT JOIN attendance a ON a.student_id = s.id AND a.date = ? "
                        + "ORDER BY s.name COLLATE NOCASE",
                new String[]{date});
        while (c.moveToNext()) {
            list.add(new Student(c.getLong(0), c.getString(1), c.getInt(2)));
        }
        c.close();
        return list;
    }

    public void setStatus(long studentId, String date, int status) {
        SQLiteDatabase db = getWritableDatabase();
        if (status == 0) {
            db.delete("attendance", "student_id = ? AND date = ?",
                    new String[]{String.valueOf(studentId), date});
        } else {
            ContentValues cv = new ContentValues();
            cv.put("student_id", studentId);
            cv.put("date", date);
            cv.put("status", status);
            db.insertWithOnConflict("attendance", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public void markAllPresent(String date) {
        getWritableDatabase().execSQL(
                "INSERT OR REPLACE INTO attendance (student_id, date, status) "
                        + "SELECT id, ?, 1 FROM students",
                new Object[]{date});
    }
}