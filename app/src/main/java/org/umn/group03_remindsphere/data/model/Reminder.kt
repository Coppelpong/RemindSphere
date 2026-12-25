package org.umn.group03_remindsphere.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Reminder(
    val id: Long = 0,
    @SerialName("user_id") val userId: Long = 0,
    val title: String,
    val description: String = "",
    @SerialName("location_name") val locationName: String = "No Location",
    @SerialName("radius_meters") val radiusMeters: Int = 0,
    @SerialName("is_alarm_set") val isAlarmSet: Boolean = false,
    @SerialName("alarm_time") val alarmTime: String = "None",
    @SerialName("created_at") val createdAt: String = ""
)