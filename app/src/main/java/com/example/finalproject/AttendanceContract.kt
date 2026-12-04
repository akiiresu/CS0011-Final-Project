package com.example.finalproject

import android.provider.BaseColumns

object AttendanceContract {
    object AccountEntry : BaseColumns {
        const val _ID = BaseColumns._ID
        const val TABLE_NAME = "accounts"
        const val COLUMN_USERNAME = "username"
        const val COLUMN_DISPLAY_NAME = "display_name"
    }
    object SectionEntry : BaseColumns {
        const val _ID = BaseColumns._ID
        const val TABLE_NAME = "sections"
        const val COLUMN_NAME = "name"
    }
    object StudentEntry : BaseColumns {
        const val _ID = BaseColumns._ID
        const val TABLE_NAME = "students"
        const val COLUMN_SECTION_ID = "section_id"
        const val COLUMN_ACCOUNT_ID = "account_id"
        const val COLUMN_NAME = "name"
    }
    object AttendanceEntry : BaseColumns {
        const val _ID = BaseColumns._ID
        const val TABLE_NAME = "attendance"
        const val COLUMN_STUDENT_ID = "student_id"
        const val COLUMN_DATE = "date"
        const val COLUMN_STATUS = "status"
    }
}
