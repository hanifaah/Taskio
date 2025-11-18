package com.hanifah.taskio.label

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.hanifah.taskio.R

class LabelAdapter(
    private var labels: List<LabelModel>,
    private val onLabelClick: (LabelModel) -> Unit,
    private val onCreateNew: (String) -> Unit,
    private val onEditLabel: (LabelModel) -> Unit,
    private val onDeleteLabel: (LabelModel) -> Unit
) : RecyclerView.Adapter<LabelAdapter.LabelViewHolder>() {

    private var currentQuery: String = ""

    fun updateData(newLabels: List<LabelModel>, query: String = "") {
        currentQuery = query
        val displayList = newLabels.toMutableList()
        if (query.isNotBlank() && displayList.none { it.label.equals(query, true) }) {
            displayList.add(LabelModel("new", query)) // id "new" untuk create
        }
        labels = displayList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LabelViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_label, parent, false)
        return LabelViewHolder(view)
    }

    override fun onBindViewHolder(holder: LabelViewHolder, position: Int) {
        val label = labels[position]

        if (label.id == "new") {
            // Item "Create + …"
            holder.textView.text = "Create + ${label.label}"
            holder.editButton.visibility = View.GONE
            holder.deleteButton.visibility = View.GONE
            holder.itemView.setOnClickListener {
                onCreateNew(label.label)
            }
        } else {
            // Label asli
            holder.textView.text = label.label
            holder.editButton.visibility = View.VISIBLE
            holder.deleteButton.visibility = View.VISIBLE

            holder.itemView.setOnClickListener {
                onLabelClick(label)
            }
            holder.editButton.setOnClickListener {
                onEditLabel(label)
            }
            holder.deleteButton.setOnClickListener {
                onDeleteLabel(label)
            }
        }
    }

    override fun getItemCount(): Int = labels.size

    class LabelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textView: TextView = itemView.findViewById(R.id.tvLabelName)
        val editButton: ImageButton = itemView.findViewById(R.id.btnEdit)
        val deleteButton: ImageButton = itemView.findViewById(R.id.btnDelete)
    }
}
