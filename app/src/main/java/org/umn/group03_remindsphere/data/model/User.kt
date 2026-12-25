package org.umn.group03_remindsphere.data.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: Long = 0,
    val username: String = "",
    val email: String = "",
    val password: String = ""
)