package com.kb2.stashtvapp.data.entities

data class PerformerDetails(
    val id: String,
    val name: String,
    val imageUri: String? = null,
    val scenes: SceneList
)
