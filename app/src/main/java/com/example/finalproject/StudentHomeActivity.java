package com.example.finalproject;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StudentHomeActivity extends AppCompatActivity {
    private final Calendar selected = Calendar.getInstance();
    private final SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private DatabaseHelper db;
    private long sectionId = -1;
    private LinearLayout courses, legend;
    private GridLayout calendarGrid;
    private DonutChartView donut;
    private ImageView profileImage;
    private TextView profileInitial;
    private final ActivityResultLauncher<String> photoPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && ProfileAvatar.save(this, "student", uri))
                    ProfileAvatar.show(this, "student", profileImage, profileInitial);
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthSession.isLoggedIn(this) || !"student".equals(AuthSession.getRole(this))) {
            AuthSession.logOut(this);
            return;
        }
        setContentView(R.layout.activity_student_home);
        db = new DatabaseHelper(this);
        courses = findViewById(R.id.studentCourses);
        legend = findViewById(R.id.studentLegend);
        calendarGrid = findViewById(R.id.studentCalendar);
        donut = findViewById(R.id.studentDonut);
        profileImage = findViewById(R.id.studentProfileImage);
        profileInitial = findViewById(R.id.studentProfileInitial);
        ProfileAvatar.show(this, "student", profileImage, profileInitial);
        findViewById(R.id.studentProfileAvatar).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Change Profile Picture")
                .setPositiveButton("Choose photo", (d, w) -> photoPicker.launch("image/*"))
                .setNegativeButton("Cancel", null).show());
        findViewById(R.id.btnStudentLogout).setOnClickListener(v -> AuthSession.logOut(this));
        findViewById(R.id.studentCourseSwitcher).setOnClickListener(v -> showCoursePicker());
        findViewById(R.id.studentPrev).setOnClickListener(v -> { selected.add(Calendar.MONTH, -1); refresh(); });
        findViewById(R.id.studentNext).setOnClickListener(v -> { selected.add(Calendar.MONTH, 1); refresh(); });
        List<Section> enrolled = db.getEnrolledSections("student");
        if (!enrolled.isEmpty()) sectionId = enrolled.get(0).id;
        refresh();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(ContextCompat.getColor(this, color));
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(ContextCompat.getColor(this, R.color.canvas_dark));
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private void showCoursePicker() {
        List<Section> enrolled = db.getEnrolledSections("student");
        if (enrolled.isEmpty()) return;
        String[] names = new String[enrolled.size()];
        for (int i = 0; i < names.length; i++) names[i] = enrolled.get(i).name;
        new AlertDialog.Builder(this).setTitle("Select course")
                .setItems(names, (d, index) -> { sectionId = enrolled.get(index).id; refresh(); })
                .show();
    }

    private long studentId() { return sectionId > 0 ? db.getStudentId(sectionId, "student") : -1; }

    private void refresh() {
        List<Section> enrolled = db.getEnrolledSections("student");
        if (sectionId > 0 && studentId() < 0) sectionId = enrolled.isEmpty() ? -1 : enrolled.get(0).id;
        String sectionName = "Your dashboard";
        for (Section section : enrolled) if (section.id == sectionId) sectionName = section.name;
        ((TextView) findViewById(R.id.studentCourseSwitcher)).setText(sectionName + (enrolled.size() > 1 ? " ▾" : ""));
        renderCourses(enrolled);
        ((TextView) findViewById(R.id.studentMonth)).setText(
                new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(selected.getTime()));
        renderCalendar();
        renderSelectedDay();
        renderBreakdown();
    }

    private void renderCourses(List<Section> enrolled) {
        courses.removeAllViews();
        if (enrolled.isEmpty()) {
            TextView empty = text("You are not enrolled in a course yet. Ask your teacher to enroll your registered account.", 14, false);
            empty.setTextColor(ContextCompat.getColor(this, R.color.canvas_text_light));
            empty.setPadding(dp(18), dp(18), dp(18), dp(18));
            empty.setBackground(shape(R.color.white, 20));
            courses.addView(empty);
            return;
        }
        for (Section section : enrolled) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(18), dp(18), dp(18));
            card.setBackground(shape(section.id == sectionId ? R.color.mint_soft : R.color.gold_soft, 20));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = dp(10);
            courses.addView(card, params);
            card.addView(text(section.name, 17, true));
            long id = db.getStudentId(section.id, "student");
            int status = db.getStatus(id, keyFormat.format(selected.getTime()));
            TextView meta = text("Teacher  ·  " + statusName(status) + " on selected day", 13, false);
            meta.setTextColor(ContextCompat.getColor(this, statusColor(status)));
            meta.setBackground(shape(statusFill(status), 50));
            meta.setPadding(dp(10), dp(5), dp(10), dp(5));
            card.addView(meta);
            card.setOnClickListener(v -> { sectionId = section.id; refresh(); });
        }
    }

    private String statusName(int status) {
        return status == 1 ? "Present" : status == 3 ? "Absent" : status == 2 ? "Late" : "Unmarked";
    }

    private int statusColor(int status) {
        return status == 1 ? R.color.status_present : status == 3 ? R.color.status_absent
                : status == 2 ? R.color.status_late : R.color.status_none;
    }

    private int statusFill(int status) {
        return status == 1 ? R.color.status_present_fill : status == 3 ? R.color.status_absent_fill
                : status == 2 ? R.color.status_late_fill : R.color.status_none_fill;
    }

    private void renderCalendar() {
        calendarGrid.removeAllViews();
        String[] weekdays = {"S", "M", "T", "W", "T", "F", "S"};
        for (int col = 0; col < 7; col++) {
            TextView heading = text(weekdays[col], 12, true);
            heading.setGravity(Gravity.CENTER);
            heading.setTextColor(ContextCompat.getColor(this, R.color.canvas_text_light));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(col, 1f));
            p.width = 0;
            calendarGrid.addView(heading, p);
        }
        Calendar first = (Calendar) selected.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = first.get(Calendar.DAY_OF_WEEK) - 1;
        int length = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        long id = studentId();
        for (int slot = 0; slot < offset + length; slot++) {
            int day = slot - offset + 1;
            FrameLayout cell = new FrameLayout(this);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                    GridLayout.spec(1 + slot / 7), GridLayout.spec(slot % 7, 1f));
            p.width = 0;
            p.height = dp(46);
            calendarGrid.addView(cell, p);
            if (day < 1) continue;
            Calendar date = (Calendar) first.clone();
            date.set(Calendar.DAY_OF_MONTH, day);
            int status = id > 0 ? db.getStatus(id, keyFormat.format(date.getTime())) : 0;
            TextView badge = text(String.valueOf(day), 13, day == selected.get(Calendar.DAY_OF_MONTH));
            badge.setGravity(Gravity.CENTER);
            badge.setTextColor(ContextCompat.getColor(this, statusColor(status)));
            GradientDrawable bg = shape(statusFill(status), 50);
            if (day == selected.get(Calendar.DAY_OF_MONTH)) bg.setStroke(dp(2), ContextCompat.getColor(this, R.color.brand_green));
            badge.setBackground(bg);
            cell.addView(badge, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));
            badge.setContentDescription(new SimpleDateFormat("MMMM d", Locale.getDefault()).format(date.getTime()) + ", " + statusName(status));
            badge.setOnClickListener(v -> { selected.setTimeInMillis(date.getTimeInMillis()); refresh(); });
        }
    }

    private void renderSelectedDay() {
        ((TextView) findViewById(R.id.studentSelectedDay)).setText(
                new SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(selected.getTime()));
        int status = studentId() > 0 ? db.getStatus(studentId(), keyFormat.format(selected.getTime())) : 0;
        String icon = status == 1 ? "✓" : status == 3 ? "✕" : status == 2 ? "!" : "—";
        TextView badge = findViewById(R.id.studentSelectedStatus);
        badge.setText(icon + "  " + statusName(status));
        badge.setTextColor(ContextCompat.getColor(this, statusColor(status)));
        badge.setBackground(shape(statusFill(status), 50));
    }

    private void renderBreakdown() {
        int[] counts = new int[4]; // present, absent, late, unmarked
        long id = studentId();
        if (id > 0) {
            Calendar date = (Calendar) selected.clone();
            date.set(Calendar.DAY_OF_MONTH, 1);
            int length = date.getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int day = 1; day <= length; day++) {
                date.set(Calendar.DAY_OF_MONTH, day);
                if (date.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                        date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) continue;
                int status = db.getStatus(id, keyFormat.format(date.getTime()));
                counts[status == 1 ? 0 : status == 3 ? 1 : status == 2 ? 2 : 3]++;
            }
        }
        ((TextView) findViewById(R.id.studentPresent)).setText(String.valueOf(counts[0]));
        ((TextView) findViewById(R.id.studentAbsent)).setText(String.valueOf(counts[1]));
        ((TextView) findViewById(R.id.studentLate)).setText(String.valueOf(counts[2]));
        donut.setValues(counts[0], counts[1], counts[2], counts[3]);
        legend.removeAllViews();
        String[] names = {"Present", "Absent", "Late", "Unmarked"};
        int[] colors = {R.color.status_present, R.color.status_absent, R.color.status_late, R.color.status_none};
        int total = counts[0] + counts[1] + counts[2] + counts[3];
        for (int i = 0; i < 4; i++) {
            int percent = total == 0 ? 0 : Math.round(100f * counts[i] / total);
            TextView line = text("● " + names[i] + "  " + percent + "% (" + counts[i] + ")", 13, true);
            line.setTextColor(ContextCompat.getColor(this, colors[i]));
            line.setPadding(0, dp(5), 0, dp(5));
            legend.addView(line);
        }
    }

    @Override protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }
}
