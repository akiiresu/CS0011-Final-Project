package com.example.finalproject;

import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import androidx.core.content.ContextCompat;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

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

    private TextView tvDate, tvPresent, tvLate, tvAbsent, tvClasses;
    private GridLayout calendarView;
    private LinearLayout sectionCards, daySessions, statsLegend, fabMenu;
    private DonutChartView donutChart;
    private ImageView profileImage;
    private TextView profileInitial;
    private View fabScrim;
    private boolean fabOpen;
    private final ActivityResultLauncher<String> photoPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && ProfileAvatar.save(this, "teacher", uri))
                    ProfileAvatar.show(this, "teacher", profileImage, profileInitial);
        });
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
        tvClasses = findViewById(R.id.tvClasses);
        calendarView = findViewById(R.id.calendarView);
        sectionCards = findViewById(R.id.sectionCards);
        daySessions = findViewById(R.id.daySessions);
        statsLegend = findViewById(R.id.statsLegend);
        donutChart = findViewById(R.id.donutChart);
        fabMenu = findViewById(R.id.fabMenu);
        fabScrim = findViewById(R.id.fabScrim);
        profileImage = findViewById(R.id.profileImage);
        profileInitial = findViewById(R.id.profileInitial);
        ProfileAvatar.show(this, "teacher", profileImage, profileInitial);
        findViewById(R.id.profileAvatar).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Change Profile Picture")
                .setPositiveButton("Choose photo", (d, w) -> photoPicker.launch("image/*"))
                .setNegativeButton("Cancel", null).show());
        emptyState = findViewById(R.id.emptyState);
        summaryRow = findViewById(R.id.summaryRow);
        fab = findViewById(R.id.fabEnroll);

        RecyclerView recycler = findViewById(R.id.recycler);
        adapter = new StudentAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.tvPrev).setOnClickListener(v -> changeDay(-1));
        findViewById(R.id.tvNext).setOnClickListener(v -> changeDay(1));
        findViewById(R.id.btnEnrollEmpty).setOnClickListener(v -> showEnrollDialog());
        fab.setOnClickListener(v -> toggleFab());
        fabScrim.setOnClickListener(v -> toggleFab());
        setupFabMenu();

        // Load the sections and pick the first one
        initSections();
    }

    // SECTION

    private void initSections() {
        List<Section> sections = db.getSections();
        if (sections.isEmpty()) {
            renderSections(sections);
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
        refresh();
    }

    private String dateKey() {
        return keyFmt.format(cal.getTime());
    }

    private void refresh() {
        List<Section> sections = db.getSections();
        tvClasses.setText(String.valueOf(sections.size()));
        renderSections(sections);
        tvDate.setText(new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.getTime()));
        if (currentSectionId <= 0) {
            tvPresent.setText("0");
            tvAbsent.setText("0");
            tvLate.setText("0 late");
            adapter.setItems(new ArrayList<>());
            emptyState.setVisibility(View.VISIBLE);
            fab.setVisibility(View.VISIBLE);
            renderCalendar();
            renderSessions(sections);
            renderStats(0, 0, 0, 0);
            return;
        }

        List<Student> students = db.getStudents(currentSectionId, dateKey());
        adapter.setItems(students);

        boolean empty = students.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        summaryRow.setVisibility(View.VISIBLE);
        fab.setVisibility(View.VISIBLE);

        int present = 0, late = 0, absent = 0;
        for (Student s : students) {
            if (s.status == 1) present++;
            else if (s.status == 2) late++;
            else if (s.status == 3) absent++;
        }
        tvPresent.setText(String.valueOf(present));
        tvLate.setText(late + " late");
        tvAbsent.setText(String.valueOf(absent));
        renderCalendar();
        renderSessions(sections);
        renderStats(present, absent, late, students.size() - present - absent - late);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(ContextCompat.getColor(this, color));
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView label(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(ContextCompat.getColor(this, R.color.canvas_dark));
        view.setTextSize(size);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private void renderSections(List<Section> sections) {
        sectionCards.removeAllViews();
        int[] colors = {R.color.gold_soft, R.color.mint_soft, R.color.canvas_surface, R.color.white};
        if (sections.isEmpty()) {
            TextView hint = label("No classes yet. Use the menu to create one.", 14, false);
            hint.setTextColor(ContextCompat.getColor(this, R.color.canvas_text_light));
            sectionCards.addView(hint);
        }
        for (int i = 0; i < sections.size(); i++) {
            Section section = sections.get(i);
            boolean selected = section.id == currentSectionId;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(18), dp(18), dp(18));
            card.setBackground(shape(selected ? R.color.mint_soft : colors[i % colors.length], 20));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(10);
            sectionCards.addView(card, cardParams);

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(row);
            TextView icon = label("▦", 21, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(shape(R.color.gold_soft, 14));
            row.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(0, -2, 1);
            detailParams.leftMargin = dp(14);
            row.addView(details, detailParams);
            details.addView(label(section.name, 17, true));
            int count = db.getStudents(section.id, dateKey()).size();
            TextView meta = label(count + " students · " + (selected ? "Current class" : "Tap to open"), 13, false);
            meta.setTextColor(ContextCompat.getColor(this, R.color.canvas_text_light));
            details.addView(meta);
            TextView indicator = label(selected ? "✓" : "›", 19, true);
            indicator.setGravity(Gravity.CENTER);
            indicator.setBackground(shape(R.color.white, 50));
            row.addView(indicator, new LinearLayout.LayoutParams(dp(34), dp(34)));
            if (selected) {
                TextView date = label(displayFmt.format(cal.getTime()) + "  ·  " + count + " students", 12, true);
                date.setPadding(dp(12), dp(7), dp(12), dp(7));
                date.setBackground(shape(R.color.white, 50));
                LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(-2, -2);
                dateParams.topMargin = dp(14);
                card.addView(date, dateParams);
            }
            card.setOnClickListener(v -> {
                currentSectionId = section.id;
                updateSectionTitle();
                refresh();
            });
        }
    }

    private void renderCalendar() {
        calendarView.removeAllViews();
        String[] days = {"S", "M", "T", "W", "T", "F", "S"};
        for (String day : days) {
            TextView heading = label(day, 12, true);
            heading.setTextColor(ContextCompat.getColor(this, R.color.canvas_text_light));
            heading.setGravity(Gravity.CENTER);
            calendarView.addView(heading, new GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(GridLayout.UNDEFINED, 1f)));
        }
        Calendar first = (Calendar) cal.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = first.get(Calendar.DAY_OF_WEEK) - 1;
        int length = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int slot = 0; slot < offset + length; slot++) {
            int day = slot - offset + 1;
            FrameLayout cell = new FrameLayout(this);
            GridLayout.LayoutParams cellParams = new GridLayout.LayoutParams();
            cellParams.width = 0;
            cellParams.height = dp(46);
            cellParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            calendarView.addView(cell, cellParams);
            if (day < 1) continue;
            Calendar date = (Calendar) first.clone();
            date.set(Calendar.DAY_OF_MONTH, day);
            int color = R.color.status_none_fill;
            if (currentSectionId > 0) {
                List<Student> students = db.getStudents(currentSectionId, keyFmt.format(date.getTime()));
                int present = 0, absent = 0, late = 0;
                for (Student student : students) {
                    if (student.status == 1) present++;
                    else if (student.status == 3) absent++;
                    else if (student.status == 2) late++;
                }
                if (absent > 0 && absent >= present && absent >= late) color = R.color.status_absent_fill;
                else if (late > 0 && late >= present) color = R.color.status_late_fill;
                else if (present > 0) color = R.color.status_present_fill;
            }
            TextView badge = label(String.valueOf(day), 13, day == cal.get(Calendar.DAY_OF_MONTH));
            badge.setGravity(Gravity.CENTER);
            GradientDrawable background = shape(color, 50);
            if (day == cal.get(Calendar.DAY_OF_MONTH)) background.setStroke(dp(2), ContextCompat.getColor(this, R.color.canvas_dark));
            badge.setBackground(background);
            FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER);
            cell.addView(badge, badgeParams);
            badge.setContentDescription(new SimpleDateFormat("MMMM d", Locale.getDefault()).format(date.getTime()));
            badge.setOnClickListener(v -> {
                cal.setTimeInMillis(date.getTimeInMillis());
                refresh();
            });
        }
    }

    private void renderSessions(List<Section> sections) {
        daySessions.removeAllViews();
        if (sections.isEmpty()) {
            daySessions.addView(label("No classes scheduled in this account.", 13, false));
            return;
        }
        for (Section section : sections) {
            List<Student> students = db.getStudents(section.id, dateKey());
            int marked = 0;
            for (Student student : students) if (student.status > 0) marked++;
            TextView session = label((marked > 0 ? "✓  " : "○  ") + section.name + "   ·   " + marked + "/" + students.size() + " marked", 14, section.id == currentSectionId);
            session.setPadding(0, dp(7), 0, dp(7));
            daySessions.addView(session);
            session.setOnClickListener(v -> {
                currentSectionId = section.id;
                updateSectionTitle();
                refresh();
            });
        }
    }

    private void renderStats(int present, int absent, int late, int unmarked) {
        donutChart.setValues(present, absent, late, unmarked);
        statsLegend.removeAllViews();
        int[] values = {present, absent, late, unmarked};
        String[] names = {"Present", "Absent", "Late", "Unmarked"};
        int[] colors = {R.color.status_present, R.color.status_absent, R.color.status_late, R.color.status_none};
        int total = present + absent + late + unmarked;
        for (int i = 0; i < values.length; i++) {
            int percent = total == 0 ? 0 : Math.round(values[i] * 100f / total);
            TextView line = label("● " + names[i] + "  " + percent + "% (" + values[i] + ")", 13, true);
            line.setTextColor(ContextCompat.getColor(this, colors[i]));
            line.setPadding(0, dp(5), 0, dp(5));
            statsLegend.addView(line);
        }
    }

    @Override
    public void onStatusTap(Student student) {
        // Unmarked -> present -> absent -> late -> unmarked.
        int next = student.status == 0 ? 1 : student.status == 1 ? 3 : student.status == 3 ? 2 : 0;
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
            new AlertDialog.Builder(this).setTitle("No students to enroll")
                    .setMessage("All registered student accounts are already enrolled here. Students must be registered before they can be added.")
                    .setPositiveButton("OK", null).show();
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

    private void showDropDialog() {
        if (currentSectionId <= 0) {
            toast("Create or select a section first.");
            return;
        }
        List<Student> students = db.getStudents(currentSectionId, dateKey());
        if (students.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("No students to drop")
                    .setMessage("This section has no enrolled students.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        String[] names = new String[students.size()];
        boolean[] selected = new boolean[students.size()];
        for (int i = 0; i < students.size(); i++) names[i] = students.get(i).name;
        new AlertDialog.Builder(this).setTitle("Drop Students")
                .setMultiChoiceItems(names, selected, (d, index, checked) -> selected[index] = checked)
                .setPositiveButton("Drop selected", (d, w) -> {
                    for (int i = 0; i < students.size(); i++)
                        if (selected[i]) db.removeFromRoster(students.get(i).id);
                    refresh();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void setupFabMenu() {
        addFabAction("Enroll Students", this::showEnrollDialog);
        addFabAction("Drop Students", this::showDropDialog);
        addFabAction("+ New Section", () -> showNewSectionDialog(false));
        addFabAction("Switch Section", this::showSectionPicker);
        addFabAction("Delete Section", this::confirmDeleteSection);
        addFabAction("Mark All Present", () -> {
            if (currentSectionId > 0) {
                db.markAllPresent(currentSectionId, dateKey());
                refresh();
            }
        });
        addFabAction("Logout", () -> AuthSession.logOut(this));
    }

    private void addFabAction(String title, Runnable action) {
        TextView row = label(title, 14, true);
        row.setTextColor(ContextCompat.getColor(this, R.color.brand_green));
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(18), dp(10), dp(18), dp(10));
        row.setBackground(shape(R.color.white, 50));
        row.setElevation(dp(3));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(44));
        params.bottomMargin = dp(8);
        fabMenu.addView(row, params);
        row.setOnClickListener(v -> {
            toggleFab();
            action.run();
        });
    }

    private void toggleFab() {
        fabOpen = !fabOpen;
        fab.animate().rotation(fabOpen ? 45f : 0f).setDuration(220).start();
        if (fabOpen) {
            fabScrim.setAlpha(0f);
            fabScrim.setVisibility(View.VISIBLE);
            fabScrim.animate().alpha(1f).setDuration(220).start();
            fabMenu.setVisibility(View.VISIBLE);
            for (int i = 0; i < fabMenu.getChildCount(); i++) {
                View row = fabMenu.getChildAt(i);
                row.setAlpha(0f);
                row.setTranslationY(dp(24));
                row.animate().alpha(1f).translationY(0f).setStartDelay(i * 35L).setDuration(220).start();
            }
        } else {
            fabScrim.animate().alpha(0f).setDuration(180)
                    .withEndAction(() -> fabScrim.setVisibility(View.GONE)).start();
            fabMenu.animate().alpha(0f).translationY(dp(20)).setDuration(180)
                    .withEndAction(() -> {
                        fabMenu.setVisibility(View.GONE);
                        fabMenu.setAlpha(1f);
                        fabMenu.setTranslationY(0f);
                    }).start();
        }
    }

    // MENU

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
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

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }
}
