package org.umn.group03_remindsphere.ui.screens.scheduler

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.umn.group03_remindsphere.ui.theme.PrimaryPurple
import org.umn.group03_remindsphere.viewmodel.SchedulerViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulerScreen(
    noteId: Long,
    viewModel: SchedulerViewModel,
    onSaveAlarm: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    var selectedDate by remember { mutableStateOf("Select Date") }
    var selectedTime by remember { mutableStateOf("Select Time") }
    var selectedHour by remember { mutableStateOf(-1) }
    var selectedMinute by remember { mutableStateOf(-1) }
    var repetition by remember { mutableStateOf("Once") }
    val repetitionOptions = listOf("Once", "Daily", "Weekly")

    // Date Picker
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                selectedDate = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                viewModel.onDateSelected(selectedDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // Time Picker (format 24 jam agar mudah di-parse)
    val timePickerDialog = remember {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                selectedHour = hourOfDay
                selectedMinute = minute
                selectedTime = String.format("%02d:%02d", hourOfDay, minute)
                viewModel.onTimeSelected(selectedTime)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Set Alarm", color = PrimaryPurple, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryPurple
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Set Date & Time", style = MaterialTheme.typography.titleMedium)

            Button(onClick = { datePickerDialog.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("Date: $selectedDate")
            }

            Button(onClick = { timePickerDialog.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("Time: $selectedTime")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Select Repetition:", style = MaterialTheme.typography.titleMedium)

            repetitionOptions.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repetition = option },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = repetition == option,
                        onClick = { repetition = option }
                    )
                    Text(text = option)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (selectedDate == "Select Date" || selectedTime == "Select Time") {
                        return@Button
                    }

                    // Pastikan izin exact alarm sudah diberikan (Android 12+)
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                        return@Button
                    }

                    // Panggil ViewModel untuk benar-benar menjadwalkan alarm
                    viewModel.saveSchedule(
                        context = context,
                        noteId = noteId.toInt(),
                        noteTitle = "Pengingat #$noteId"
                    ) {
                        onSaveAlarm("$selectedDate | $selectedTime | $repetition")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text("Save Alarm")
            }
        }
    }
}