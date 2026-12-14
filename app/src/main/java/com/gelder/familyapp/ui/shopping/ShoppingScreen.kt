package com.gelder.familyapp.ui.shopping

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gelder.familyapp.data.Section
import com.gelder.familyapp.data.Sections
import com.gelder.familyapp.data.ShoppingItem
import com.gelder.familyapp.ui.theme.Ink

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(onSignOut: () -> Unit, vm: ShoppingViewModel = viewModel()) {
    val items by vm.items.collectAsState()
    val hideBought by vm.hideBought.collectAsState()
    val error by vm.error.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); vm.error.value = null }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add item") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { padding ->
        val all = items.orEmpty()
        val boughtCount = all.count { it.bought }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Header(
                    bought = boughtCount,
                    total = all.size,
                    menuOpen = menuOpen,
                    onMenu = { menuOpen = it },
                    hideBought = hideBought,
                    onToggleHide = { vm.hideBought.value = !hideBought },
                    onResetTicks = vm::resetTicks,
                    onClearBought = vm::clearBought,
                    onSignOut = onSignOut,
                )
            }
            Sections.all.forEach { section ->
                val sectionItems = all.filter { Sections.byName(it.section) == section }
                if (sectionItems.isEmpty()) return@forEach
                val visible = if (hideBought) sectionItems.filterNot { it.bought } else sectionItems
                item(key = section.name) {
                    SectionCard(
                        section = section,
                        items = visible,
                        done = sectionItems.count { it.bought },
                        total = sectionItems.size,
                        expanded = expandedSections[section.name] == true,
                        onToggleExpanded = { expandedSections[section.name] = expandedSections[section.name] != true },
                        onToggle = vm::toggle,
                        onDelete = vm::delete,
                    )
                }
            }
            if (items != null && all.isEmpty()) {
                item {
                    Text(
                        "The list is empty. Tap Add item to start one.",
                        Modifier.fillMaxWidth().padding(32.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }

    if (showAdd) {
        AddItemSheet(
            onDismiss = { showAdd = false },
            onAdd = { name, section -> vm.add(name, section) },
        )
    }
}

@Composable
private fun Header(
    bought: Int,
    total: Int,
    menuOpen: Boolean,
    onMenu: (Boolean) -> Unit,
    hideBought: Boolean,
    onToggleHide: () -> Unit,
    onResetTicks: () -> Unit,
    onClearBought: () -> Unit,
    onSignOut: () -> Unit,
) {
    val progress by animateFloatAsState(if (total == 0) 0f else bought.toFloat() / total, label = "progress")
    Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Shopping", style = MaterialTheme.typography.headlineLarge)
                Text(
                    if (total == 0) "Nothing on the list" else "$bought of $total in the trolley",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { onMenu(true) }) { Icon(Icons.Rounded.MoreVert, "More") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                    DropdownMenuItem(
                        text = { Text(if (hideBought) "Show picked-up items" else "Hide picked-up items") },
                        onClick = { onToggleHide(); onMenu(false) },
                    )
                    DropdownMenuItem(text = { Text("Untick everything") }, onClick = { onResetTicks(); onMenu(false) })
                    DropdownMenuItem(text = { Text("Remove picked-up items") }, onClick = { onClearBought(); onMenu(false) })
                    DropdownMenuItem(text = { Text("Sign out") }, onClick = { onSignOut(); onMenu(false) })
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun SectionCard(
    section: Section,
    items: List<ShoppingItem>,
    done: Int,
    total: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(section.color.copy(alpha = 0.55f))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggleExpanded).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).background(Color.White.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(section.emoji, fontSize = 20.sp) }
            Spacer(Modifier.width(12.dp))
            Text(section.name, style = MaterialTheme.typography.titleLarge, color = Ink, modifier = Modifier.weight(1f))
            Text(
                "$done/$total",
                Modifier
                    .background(Color.White.copy(alpha = 0.7f), CircleShape)
                    .border(2.dp, if (done > 0) Color(0xFFE53935) else Color.Transparent, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Ink,
            )
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = Ink,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
                items.forEach { item ->
                    androidx.compose.runtime.key(item.id) {
                        ItemRow(item, onToggle = { onToggle(item) }, onDelete = { onDelete(item) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemRow(item: ShoppingItem, onToggle: () -> Unit, onDelete: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) { onDelete(); true } else false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFB4A2)).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Rounded.Delete, "Delete", tint = Ink) }
        },
    ) {
        val bg by animateColorAsState(
            if (!item.bought) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f), label = "bg",
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bg)
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PastelCheck(checked = !item.bought)
            Spacer(Modifier.width(14.dp))
            Text(
                item.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = if (!item.bought) Ink.copy(alpha = 0.45f) else Ink,
                textDecoration = if (!item.bought) TextDecoration.LineThrough else null,
            )
            item.addedBy?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun PastelCheck(checked: Boolean) {
    val fill by animateColorAsState(if (checked) MaterialTheme.colorScheme.secondary else Color.Transparent, label = "fill")
    Box(
        Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(fill)
            .border(2.dp, if (checked) MaterialTheme.colorScheme.secondary else Ink.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, "Bought", tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddItemSheet(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var section by remember { mutableStateOf(Sections.all.first().name) }
    val submit = {
        if (name.isNotBlank()) { onAdd(name, section); name = ""; onDismiss() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Add to the list", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text("Section", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Sections.all.forEach { s ->
                    FilterChip(
                        selected = section == s.name,
                        onClick = { section = s.name },
                        label = { Text("${s.emoji} ${s.name}") },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { submit() },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Add", fontWeight = FontWeight.Bold) }
        }
    }
}
