package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.ui.theme.ExamTheme

@Composable
internal fun MasterLoadingState(modifier: Modifier = Modifier) {
    val colors = ExamTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(0.8.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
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
                    text = "Loading Question Set...",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Text(
                    text = "Preparing questions, options, and answer keys",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
            }
        }
    }
}

@Composable
internal fun MasterEmptyState(
    lastOpenedPaper: PaperEntity?,
    onOpenLastPaper: (PaperEntity) -> Unit,
    onBrowseLibrary: () -> Unit,
    onCreateNewSet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(0.8.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.ListAlt,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No Questions in Master View",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select a saved question set in Folders & Library or import exam files in Exam Tools to begin editing.",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
                lastOpenedPaper?.let { prevPaper ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onOpenLastPaper(prevPaper) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("master_open_last_paper_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open Previous Set",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onBrowseLibrary,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("master_browse_library_button")
                    ) {
                        Icon(Icons.Default.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primaryButtonText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse Question Library", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primaryButtonText)
                    }
                    OutlinedButton(
                        onClick = onCreateNewSet,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("master_create_set_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkBold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create New Question Set", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MasterFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    accentColor: Color? = null
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val activeBg = accentColor ?: colors.teal
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(tokens.pillRadius),
        color = if (isSelected) activeBg else colors.surfaceVariant,
        border = BorderStroke(tokens.cardBorderWidth, if (isSelected) (accentColor ?: colors.tealDark) else colors.border)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) com.example.ui.theme.contrastOn(activeBg) else (accentColor ?: colors.inkBold)
            )
        }
    }
}

@Composable
internal fun BoxScope.MasterFloatingEditBar(
    changedCount: Int,
    onOpenPalette: () -> Unit,
    onDiscard: () -> Unit,
    onDoneOrReview: () -> Unit
) {
    val colors = ExamTheme.colors
    Surface(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("floating_edit_bar"),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.2.dp, if (changedCount > 0) colors.teal else colors.border),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            if (changedCount > 0) colors.teal.copy(alpha = 0.2f) else colors.surfaceVariant,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = if (changedCount > 0) colors.teal else colors.muted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (changedCount == 0) "Editing Mode" else "$changedCount Modified",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (changedCount > 0) colors.teal else colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = if (changedCount == 0) "Tap cards to edit" else "Tap review to save",
                        fontSize = 10.sp,
                        color = colors.muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Right: Quick Palette jumper, Discard, Done/Review
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenPalette,
                    modifier = Modifier.size(48.dp).testTag("floating_edit_palette_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = "Question Palette",
                        tint = colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (changedCount > 0) {
                    TextButton(
                        onClick = onDiscard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("floating_discard_button")
                    ) {
                        Text("Discard", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.red, maxLines = 1, softWrap = false)
                    }
                }

                Button(
                    onClick = onDoneOrReview,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("floating_review_save_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (changedCount > 0) "Review ($changedCount)" else "Done",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.MasterFloatingActionsDock(
    visible: Boolean,
    filteredCount: Int,
    onOpenPalette: () -> Unit,
    onEnterEditMode: () -> Unit,
    onScrollToTop: () -> Unit
) {
    val colors = ExamTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .testTag("floating_master_actions_bar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Question Palette Jumper Button
                Surface(
                    onClick = onOpenPalette,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.teal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("floating_open_palette_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Question Palette",
                            tint = colors.teal,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Palette ($filteredCount)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark
                        )
                    }
                }

                // 2. Edit Set Action
                Surface(
                    onClick = onEnterEditMode,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("floating_edit_set_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Set",
                            tint = colors.inkBold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edit Set",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                    }
                }

                // 3. Quick Scroll to Top Action
                IconButton(
                    onClick = onScrollToTop,
                    modifier = Modifier.size(48.dp).testTag("floating_scroll_to_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Scroll to top",
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
