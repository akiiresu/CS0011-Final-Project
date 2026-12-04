package com.example.finalproject;

import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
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

    // Track the currently selected section
    private long currentSectionId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AuthSession.isLoggedIn(this) || !AuthSession.getRole(this).equals("teacher")) {
            AuthSession.logOut(this);
            return;
        }

        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new DatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        toolbar.setOnClickListener(v -> showSectionPicker());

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

        // Load the sections and pick the first one
        initSections();
    }

    // SECTION

    private void initSections() {
        List<Section> sections = db.getSections();
        if (sections.isEmpty()) {
            // No sections, force the teacher to create a section
            showNewSectionDialog(true);
        } else {
            currentSectionId = sections.get(0).id;
            updateSectionTitle();
            refresh();
        }
    }

    private void updateSectionTitle() {
        if (getSupportActionBar() != null) {
            for (Section s : db.getSections()) {
                if (s.id == currentSectionId) {
                    getSupportActionBar().setTitle(s.name + " ▾");
                    getSupportActionBar().setSubtitle("Tap to switch section");
                    return;
                }
            }
            getSupportActionBar().setTitle("Attendance");
            getSupportActionBar().setSubtitle(null);
        }
    }

    private void showSectionPicker() {
        List<Section> sections = db.getSections();
        String[] labels = new String[sections.size() + 1];
        for (int i = 0; i < sections.size(); i++) {
            labels[i] = sections.get(i).name;
        }
        labels[sections.size()] = "＋ New section…";

        new AlertDialog.Builder(this)
                .setTitle("Select Section")
                .setItems(labels, (d, which) -> {
                    if (which == sections.size()) {
                        showNewSectionDialog(false);
                    } else {
                        currentSectionId = sections.get(which).id;
                        updateSectionTitle();
                        refresh();
                    }
                })
                .setNeutralButton("Delete Section…", (d, w) -> confirmDeleteSection())
                .show();
    }

    private void showNewSectionDialog(boolean force) {
        EditText input = new EditText(this);
        input.setHint("e.g. Grade 10 – Rizal");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("New Section")
                .setView(input)
                .setPositiveButton("Create", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        if (force) showNewSectionDialog(true);
                        return;
                    }
                    long id = db.addSection(name);
                    if (id > 0) {
                        currentSectionId = id;
                        updateSectionTitle();
                        refresh();
                    }
                });
        if (!force) b.setNegativeButton("Cancel", null);
        b.setCancelable(!force);
        b.show();
    }

    private void confirmDeleteSection() {
        List<Section> sections = db.getSections();
        if (sections.isEmpty()) return;

        String[] labels = new String[sections.size()];
        for (int i = 0; i < sections.size(); i++) {
            labels[i] = sections.get(i).name + (sections.get(i).id == currentSectionId ? " (current)" : "");
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Section")
                .setItems(labels, (d, which) -> {
                    Section s = sections.get(which);
                    new AlertDialog.Builder(this)
                            .setTitle("Delete " + s.name + "?")
                            .setMessage("All students and attendance in this section will be permanently removed.")
                            .setPositiveButton("Delete", (dd, ww) -> {
                                db.deleteSection(s.id);
                                List<Section> remaining = db.getSections();
                                if (!remaining.isEmpty()) {
                                    currentSectionId = remaining.get(0).id;
                                    updateSectionTitle();
                                    refresh();
                                } else {
                                    currentSectionId = -1;
                                    updateSectionTitle();
                                    refresh();
                                    showNewSectionDialog(true);
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                })
                .show();
    }

    // ATTENDANCE

    private void changeDay(int delta) {
        cal.add(Calendar.DAY_OF_MONTH, delta);
        calendarView.setDate(cal.getTimeInMillis(), false, true);
        refresh();
    }

    private String dateKey() {
        return keyFmt.format(cal.getTime());
    }

    private void refresh() {
        if (currentSectionId <= 0) return;

        tvDate.setText(displayFmt.format(cal.getTime()) + " ▾");

        List<Student> students = db.getStudents(currentSectionId, dateKey());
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
        int next = (student.status + 1) % 4;
        db.setStatus(student.id, dateKey(), next);
        refresh();
    }

    @Override
    public void onLongPress(Student student) {
        new AlertDialog.Builder(this)
                .setTitle("Remove " + student.name + "?")
                .setMessage("This removes them from this section and deletes their attendance records here.")
                .setPositiveButton("Remove", (d, w) -> {
                    db.removeFromRoster(student.id);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ENROLLMENT & ROSTER

    private void showEnrollDialog() {
        if (currentSectionId <= 0) {
            showNewSectionDialog(false);
            return;
        }

        List<Account> available = db.getEnrollableAccounts(currentSectionId);
        if (available.isEmpty()) {
            toast("All registered accounts are already in this section.");
            return;
        }

        String[] labels = new String[available.size()];
        boolean[] checked = new boolean[available.size()];
        for (int i = 0; i < available.size(); i++) {
            Account a = available.get(i);
            labels[i] = a.displayName + "  (@" + a.username + ")";
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Enroll Students")
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Enroll", (d, w) -> {
                    List<Long> ids = new ArrayList<>();
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) ids.add(available.get(i).id);
                    }
                    if (!ids.isEmpty()) {
                        db.enrollAccounts(currentSectionId, ids);
                        refresh();
                    }
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Select All", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            ListView listView = dialog.getListView();
            boolean allSelected = true;
            for (boolean b : checked) {
                if (!b) {
                    allSelected = false;
                    break;
                }
            }
            boolean newState = !allSelected;
            for (int i = 0; i < checked.length; i++) {
                checked[i] = newState;
                if (listView != null) {
                    listView.setItemChecked(i, newState);
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(newState ? "Deselect All" : "Select All");
        });
    }

    // MENU

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_new_section) {
            showNewSectionDialog(false);
            return true;
        } else if (id == R.id.action_switch_section) {
            showSectionPicker();
            return true;
        } else if (id == R.id.action_delete_section) {
            confirmDeleteSection();
            return true;
        } else if (id == R.id.action_enroll) {
            showEnrollDialog();
            return true;
        } else if (id == R.id.action_mark_all) {
            db.markAllPresent(currentSectionId, dateKey());
            refresh();
            return true;
        } else if (item.getItemId() == R.id.action_logout) {
            AuthSession.logOut(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
