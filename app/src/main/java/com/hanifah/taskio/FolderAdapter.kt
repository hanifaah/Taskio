package com.hanifah.taskio

import android.content.Context
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import androidx.core.graphics.toColorInt

class FolderAdapter(
    private val folderList: MutableList<FolderModel>,
    private val context: Context
) : RecyclerView.Adapter<FolderAdapter.FolderViewHolder>() {

    private var listener: FolderActionListener? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_folder, parent, false)
        return FolderViewHolder(view)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        val folder = folderList[position]
        holder.bind(folder, position)
    }

    override fun getItemCount(): Int = folderList.size

    fun setFolderActionListener(listener: FolderActionListener) {
        this.listener = listener
    }

    inner class FolderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val folderCard: MaterialCardView = itemView.findViewById(R.id.folderCard)
        private val folderButton: ImageButton = itemView.findViewById(R.id.folder)
        private val tvFolderName: AppCompatTextView = itemView.findViewById(R.id.tvFolder)

        fun bind(folder: FolderModel, position: Int) {
            // Set folder name
            tvFolderName.text = folder.name

            // Set folder color tint
            try {
                val color = folder.color.toColorInt()
                folderButton.setColorFilter(color, PorterDuff.Mode.SRC_IN)
            } catch (e: IllegalArgumentException) {
                // Fallback to default color if color parsing fails
                val defaultColor = "#87CEEB".toColorInt()
                folderButton.setColorFilter(defaultColor, PorterDuff.Mode.SRC_IN)
            }

            // Set click listeners
            folderCard.setOnClickListener {
                listener?.onFolderClick(folder, position)
            }

            folderButton.setOnClickListener {
                listener?.onFolderClick(folder, position)
            }

            folderCard.setOnLongClickListener {
                listener?.onFolderLongClick(folder, position)
                true
            }

            folderButton.setOnLongClickListener {
                listener?.onFolderLongClick(folder, position)
                true
            }
        }
    }
}