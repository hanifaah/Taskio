package com.hanifah.taskio.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.hanifah.taskio.R

class SearchAdapter(
    private var folderList: List<SearchModel>
) : RecyclerView.Adapter<SearchAdapter.FolderViewHolder>() {

    inner class FolderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFolderName: TextView = itemView.findViewById(R.id.tvFolderName)
        val folderBtn: ImageButton = itemView.findViewById(R.id.folderBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_search, parent, false)
        return FolderViewHolder(view)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        val item = folderList[position]

        holder.tvFolderName.text = item.name
        holder.folderBtn.setColorFilter(item.color)
    }

    override fun getItemCount(): Int = folderList.size

    fun updateData(newList: List<SearchModel>) {
        folderList = newList
        notifyDataSetChanged()
    }
}