package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.RoutineDatabase
import com.example.data.model.Routine
import com.example.data.repository.RoutineRepository
import com.example.ui.RoutineItemState
import com.example.ui.RoutineViewModel
import com.example.ui.RoutineViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Init repository and ViewModel
        val database = RoutineDatabase.getDatabase(this)
        val repository = RoutineRepository(database.routineDao)
        val factory = RoutineViewModelFactory(repository)

        setContent {
            MyApplicationTheme {
                val viewModel: RoutineViewModel by viewModels { factory }
                RoutineAppScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineAppScreen(viewModel: RoutineViewModel) {
    val context = LocalContext.current
    
    // State collection
    val selectedDateDisplay by viewModel.selectedDateDisplay.collectAsStateWithLifecycle()
    val routinesState by viewModel.dayRoutinesState.collectAsStateWithLifecycle()
    val completionProgress by viewModel.completionProgress.collectAsStateWithLifecycle()
    val currentStreak by viewModel.currentStreak.collectAsStateWithLifecycle()
    
    // UI Local State
    var activeCategoryFilter by remember { mutableStateOf("ALL") } // ALL, MORNING, AFTERNOON, EVENING
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<Routine?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_routine_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Habit Routine"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            
            // 1. Decorative Hero Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.daily_routine_banner),
                    contentDescription = "Routine Banner decoration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Linear Gradient Overlay for beautiful premium contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )

                // Streak Flame Float Chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🔥",
                            fontSize = 16.sp,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(
                            text = "$currentStreak Day${if (currentStreak == 1) "" else "s"} Streak",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Greeting & Progress text inside header
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Your Rituals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "Craft Your Perfect Day",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 2. Beautiful Chevron Date Selector Row
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateDateBy(-1) },
                        modifier = Modifier.testTag("prev_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowLeft,
                            contentDescription = "Previous Day",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = selectedDateDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { viewModel.navigateDateBy(1) },
                        modifier = Modifier.testTag("next_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = "Next Day",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 3. Stats & habit completion slider
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Focus Meter",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${(completionProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LinearProgressIndicator(
                        progress = { completionProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val motivationalQuote = when {
                        completionProgress == 0f -> "Morning steps. Tap checkboxes to start your flow! 🧘"
                        completionProgress < 0.5f -> "Superb momentum, keep ticking those goals! 🚀"
                        completionProgress < 1f -> "Almost complete! Finish strong today! ✨"
                        else -> "Incredible job! 100% daily harmony locked in! 🏆"
                    }
                    
                    Text(
                        text = motivationalQuote,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // 4. Quick Filters Segmented Tabs Segment
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    "ALL" to "✨ All",
                    "MORNING" to "🌅 Morning",
                    "AFTERNOON" to "☀️ Afternoon",
                    "EVENING" to "🌙 Evening"
                )

                filters.forEach { (key, display) ->
                    val isSelected = activeCategoryFilter == key
                    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = containerColor,
                        modifier = Modifier
                            .clickable { activeCategoryFilter = key }
                            .testTag("filter_chip_$key")
                    ) {
                        Text(
                            text = display,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 5. Active Habit List View
            val filteredItems = remember(routinesState, activeCategoryFilter) {
                if (activeCategoryFilter == "ALL") {
                    routinesState
                } else {
                    routinesState.filter { it.routine.category == activeCategoryFilter }
                }
            }

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🧘",
                            fontSize = 64.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = "No routines designed for this period.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Carve out healthy habits using the '+' action button!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Grouping items visually by category header if ALL filter query is active
                    if (activeCategoryFilter == "ALL") {
                        val morningGroup = filteredItems.filter { it.routine.category == "MORNING" }
                        val afternoonGroup = filteredItems.filter { it.routine.category == "AFTERNOON" }
                        val eveningGroup = filteredItems.filter { it.routine.category == "EVENING" }

                        if (morningGroup.isNotEmpty()) {
                            item { RoutineGroupHeader(title = "Morning Rituals 🌅") }
                            items(morningGroup, key = { it.routine.id }) { item ->
                                RoutineRowCard(
                                    item = item,
                                    onToggle = { viewModel.toggleRoutineCompletion(item.routine.id) },
                                    onEdit = { editingRoutine = item.routine },
                                    onDelete = { viewModel.deleteRoutine(item.routine.id) },
                                    onToggleEnable = {
                                        viewModel.updateRoutine(item.routine.copy(isEnabled = !item.routine.isEnabled))
                                    }
                                )
                            }
                        }

                        if (afternoonGroup.isNotEmpty()) {
                            item { RoutineGroupHeader(title = "Afternoon Boosters ☀️") }
                            items(afternoonGroup, key = { it.routine.id }) { item ->
                                RoutineRowCard(
                                    item = item,
                                    onToggle = { viewModel.toggleRoutineCompletion(item.routine.id) },
                                    onEdit = { editingRoutine = item.routine },
                                    onDelete = { viewModel.deleteRoutine(item.routine.id) },
                                    onToggleEnable = {
                                        viewModel.updateRoutine(item.routine.copy(isEnabled = !item.routine.isEnabled))
                                    }
                                )
                            }
                        }

                        if (eveningGroup.isNotEmpty()) {
                            item { RoutineGroupHeader(title = "Evening Wind-downs 🌙") }
                            items(eveningGroup, key = { it.routine.id }) { item ->
                                RoutineRowCard(
                                    item = item,
                                    onToggle = { viewModel.toggleRoutineCompletion(item.routine.id) },
                                    onEdit = { editingRoutine = item.routine },
                                    onDelete = { viewModel.deleteRoutine(item.routine.id) },
                                    onToggleEnable = {
                                        viewModel.updateRoutine(item.routine.copy(isEnabled = !item.routine.isEnabled))
                                    }
                                )
                            }
                        }
                        
                        // Extra bottom spacing so fab doesn't block the last card
                        item { Spacer(modifier = Modifier.height(72.dp)) }

                    } else {
                        items(filteredItems, key = { it.routine.id }) { item ->
                            RoutineRowCard(
                                item = item,
                                onToggle = { viewModel.toggleRoutineCompletion(item.routine.id) },
                                onEdit = { editingRoutine = item.routine },
                                onDelete = { viewModel.deleteRoutine(item.routine.id) },
                                onToggleEnable = {
                                    viewModel.updateRoutine(item.routine.copy(isEnabled = !item.routine.isEnabled))
                                }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    // 6. Habit Forms - Add Dialog
    if (showAddDialog) {
        RoutineFormDialog(
            title = "Design Habit Routine",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, emoji, category, time ->
                viewModel.addRoutine(name, emoji, category, time)
                showAddDialog = false
                Toast.makeText(context, "Habit created successfully!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // 7. Habit Forms - Edit Dialog
    if (editingRoutine != null) {
        val routine = editingRoutine!!
        RoutineFormDialog(
            title = "Modify Routine",
            initialName = routine.name,
            initialEmoji = routine.iconEmoji,
            initialCategory = routine.category,
            initialTime = routine.scheduledTime,
            onDismiss = { editingRoutine = null },
            onConfirm = { name, emoji, category, time ->
                viewModel.updateRoutine(
                    routine.copy(
                        name = name,
                        iconEmoji = emoji,
                        category = category,
                        scheduledTime = time
                    )
                )
                editingRoutine = null
                Toast.makeText(context, "Routine updated!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun RoutineGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp)
    )
}

@Composable
fun RoutineRowCard(
    item: RoutineItemState,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnable: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }
    val isEnabled = item.routine.isEnabled
    val completedAlpha = if (isEnabled) (if (item.isCompleted) 0.55f else 1.0f) else 0.4f
    
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isCompleted && isEnabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (item.isCompleted && isEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routine_card_${item.routine.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            
            // Emoji container
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (item.isCompleted && isEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.routine.iconEmoji,
                    fontSize = 22.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text Content column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = isEnabled) { onToggle() },
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.routine.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        textDecoration = if (item.isCompleted && isEnabled) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    if (!isEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(Paused)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val categoryLabel = when (item.routine.category) {
                        "MORNING" -> "🌅 Morning"
                        "AFTERNOON" -> "☀️ Afternoon"
                        "EVENING" -> "🌙 Evening"
                        else -> "⚡ Ritual"
                    }
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = item.routine.scheduledTime,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Checklist indicator
            if (isEnabled) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("checklist_button_${item.routine.id}")
                ) {
                    Icon(
                        imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.Done,
                        contentDescription = "Complete Routine",
                        tint = if (item.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // More Options Dropdown anchor
            Box {
                IconButton(
                    onClick = { expandedMenu = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Routine context options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = expandedMenu,
                    onDismissRequest = { expandedMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Habit") },
                        onClick = {
                            expandedMenu = false
                            onEdit()
                        },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isEnabled) "Pause Habit" else "Resume Habit") },
                        onClick = {
                            expandedMenu = false
                            onToggleEnable()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isEnabled) Icons.Default.Star else Icons.Default.PlayArrow,
                                contentDescription = "Pause Toggle"
                            )
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete Routine", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            expandedMenu = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineFormDialog(
    title: String,
    initialName: String = "",
    initialEmoji: String = "🧘",
    initialCategory: String = "MORNING",
    initialTime: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, category: String, time: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedEmoji by remember { mutableStateOf(initialEmoji) }

    // Prepopulate standard times corresponding to category in case time input is empty
    var time by remember { 
        mutableStateOf(
            initialTime.ifEmpty { 
                when (selectedCategory) {
                    "MORNING" -> "08:00 AM"
                    "AFTERNOON" -> "01:00 PM"
                    "EVENING" -> "09:00 PM"
                    else -> "12:00 PM"
                }
            }
        ) 
    }

    val EMOJI_PALETTE = listOf(
        "🧘", "💧", "📚", "🏃", "🥗", "💤", "✍️", "📵",
        "🍎", "🚶", "🧼", "☕", "💊", "💪", "🌱", "🧹", "🚿", "🍳", "🎒", "💻"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Name Text Field Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine Name") },
                    placeholder = { Text("e.g. Read 10 Pages") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_name_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Category selector pills
                Column {
                    Text(
                        text = "Period of Day",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categories = listOf(
                            "MORNING" to "🌅 Morning",
                            "AFTERNOON" to "☀️ Afternoon",
                            "EVENING" to "🌙 Evening"
                        )
                        categories.forEach { (catKey, catLabel) ->
                            val active = selectedCategory == catKey
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp, 
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { 
                                        selectedCategory = catKey
                                        // Update default times if not edited yet
                                        if (name.isEmpty() || time == "08:00 AM" || time == "01:00 PM" || time == "09:00 PM") {
                                            time = when (catKey) {
                                                "MORNING" -> "08:00 AM"
                                                "AFTERNOON" -> "01:00 PM"
                                                "EVENING" -> "09:00 PM"
                                                else -> "12:00 PM"
                                            }
                                        }
                                    }
                            ) {
                                Text(
                                    text = catLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Time selector
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Scheduled Time") },
                    placeholder = { Text("e.g. 08:30 AM") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Emoji Palette Grid Box
                Column {
                    Text(
                        text = "Ritual Icon / Emoji",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    val emojiChunks = remember { EMOJI_PALETTE.chunked(5) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        emojiChunks.forEach { chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chunk.forEach { emoji ->
                                    val active = selectedEmoji == emoji
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            )
                                            .clickable { selectedEmoji = emoji },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onConfirm(name.trim(), selectedEmoji, selectedCategory, time.trim())
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("dialog_submit_button")
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
