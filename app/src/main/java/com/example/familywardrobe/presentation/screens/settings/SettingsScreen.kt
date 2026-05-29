package com.example.familywardrobe.presentation.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.FamilyMember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var memberToDelete by remember { mutableStateOf<FamilyMember?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var dialogName by remember { mutableStateOf("") }
    var dialogLevel by remember { mutableStateOf("") }
    var dialogDescription by remember { mutableStateOf("") }
    var dialogParentId by remember { mutableStateOf<Long?>(null) }
    var dialogType by remember { mutableStateOf("WARDROBE") }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.restoreBackup(it) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Настройки") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Члены семьи
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                ) {
                    Text("Члены семьи", style = MaterialTheme.typography.titleLarge)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(uiState.newMemberName, { viewModel.onNewMemberNameChange(it) }, label = { Text("Имя") }, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { viewModel.addMember() }) { Icon(Icons.Default.PersonAdd, "Добавить") }
                }
            }
            items(uiState.familyMembers) { m ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, Modifier.weight(1f))
                    IconButton(onClick = { memberToDelete = m }) { Icon(Icons.Default.Delete, "Удалить") }
                }
            }

            // Категории гардероба
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                ) {
                    Text("Категории гардероба", style = MaterialTheme.typography.titleLarge)
                }
            }
            item {
                Button(onClick = {
                    editingCategory = null
                    dialogName = ""; dialogLevel = ""; dialogDescription = ""; dialogParentId = null; dialogType = "WARDROBE"
                    showCategoryDialog = true
                }) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Добавить категорию") }
            }
            items(uiState.categories.filter { it.parentId == null && it.type == "WARDROBE" }) { cat ->
                CategoryCard(
                    category = cat,
                    subCategories = uiState.categories.filter { it.parentId == cat.id },
                    onEdit = { c ->
                        editingCategory = c
                        dialogName = c.name; dialogLevel = c.level?.toString() ?: ""; dialogDescription = c.description ?: ""; dialogParentId = c.parentId; dialogType = c.type
                        showCategoryDialog = true
                    },
                    onDelete = { categoryToDelete = it },
                    onAddSub = {
                        editingCategory = null
                        dialogName = ""; dialogLevel = ""; dialogDescription = ""; dialogParentId = cat.id; dialogType = "WARDROBE"
                        showCategoryDialog = true
                    }
                )
            }

            // Категории нарядов
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                ) {
                    Text("Категории нарядов", style = MaterialTheme.typography.titleLarge)
                }
            }
            item {
                Button(onClick = {
                    editingCategory = null
                    dialogName = ""; dialogLevel = ""; dialogDescription = ""; dialogParentId = null; dialogType = "OUTFIT"
                    showCategoryDialog = true
                }) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Добавить категорию") }
            }
            items(uiState.categories.filter { it.parentId == null && it.type == "OUTFIT" }) { cat ->
                CategoryCard(
                    category = cat,
                    subCategories = uiState.categories.filter { it.parentId == cat.id },
                    onEdit = { c ->
                        editingCategory = c
                        dialogName = c.name; dialogLevel = c.level?.toString() ?: ""; dialogDescription = c.description ?: ""; dialogParentId = c.parentId; dialogType = c.type
                        showCategoryDialog = true
                    },
                    onDelete = { categoryToDelete = it },
                    onAddSub = {
                        editingCategory = null
                        dialogName = ""; dialogLevel = ""; dialogDescription = ""; dialogParentId = cat.id; dialogType = "OUTFIT"
                        showCategoryDialog = true
                    }
                )
            }

            // Резервное копирование
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                ) {
                    Text("Резервное копирование", style = MaterialTheme.typography.titleLarge)
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Перенос данных между устройствами", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Сохраните резервную копию на старом телефоне, перенесите ZIP-файл на новый и восстановите.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { viewModel.exportBackup() },
                                enabled = !uiState.isExporting,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (uiState.isExporting) {
                                    CircularProgressIndicator(Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Icon(Icons.Default.Save, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Сохранить", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch("application/zip") },
                                enabled = !uiState.isImporting,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (uiState.isImporting) {
                                    CircularProgressIndicator(Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Icon(Icons.Default.FileOpen, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Восстановить", maxLines = 1, softWrap = false, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Диалог добавления/редактирования категории
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(if (editingCategory != null) "Редактировать категорию" else "Новая категория") },
            text = {
                Column {
                    Text("Тип:", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = dialogType == "WARDROBE",
                            onClick = { dialogType = "WARDROBE" },
                            label = { Text("Гардероб") },
                            leadingIcon = { Icon(Icons.Default.Checkroom, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = dialogType == "OUTFIT",
                            onClick = { dialogType = "OUTFIT" },
                            label = { Text("Наряды") },
                            leadingIcon = { Icon(Icons.Default.Dashboard, null, Modifier.size(16.dp)) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(dialogName, { dialogName = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    // Поле уровня показываем только для категорий гардероба
                    if (dialogType == "WARDROBE") {
                        OutlinedTextField(dialogLevel, { dialogLevel = it }, label = { Text("Уровень (1-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(dialogDescription, { dialogDescription = it }, label = { Text("Описание") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    if (dialogParentId != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Подкатегория для: ${uiState.categories.find { it.id == dialogParentId }?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (dialogName.isNotBlank()) {
                        val level = dialogLevel.toIntOrNull()
                        if (editingCategory != null) {
                            viewModel.updateCategory(editingCategory!!.copy(name = dialogName.trim(), level = level, description = dialogDescription.ifBlank { null }, type = dialogType))
                        } else {
                            viewModel.addCategory(dialogName.trim(), level, dialogDescription.ifBlank { null }, dialogParentId, dialogType)
                        }
                        showCategoryDialog = false
                    }
                }) { Text(if (editingCategory != null) "Сохранить" else "Добавить") }
            },
            dismissButton = { TextButton({ showCategoryDialog = false }) { Text("Отмена") } }
        )
    }

    memberToDelete?.let { m ->
        AlertDialog({ memberToDelete = null }, title = { Text("Удалить?") }, text = { Text("\"${m.name}\"?") },
            confirmButton = { TextButton({ viewModel.deleteMember(m); memberToDelete = null }) { Text("Удалить") } },
            dismissButton = { TextButton({ memberToDelete = null }) { Text("Отмена") } })
    }
    categoryToDelete?.let { c ->
        AlertDialog({ categoryToDelete = null }, title = { Text("Удалить категорию?") }, text = { Text("\"${c.name}\"?") },
            confirmButton = { TextButton({ viewModel.deleteCategory(c); categoryToDelete = null }) { Text("Удалить") } },
            dismissButton = { TextButton({ categoryToDelete = null }) { Text("Отмена") } })
    }
}

@Composable
fun CategoryCard(
    category: Category,
    subCategories: List<Category>,
    onEdit: (Category) -> Unit,
    onDelete: (Category) -> Unit,
    onAddSub: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                    if (category.level != null) Text("Уровень: ${category.level}", style = MaterialTheme.typography.bodySmall)
                    if (category.description != null) Text(category.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onEdit(category) }) { Icon(Icons.Default.Edit, "Ред.") }
                IconButton(onClick = { onDelete(category) }) { Icon(Icons.Default.Delete, "Удалить") }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(300)),
                exit = shrinkVertically(tween(300))
            ) {
                Column {
                    HorizontalDivider()
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        subCategories.forEach { sub ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(sub.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                if (sub.level != null) Text("ур.${sub.level}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(8.dp))
                                IconButton(onClick = { onEdit(sub) }, Modifier.size(32.dp)) { Icon(Icons.Default.Edit, "Ред.", Modifier.size(16.dp)) }
                                IconButton(onClick = { onDelete(sub) }, Modifier.size(32.dp)) { Icon(Icons.Default.Delete, "Удалить", Modifier.size(16.dp)) }
                            }
                        }
                        TextButton(onClick = onAddSub) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Добавить подкатегорию") }
                    }
                }
            }
        }
    }
}