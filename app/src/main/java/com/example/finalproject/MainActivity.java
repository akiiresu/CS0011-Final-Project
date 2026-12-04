package com.example.finalproject;

import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;



public class MainActivity extends AppCompatActivity implements StudentAdapter.Listener {

    private DatabaseHelper db;
    private StudentAdapter adapter;
    private final Calendar cal = Calendar.getInstance();
    private final SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat displayFmt = new SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault());

    private TextView tvDate, tvPresent, tvLate, tvAbsent;
    private CalendarView calendarView;
    private View emptyState, summaryRow, fab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AuthSession.isLoggedIn(this) || !AuthSession.getRole(this).equals("teacher")) {
            AuthSession.logOut(this);
            return;
        }

        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);

        setSupportActionBar((MaterialToolbar) findViewById(R.id.toolbar));

        tvDate = findViewById(R.id.tvDate);
        tvPresent = findViewById(R.id.tvPresent);
        tvLate = findViewById(R.id.tvLate);
        tvAbsent = findViewById(R.id.tvAbsent);
        calendarView = findViewById(R.id.calendarView);
        emptyState = findViewById(R.id.emptyState);
        summaryRow = findViewById(R.id.summaryRow);
        fab = findViewById(R.id.fabEnroll);

        RecyclerView recycler = findViewById(R.id.recycler);
        adapter = new StudentAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        // For uhh showing and hiding the calendar
        tvDate.setOnClickListener(v -> calendarView.setVisibility(
                calendarView.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        calendarView.setOnDateChangeListener((view, year, month, day) -> {
            cal.set(year, month, day);
            refresh();
        });

        findViewById(R.id.tvPrev).setOnClickListener(v -> changeDay(-1));
        findViewById(R.id.tvNext).setOnClickListener(v -> changeDay(1));
        findViewById(R.id.btnEnrollEmpty).setOnClickListener(v -> showEnrollDialog());
        fab.setOnClickListener(v -> showEnrollDialog());

        refresh();
    }

    private void changeDay(int delta) {
        cal.add(Calendar.DAY_OF_MONTH, delta);
        calendarView.setDate(cal.getTimeInMillis(), false, true);
        refresh();
    }

    private String dateKey() {
        return keyFmt.format(cal.getTime());
    }

    private void refresh() {
        tvDate.setText(displayFmt.format(cal.getTime()) + " ▾");

        List<Student> students = db.getStudents(dateKey());
        adapter.setItems(students);

        boolean empty = students.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        summaryRow.setVisibility(empty ? View.GONE : View.VISIBLE);
        fab.setVisibility(empty ? View.GONE : View.VISIBLE);

        int present = 0, late = 0, absent = 0;
        for (Student s : students) {
            if (s.status == 1) present++;
            else if (s.status == 2) late++;
            else if (s.status == 3) absent++;
        }
        tvPresent.setText("Present: " + present);
        tvLate.setText("Late: " + late);
        tvAbsent.setText("Absent: " + absent);
    }

    @Override
    public void onStatusTap(Student student) {
        // Cycle: not marked -> present -> late -> absent -> not marked
        // parang sa canvas lang
        int next = (student.status + 1) % 4;
        db.setStatus(student.id, dateKey(), next);
        refresh();
    }

    @Override
    public void onLongPress(Student student) {
        new AlertDialog.Builder(this)
                .setTitle("Remove " + student.name + "?")
                .setMessage("This also deletes their attendance records.")
                .setPositiveButton("Remove", (d, w) -> {
                    db.deleteStudent(student.id);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEnrollDialog() {
        EditText input = new EditText(this);
        input.setHint("One student name per line");
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setMinLines(4);
        input.setGravity(android.view.Gravity.TOP);

        FrameLayout container = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Enroll students")
                .setView(container)
                .setPositiveButton("Enroll", (d, w) -> {
                    for (String line : input.getText().toString().split("\n")) {
                        String name = line.trim();
                        if (!name.isEmpty()) db.addStudent(name);
                    }
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_enroll) {
            showEnrollDialog();
            return true;
        } else if (item.getItemId() == R.id.action_mark_all) {
            db.markAllPresent(dateKey());
            refresh();
            return true;
        } else if (item.getItemId() == R.id.action_logout) {
            AuthSession.logOut(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
