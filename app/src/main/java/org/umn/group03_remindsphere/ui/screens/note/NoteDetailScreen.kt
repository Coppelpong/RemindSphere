package org.umn.group03_remindsphere.ui.screens.note

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.group03_remindsphere.data.model.Reminder
import org.umn.group03_remindsphere.ui.theme.PrimaryPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    reminder: Reminder?,
    onBack: () -> Unit,
    onEditClick: (Long) -> Unit,
    onDeleteClick: (Long) -> Unit,
    onAddAlarmClick: () -> Unit,
    onAddLocationClick: () -> Unit
) {
    // Jika reminder null, cukup tampilkan placeholder.
    // JANGAN panggil onBack() di sini — navigasi sudah ditangani AppNavHost.
    if (reminder == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Note tidak ditemukan")
        }
        return
    }

    // State untuk mencegah double-tap delete
    var isDeleting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Note", fontWeight = FontWeight.Bold, color = PrimaryPurple) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryPurple
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEditClick(reminder.id) },
                        enabled = !isDeleting
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Note",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!isDeleting) {
                                isDeleting = true
                                onDeleteClick(reminder.id)
                            }
                        },
                        enabled = !isDeleting
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Note",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(text = reminder.title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = reminder.description, fontSize = 16.sp)

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            Text("Add to this note:", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onAddAlarmClick,
                    modifier = Modifier.weight(1f),
                    enabled = !isDeleting
                ) {
                    Icon(
                        Icons.Default.AddAlarm,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Alarm")
                }
                OutlinedButton(
                    onClick = onAddLocationClick,
                    modifier = Modifier.weight(1f),
                    enabled = !isDeleting
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Location")
                }
            }
        }
    }
}