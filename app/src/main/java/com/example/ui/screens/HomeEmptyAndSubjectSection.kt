package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AttemptEntity
import com.example.data.PaperEntity
import com.example.ui.MainViewModel
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteScrollState
import com.example.ui.theme.ExamTheme
import com.example.util.FolderPathHelper

@Composable
internal fun EmptyStateView(
    savedPapers: List<PaperEntity>,
    allAttempts: List<AttemptEntity>,
    onPasteClick: () -> Unit,
    onPickFile: () -> Unit,
    onOpenSavedPapers: () -> Unit,
    onLoadSample: (Int) -> Unit,
    onOpenSubject: (String) -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val savedPapersCount = savedPapers.size
    val emptyStateScroll = rememberRouteScrollState(memory = scrollMemory, routeKey = "home_empty_state")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(emptyStateScroll)
            .padding(vertical = tokens.spacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (savedPapersCount > 0) Arrangement.Top else Arrangement.Center
    ) {
        if (savedPapersCount > 0) {
            SubjectDashboard(
                savedPapers = savedPapers,
                allAttempts = allAttempts,
                onOpenSubject = onOpenSubject
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        Surface(
            shape = CircleShape,
            color = colors.tealLight,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Quiz,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Welcome to ExamSet",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.inkBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Create new MCQ question sets or choose from your saved exam folders above.",
            fontSize = 13.sp,
            color = colors.muted,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Primary Action Row: Add / Paste & Add File
        Row(
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPasteClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.navyBanner,
                    contentColor = colors.navyBannerText
                ),
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier
                    .heightIn(min = tokens.minTouchTarget)
                    .testTag("empty_state_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create / Paste Set", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onPickFile,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                border = BorderStroke(1.dp, colors.border),
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier
                    .heightIn(min = tokens.minTouchTarget)
                    .testTag("empty_state_file_button")
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add File")
            }
        }

        // If saved papers exist, offer direct access
        if (savedPapersCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSavedPapers,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier
                    .heightIn(min = tokens.minTouchTarget)
                    .testTag("empty_state_saved_papers_button")
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(6.dp))
                Text("View All Question Sets ($savedPapersCount)", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Multilingual & Multi-Format Sample options for convenience
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacingMd)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { onLoadSample(0) }, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Science (EN)", color = colors.teal, fontSize = 12.sp)
            }

            TextButton(onClick = { onLoadSample(1) }, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hindi (HI)", color = colors.teal, fontSize = 12.sp)
            }

            TextButton(onClick = { onLoadSample(2) }, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Korean (KO)", color = colors.teal, fontSize = 12.sp)
            }

            TextButton(onClick = { onLoadSample(3) }, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Genetics (EN)", color = colors.teal, fontSize = 12.sp)
            }

            TextButton(onClick = { onLoadSample(4) }, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Multi-Pattern (EN)", color = colors.teal, fontSize = 12.sp)
            }
        }
    }
}

enum class DashboardSortOption(val label: String) {
    RECENT("Recent Usage"),
    MOST_SETS("Most Sets"),
    MOST_ATTEMPTS("Most Attempts"),
    ALPHABETICAL("A - Z")
}

data class SubjectStat(
    val name: String,
    val setCount: Int,
    val attemptCount: Int,
    val latestTimestamp: Long,
    val topics: Set<String>
)

@Composable
fun SubjectDashboard(
    savedPapers: List<PaperEntity>,
    allAttempts: List<AttemptEntity>,
    onOpenSubject: (String) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var searchQuery by remember { mutableStateOf("") }
    var selectedSort by remember { mutableStateOf(DashboardSortOption.RECENT) }

    val rawStats = remember(savedPapers, allAttempts) {
        savedPapers.groupBy { it.subject.trim().lowercase() }.map { (_, papers) ->
            val paperIds = papers.map { it.id }.toSet()
            val attempts = allAttempts.filter { it.paperId in paperIds }
            val latestPaperTime = papers.maxOfOrNull { it.updatedAt } ?: 0L
            val latestAttemptTime = attempts.maxOfOrNull { it.createdAt } ?: 0L
            val latestTime = maxOf(latestPaperTime, latestAttemptTime)
            val topicList = papers.map { it.topic.trim() }.filter { it.isNotBlank() }.toSet()

            SubjectStat(
                name = papers.first().subject.trim(),
                setCount = papers.size,
                attemptCount = attempts.size,
                latestTimestamp = latestTime,
                topics = topicList
            )
        }
    }

    val filteredStats = remember(rawStats, searchQuery, selectedSort) {
        val filtered = if (searchQuery.isBlank()) {
            rawStats
        } else {
            val q = searchQuery.trim().lowercase()
            rawStats.filter { stat ->
                stat.name.lowercase().contains(q) ||
                stat.topics.any { it.lowercase().contains(q) }
            }
        }

        when (selectedSort) {
            DashboardSortOption.RECENT -> filtered.sortedByDescending { it.latestTimestamp }
            DashboardSortOption.MOST_SETS -> filtered.sortedByDescending { it.setCount }
            DashboardSortOption.MOST_ATTEMPTS -> filtered.sortedByDescending { it.attemptCount }
            DashboardSortOption.ALPHABETICAL -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Section Header with count badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Subject Overview",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.tealLight
                ) {
                    Text(
                        text = "${rawStats.size} Folders",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Tap to open",
                fontSize = 11.5.sp,
                color = colors.muted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar for finding exam folders
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Search folders...",
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    color = colors.muted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("dashboard_search_bar")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter and Sort Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardSortOption.values().forEach { option ->
                val selected = selectedSort == option
                FilterChip(
                    selected = selected,
                    onClick = { selectedSort = option },
                    label = { Text(option.label, fontSize = 11.5.sp) },
                    leadingIcon = {
                        val icon = when (option) {
                            DashboardSortOption.RECENT -> Icons.Default.Schedule
                            DashboardSortOption.MOST_SETS -> Icons.AutoMirrored.Filled.MenuBook
                            DashboardSortOption.MOST_ATTEMPTS -> Icons.AutoMirrored.Filled.TrendingUp
                            DashboardSortOption.ALPHABETICAL -> Icons.Default.SortByAlpha
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.tealLight,
                        selectedLabelColor = colors.teal,
                        selectedLeadingIconColor = colors.teal
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredStats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No folders match \"$searchQuery\"",
                        fontSize = 13.sp,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text("Clear Search", color = colors.teal, fontSize = 12.sp)
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                items(filteredStats, key = { it.name }) { stat ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        shape = RoundedCornerShape(tokens.cardRadius),
                        modifier = Modifier
                            .width(170.dp)
                            .clickable { onOpenSubject(stat.name) }
                            .testTag("subject_folder_${stat.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = tokens.cardPaddingHorizontal,
                                vertical = tokens.cardPaddingVertical
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.tealLight,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = null,
                                            tint = colors.teal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open Folder",
                                    tint = colors.teal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = FolderPathHelper.formatDisplayPath(stat.name),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = colors.muted, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${stat.setCount} Sets", fontSize = 12.sp, color = colors.muted)
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = colors.muted, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${stat.attemptCount} Attempts", fontSize = 12.sp, color = colors.muted)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.tealLight.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Open Folder",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.teal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoPaperPlaceholder(
    title: String,
    onBrowseFolders: () -> Unit,
    onGoToCreator: () -> Unit,
    lastOpenedPaper: PaperEntity? = null,
    onOpenLastPaper: ((PaperEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(tokens.spacingLg),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
            border = tokens.cardBorderStroke(colors),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Assignment,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No Active Assessment Loaded",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "To use the $title, choose your last opened question set or select an assessment in Folders & Library.",
                    fontSize = 12.sp,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center
                )

                if (lastOpenedPaper != null && onOpenLastPaper != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Last Opened Assessment:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.muted
                                )
                                Text(
                                    text = lastOpenedPaper.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenLastPaper(lastOpenedPaper) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open Set", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onBrowseFolders,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navyBanner,
                            contentColor = colors.navyBannerText
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Browse Library",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = onGoToCreator,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                        border = BorderStroke(1.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Exam Tools",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopBarStudyTimerChip(
    viewModel: MainViewModel,
    isExamRunning: Boolean,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    val todayTestSeconds by viewModel.todayTestSeconds.collectAsStateWithLifecycle()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isExamRunning) colors.tealLight else colors.surfaceVariant,
        border = BorderStroke(0.8.dp, if (isExamRunning) colors.teal else colors.border),
        modifier = Modifier
            .padding(end = 2.dp)
            .testTag("topbar_today_analytics_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "Today Study Timer & Historical Analysis",
                tint = if (isExamRunning) colors.teal else colors.inkBold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            val tH = todayTestSeconds / 3600
            val tM = (todayTestSeconds % 3600) / 60
            val tS = todayTestSeconds % 60
            val formattedTime = if (tH > 0) {
                String.format(java.util.Locale.US, "%02d:%02d:%02d", tH, tM, tS)
            } else {
                String.format(java.util.Locale.US, "%02d:%02d", tM, tS)
            }
            Text(
                text = formattedTime,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isExamRunning) colors.tealDark else colors.inkBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun PaperLoadingPlaceholder(title: String) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(tokens.spacingLg),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
            border = tokens.cardBorderStroke(colors),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    color = colors.teal,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "Loading $title...",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Text(
                    text = "Preparing question set",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
            }
        }
    }
}
