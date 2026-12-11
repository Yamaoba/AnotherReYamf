package com.mja.reyamf.manager.ui.applist

import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.mja.reyamf.R
import com.mja.reyamf.common.model.AppInfo
import com.mja.reyamf.xposed.utils.componentName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    isLoading: Boolean,
    users: List<Pair<Int, String>>,
    selectedUserId: Int,
    onUserSelected: (Int) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var isPinned by remember { mutableStateOf(false) }
    var isMaximized by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        visible = true
    }

    // New search or user tab always starts back on the first page.
    LaunchedEffect(searchQuery, selectedUserId) {
        currentPage = 0
    }

    val context = LocalContext.current
    val pm = context.packageManager
    // SnapshotStateList equals itself, so remember(apps) never sees new items.
    // Size changes as each user chunk arrives; always keep the open tab's user.
    val appCount = apps.size
    val filteredApps = remember(appCount, searchQuery, selectedUserId) {
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        val labeled = apps
            .filter { it.userId == selectedUserId }
            .map { it to it.activityInfo.loadLabel(pm).toString() }
        val query = searchQuery.trim()
        val matched = if (query.isEmpty()) {
            labeled
        } else {
            labeled.filter { (app, label) ->
                label.contains(query, ignoreCase = true) ||
                    app.activityInfo.packageName.contains(query, ignoreCase = true)
            }
        }
        matched.sortedWith(compareBy(collator) { it.second }).map { it.first }
    }

    // Pagination like the screenshot: 6 columns x 7 rows = 42 apps per page,
    // with dots below the grid instead of a scrolling list.
    val pageSize = 42
    val pageCount = maxOf(1, (filteredApps.size + pageSize - 1) / pageSize)
    val safePage = currentPage.coerceIn(0, pageCount - 1)
    val pageApps = filteredApps.subList(
        safePage * pageSize,
        minOf((safePage + 1) * pageSize, filteredApps.size)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isPinned) onDismiss() }
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.85f),
            exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.85f)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isMaximized) 0.dp else 16.dp, vertical = if (isMaximized) 0.dp else 24.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Sidebar header, like the screenshot: title + pin / maximize / close.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sidebar",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { isPinned = !isPinned }) {
                            Text(if (isPinned) "Pinned" else "Pin")
                        }
                        TextButton(onClick = { isMaximized = !isMaximized }) {
                            Text(if (isMaximized) "Restore" else "Max")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Clear, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (users.size > 1) 8.dp else 0.dp),
                            placeholder = { Text(LocalContext.current.getString(android.R.string.search_go)) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (users.size > 1) {
                            var userMenuExpanded by remember { mutableStateOf(false) }
                            val currentUserName = users.firstOrNull { it.first == selectedUserId }?.second ?: "User $selectedUserId"

                            Box {
                                TextButton(onClick = { userMenuExpanded = true }) {
                                    Text(currentUserName)
                                }
                                DropdownMenu(
                                    expanded = userMenuExpanded,
                                    onDismissRequest = { userMenuExpanded = false }
                                ) {
                                    users.forEach { (id, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name) },
                                            onClick = {
                                                onUserSelected(id)
                                                userMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pageApps, key = { "${it.userId}_${it.activityInfo.componentName.flattenToString()}" }) { appInfo ->
                            AppGridItem(
                                appInfo = appInfo,
                                onClick = { onAppClick(appInfo) },
                                onLongClick = { onAppLongClick(appInfo) }
                            )
                        }
                    }

                    // Page dots + back / forward, like the screenshot. Hidden
                    // when everything fits on one page.
                    if (pageCount > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { if (safePage > 0) currentPage = safePage - 1 },
                                enabled = safePage > 0
                            ) {
                                Text("‹")
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(pageCount) { index ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (index == safePage) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .clickable { currentPage = index }
                                    )
                                }
                            }
                            TextButton(
                                onClick = { if (safePage < pageCount - 1) currentPage = safePage + 1 },
                                enabled = safePage < pageCount - 1
                            ) {
                                Text("›")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
    appInfo: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    var iconDrawable by remember(appInfo) { mutableStateOf<Drawable?>(null) }
    var label by remember(appInfo) { mutableStateOf("") }

    LaunchedEffect(appInfo) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            iconDrawable = try {
                pm.getActivityIcon(appInfo.activityInfo.componentName)
            } catch (e: PackageManager.NameNotFoundException) {
                ContextCompat.getDrawable(context, R.drawable.work_icon)
            }
            label = appInfo.activityInfo.loadLabel(pm).toString()
        }
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val bitmap = remember(iconDrawable) {
            iconDrawable?.toBitmap(50.dpToPx(context), 50.dpToPx(context))?.asImageBitmap()
        }

        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                modifier = Modifier.size(50.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun Int.dpToPx(context: android.content.Context): Int {
    return (this * context.resources.displayMetrics.density).toInt()
}
