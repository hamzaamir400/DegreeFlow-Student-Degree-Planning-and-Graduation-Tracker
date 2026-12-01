package com.bahria.degreeplanner.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.RowCourseBinding

/** Shared custom RecyclerView adapter, with distinct status/category visual states. */
class CourseAdapter(
    private val onOpen: (Course) -> Unit,
    private val actionLabel: (Course) -> String? = { null },
    private val onAction: (Course) -> Unit = {},
    private val eligibilityLabel: (Course) -> String? = { null }
) : RecyclerView.Adapter<CourseAdapter.Holder>() {
    private val items = mutableListOf<Course>()
    fun submit(courses: List<Course>) { items.clear(); items.addAll(courses); notifyDataSetChanged() }
    class Holder(val b: RowCourseBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder = Holder(RowCourseBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val c = items[position]
        val b = holder.b
        b.tvCourseCode.text = c.code
        b.tvCourseTitle.text = c.title
        b.courseIcon.text = c.category.take(2).uppercase()
        b.courseIcon.setBackgroundResource(when(c.category) { "Core" -> R.drawable.df_blue; "General" -> R.drawable.df_green; else -> R.drawable.df_amber })
        b.courseIcon.setTextColor(ContextCompat.getColor(b.root.context, when(c.category) { "Core" -> R.color.blue; "General" -> R.color.teal; else -> R.color.amber }))
        val (statusLabel, bg, text) = when (c.status) {
            CourseStatus.COMPLETED -> Triple("✓ Done", R.drawable.df_success_pill, R.color.teal)
            CourseStatus.PLANNED -> Triple("Planned", R.drawable.df_blue, R.color.blue)
            CourseStatus.NOT_TAKEN -> Triple("To take", R.drawable.df_warning_pill, R.color.amber)
        }
        b.tvStatus.text = statusLabel
        b.tvStatus.setBackgroundResource(bg)
        b.tvStatus.setTextColor(ContextCompat.getColor(b.root.context, text))
        b.tvMeta.text = "${c.credits} credits   •   ${c.category}   •   ${c.offeredIn.sorted().joinToString(" / ")}" + if (c.required) "   •   Required" else ""
        b.tvPrereqs.text = eligibilityLabel(c) ?: if (c.prerequisites.isEmpty()) "✓ No prerequisites" else "Requires  ${c.prerequisites.joinToString(", ")}"
        b.rowBody.setOnClickListener { onOpen(c) }
        val label = actionLabel(c)
        b.buttonRowAction.visibility = if (label == null) View.GONE else View.VISIBLE
        if (label != null) {
            b.buttonRowAction.text = label
            b.buttonRowAction.setOnClickListener { onAction(c) }
        } else b.buttonRowAction.setOnClickListener(null)
    }
}
