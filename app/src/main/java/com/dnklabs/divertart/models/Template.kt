package com.dnklabs.divertart.models

data class Template(
    val id: Int,
    val name: String,
    val category: Category,
    val imageResourceId: Int,
    val pngFilename: String? = null
)