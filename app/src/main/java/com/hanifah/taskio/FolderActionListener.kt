package com.hanifah.taskio

interface FolderActionListener {
    fun onFolderClick(folder: FolderModel, position: Int)
    fun onFolderLongClick(folder: FolderModel, position: Int)
    fun onMoreOptionsClick(folder: FolderModel, position: Int)
}