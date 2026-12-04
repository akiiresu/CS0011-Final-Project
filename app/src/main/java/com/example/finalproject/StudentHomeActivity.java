package com.example.finalproject;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

public class StudentHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AuthSession.isLoggedIn(this) || !AuthSession.getRole(this).equals("student")) {
            AuthSession.logOut(this);
            return;
        }

        setContentView(R.layout.activity_student_home);

        MaterialToolbar toolbar = findViewById(R.id.studentToolbar);
        toolbar.setNavigationOnClickListener(v -> AuthSession.logOut(this));
        findViewById(R.id.btnStudentLogout).setOnClickListener(v -> AuthSession.logOut(this));
    }
}
