package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.ui.LibraryIndexState
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe
import com.example.util.ExamNumberGenerator
import java.util.Locale

@Composable
internal fun FolderSidebarTreePane(
    activeFolderId: String,
    folders: List<FolderItem>,
    totalPapersCount: Int,
    libraryIndex: LibraryIndexState,
    onSelectFolder: (String) -> Unit,
    onCreateFolder: (parent: FolderItem?) -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var treeQuery by rememberSaveable { mutableStateOf("") }
    val allNodes = remember(folders) { flattenFolderHierarchy(folders) }
    val visibleNodes = remember(allNodes, treeQuery) {
        if (treeQuery.isBlank()) allNodes
        else {
            val q = treeQuery.trim().lowercase(Locale.getDefault())
            allNodes.filter {
                it.folder.name.lowercase(Locale.getDefault()).contains(q) ||
                    it.fullPath.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }
    val sidebarKeys = remember(visibleNodes, treeQuery) {
        buildList {
            if (treeQuery.isBlank()) add("sidebar_all")
            visibleNodes.forEach { add("sidebar_${it.folder.id}") }
        }
    }
    val sidebarListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "folders_sidebar",
        itemKeys = sidebarKeys,
        filterSignature = treeQuery
    )

    Surface(
        color = colors.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Library Tree",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "${folders.size} Folders",
                        fontSize = 11.sp,
                        color = colors.inkMuted
                    )
                }
                IconButton(
                    onClick = { onCreateFolder(null) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sidebar_new_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = "New Top-Level Folder",
                        tint = colors.teal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (folders.size > 4) {
                OutlinedTextField(
                    value = treeQuery,
                    onValueChange = { treeQuery = it },
                    placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Filter folders...", fontSizeSp = 12f) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkMuted) },
                    trailingIcon = {
                        if (treeQuery.isNotEmpty()) {
                            IconButton(onClick = { treeQuery = "" }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear filter", modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                )
            }

            HorizontalDivider(color = colors.borderLight)

            LazyColumn(
                state = sidebarListState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                if (treeQuery.isBlank()) {
                    item(key = "sidebar_all") {
                        val isSelected = activeFolderId == "all"
                        Surface(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            color = if (isSelected) colors.tealLight else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSelectFolder("all") }
                                .testTag("sidebar_root_all")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.tealDark else colors.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "All Folders",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) colors.tealDark else colors.inkBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant
                                ) {
                                    Text(
                                        text = "$totalPapersCount",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkMuted,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                items(visibleNodes, key = { "sidebar_${it.folder.id}" }) { node ->
                    val isSelected = activeFolderId == node.folder.id
                    val nodeColor = parseHexColorSafe(node.folder.color)
                    val totalSets = libraryIndex.folderTotalCounts[node.folder.id] ?: 0
                    val indent = (node.depth.coerceAtMost(4) * 14).dp
                    Surface(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = if (isSelected) colors.tealLight else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indent)
                            .heightIn(min = 48.dp)
                            .clickable { onSelectFolder(node.folder.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (node.depth > 0) {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(nodeColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = node.folder.name,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.tealDark else colors.inkBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (totalSets > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$totalSets",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) colors.tealDark else colors.inkMuted
                                )
                            }
                            IconButton(
                                onClick = { onCreateFolder(node.folder) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add subfolder under ${node.folder.name}",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Segregation Group Header
 */
@Composable
internal fun SegregationGroupHeader(
    title: String,
    count: Int,
    icon: ImageVector,
    color: Color
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(tokens.cardBorderWidth, color.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = color.copy(alpha = 0.18f)
            ) {
                Text(
                    text = "$count ${if (count == 1) "Paper" else "Papers"}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Categorizes a paper into UPSC/Competitive stage or paper type.
 */
internal fun getStageCategory(paper: PaperEntity): String {
    val combined = "${paper.title} ${paper.subject} ${paper.topic}".lowercase()
    return when {
        "csat" in combined || "paper 2" in combined || "paper ii" in combined -> "CSAT / Paper II"
        "gs 1" in combined || "gs-1" in combined || "gs i" in combined || "general studies 1" in combined || "general studies i" in combined -> "GS Paper I"
        "gs 2" in combined || "gs-2" in combined || "gs ii" in combined || "general studies 2" in combined -> "GS Paper II"
        "gs 3" in combined || "gs-3" in combined || "gs iii" in combined || "general studies 3" in combined -> "GS Paper III"
        "gs 4" in combined || "gs-4" in combined || "gs iv" in combined || "ethics" in combined -> "GS Paper IV (Ethics)"
        "prelim" in combined || ("pre" in combined && "cse" in combined) -> "Prelims General"
        "mains" in combined || ("main" in combined && "cse" in combined) -> "Mains Core"
        "reasoning" in combined || "logic" in combined || "aptitude" in combined -> "Reasoning & Mental Ability"
        "history" in combined || "polity" in combined || "geography" in combined || "economy" in combined -> "Core Subject Paper"
        paper.subject.isNotBlank() && !paper.subject.equals("General", ignoreCase = true) -> paper.subject
        else -> "General / Mixed Sets"
    }
}

/**
 * Normalizes set numbers into structured 2-digit series (Set 01, Set 02, etc.).
 */
internal fun getSetSeriesCategory(paper: PaperEntity): String {
    val clean = ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber)
    return "$clean Series"
}

internal data class FlattenedFolderNode(
    val folder: FolderItem,
    val depth: Int,
    val fullPath: String
)

internal fun flattenFolderHierarchy(folders: List<FolderItem>): List<FlattenedFolderNode> {
    val result = mutableListOf<FlattenedFolderNode>()
    val visited = mutableSetOf<String>()
    fun traverse(parentId: String?, currentDepth: Int, currentPathPrefix: String) {
        val children = folders.filter { it.parentId == parentId }
        for (child in children) {
            if (!visited.add(child.id)) continue
            val path = if (currentPathPrefix.isEmpty()) child.name else "$currentPathPrefix > ${child.name}"
            result.add(FlattenedFolderNode(child, currentDepth, path))
            if (currentDepth < 25) {
                traverse(child.id, currentDepth + 1, path)
            }
        }
    }
    traverse(null, 0, "")
    // Any remaining folders not visited (e.g. cycle or orphaned parentId)
    for (f in folders) {
        if (visited.add(f.id)) {
            result.add(FlattenedFolderNode(f, 0, f.name))
        }
    }
    return result
}
