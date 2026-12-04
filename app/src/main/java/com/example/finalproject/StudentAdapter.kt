package com.example.finalproject

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class StudentAdapter(private val listener: Listener) : RecyclerView.Adapter<StudentAdapter.VH>() {
    interface Listener {
        fun onStatusTap(student: Student)
        fun onLongPress(student: Student)
    }
    private val items = mutableListOf<Student>()
    fun setItems(newItems: List<Student>) { items.clear(); items.addAll(newItems); notifyDataSetChanged() }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_student, parent, false))
    override fun onBindViewHolder(holder: VH, position: Int) {
        val student = items[position]
        holder.name.text = student.name
        holder.initials.text = initials(student.name)
        holder.initials.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.context, R.color.gold_soft))
        val (colorRes, icon, label) = when (student.status) {
            1 -> Triple(R.color.status_present_fill, R.drawable.ic_status_check, "Present")
            2 -> Triple(R.color.status_late_fill, R.drawable.ic_status_late, "Late")
            3 -> Triple(R.color.status_absent_fill, R.drawable.ic_status_cross, "Absent")
            else -> Triple(R.color.status_none_fill, R.drawable.ic_status_dash, "Unmarked")
        }
        holder.statusIcon.setImageResource(icon); holder.statusIcon.contentDescription = label
        holder.statusLabel.text = label
        holder.statusIcon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.context, colorRes))
        val textColor = when (student.status) {
            1 -> R.color.status_present
            2 -> R.color.status_late
            3 -> R.color.status_absent
            else -> R.color.status_none
        }
        holder.statusLabel.setTextColor(ContextCompat.getColor(holder.itemView.context, textColor))
        holder.itemView.setOnClickListener { listener.onStatusTap(student) }
        holder.itemView.setOnLongClickListener { listener.onLongPress(student); true }
    }
    override fun getItemCount() = items.size
    private fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+"))
        return (parts.first().take(1) + parts.getOrNull(1)?.takeLast(1).orEmpty()).uppercase()
    }
    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val initials: TextView = view.findViewById(R.id.tvInitials)
        val name: TextView = view.findViewById(R.id.tvName)
        val statusIcon: ImageView = view.findViewById(R.id.tvStatusIcon)
        val statusLabel: TextView = view.findViewById(R.id.tvStatusLabel)
    }
}
