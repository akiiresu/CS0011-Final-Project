package com.example.finalproject;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.VH> {

    public interface Listener {
        void onStatusTap(Student student);
        void onLongPress(Student student);
    }

    private final List<Student> items = new ArrayList<>();
    private final Listener listener;

    public StudentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Student> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Student s = items.get(position);
        h.name.setText(s.name);
        h.initials.setText(initials(s.name));
        h.initials.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(h.itemView.getContext(), R.color.gold_soft)));

        int colorRes;
        int icon;
        String label;
        switch (s.status) {
            case 1: colorRes = R.color.status_present_fill; icon = R.drawable.ic_status_check; label = "Present"; break;
            case 2: colorRes = R.color.status_late_fill; icon = R.drawable.ic_status_late; label = "Late"; break;
            case 3: colorRes = R.color.status_absent_fill; icon = R.drawable.ic_status_cross; label = "Absent"; break;
            default: colorRes = R.color.status_none_fill; icon = R.drawable.ic_status_dash; label = "Unmarked"; break;
        }
        h.statusIcon.setImageResource(icon);
        h.statusIcon.setContentDescription(label);
        h.statusLabel.setText(label);
        h.statusIcon.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(h.itemView.getContext(), colorRes)));
        int textColor = s.status == 1 ? R.color.status_present : s.status == 2 ? R.color.status_late
                : s.status == 3 ? R.color.status_absent : R.color.status_none;
        h.statusLabel.setTextColor(ContextCompat.getColor(h.itemView.getContext(), textColor));

        h.itemView.setOnClickListener(v -> listener.onStatusTap(s));
        h.itemView.setOnLongClickListener(v -> {
            listener.onLongPress(s);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String result = parts[0].substring(0, 1);
        if (parts.length > 1) result += parts[parts.length - 1].substring(0, 1);
        return result.toUpperCase();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView initials, name, statusLabel;
        final ImageView statusIcon;

        VH(View v) {
            super(v);
            initials = v.findViewById(R.id.tvInitials);
            name = v.findViewById(R.id.tvName);
            statusIcon = v.findViewById(R.id.tvStatusIcon);
            statusLabel = v.findViewById(R.id.tvStatusLabel);
        }
    }
}
