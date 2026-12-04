package com.example.finalproject;

import android.provider.BaseColumns;

public class AttendanceContract {

    private AttendanceContract() {}

    public static class AccountEntry implements BaseColumns {
        public static final String TABLE_NAME = "accounts";
        public static final String COLUMN_USERNAME = "username";
        public static final String COLUMN_DISPLAY_NAME = "display_name";
    }

    public static class SectionEntry implements BaseColumns {
        public static final String TABLE_NAME = "sections";
        public static final String COLUMN_NAME = "name";
    }

    public static class StudentEntry implements BaseColumns {
        public static final String TABLE_NAME = "students";
        public static final String COLUMN_SECTION_ID = "section_id";
        public static final String COLUMN_ACCOUNT_ID = "account_id";
        public static final String COLUMN_NAME = "name";
    }

    public static class AttendanceEntry implements BaseColumns {
        public static final String TABLE_NAME = "attendance";
        public static final String COLUMN_STUDENT_ID = "student_id";
        public static final String COLUMN_DATE = "date";
        public static final String COLUMN_STATUS = "status";
    }
}
