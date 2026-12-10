package com.example.ui.screens.pdfstudio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StudyDocumentGeometry
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.contrastOn
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Chunk 4B compact floating page indicator (`14 / 128`) replacing the permanently mounted
 * full-width scrubber. Tapping expands a compact page navigator with slider, First/Last,
 * direct numeric entry, chapter context, and automatic idle collapse.
 */
@Composable
internal fun PdfStudioFloatingPageHud(
    currentPage: Int,
    pageCount: Int,
    chapterTitle: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onJumpToPage: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pillVisible: Boolean = true,
    alignEnd: Boolean = false
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val charcoal = LocalPdfReaderTokens.current

    val safePageCount = pageCount.coerceAtLeast(1)
    val safePage = currentPage.coerceIn(0, safePageCount - 1)
    var pageInput by remember(safePage, expanded) { mutableStateOf((safePage + 1).toString()) }
    var inputError by remember(expanded) { mutableStateOf<String?>(null) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(expanded, interactionNonce) {
        if (expanded) {
            delay(8500L)
            onExpandedChange(false)
        }
    }

    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = charcoal.surfaceElevated.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, charcoal.border),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .widthIn(min = 264.dp, max = 380.dp)
                    .fillMaxWidth()
                    .testTag("pdf_floating_page_hud_expanded")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Page ${safePage + 1} / $safePageCount",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = charcoal.textPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.testTag("pdf_floating_page_hud_title")
                            )
                            if (!chapterTitle.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = charcoal.accentWarmYellow,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = chapterTitle,
                                        fontSize = 11.sp,
                                        color = charcoal.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("pdf_floating_page_hud_chapter")
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onExpandedChange(false) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_floating_page_hud_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Collapse page navigator",
                                tint = charcoal.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (safePageCount > 1) {
                        Slider(
                            value = safePage.toFloat(),
                            onValueChange = { nextVal ->
                                interactionNonce++
                                val target = nextVal.roundToInt().coerceIn(0, safePageCount - 1)
                                if (target != safePage) {
                                    onJumpToPage(target, false)
                                }
                            },
                            valueRange = 0f..(safePageCount - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = charcoal.accentAmber,
                                activeTrackColor = charcoal.accentAmber,
                                inactiveTrackColor = charcoal.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_floating_page_hud_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                interactionNonce++
                                onJumpToPage(0, true)
                                onExpandedChange(false)
                            },
                            enabled = safePage > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_first_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FirstPage,
                                contentDescription = "First page",
                                tint = if (safePage > 0) charcoal.textPrimary else charcoal.disabled
                            )
                        }
                        IconButton(
                            onClick = {
                                interactionNonce++
                                onJumpToPage((safePage - 1).coerceAtLeast(0), true)
                            },
                            enabled = safePage > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_prev_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous page",
                                tint = if (safePage > 0) charcoal.textPrimary else charcoal.disabled
                            )
                        }
                        IconButton(
                            onClick = {
                                interactionNonce++
                                onJumpToPage((safePage + 1).coerceAtMost(safePageCount - 1), true)
                            },
                            enabled = safePage < safePageCount - 1,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_next_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next page",
                                tint = if (safePage < safePageCount - 1) charcoal.textPrimary else charcoal.disabled
                            )
                        }
                        IconButton(
                            onClick = {
                                interactionNonce++
                                onJumpToPage(safePageCount - 1, true)
                                onExpandedChange(false)
                            },
                            enabled = safePage < safePageCount - 1,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_last_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LastPage,
                                contentDescription = "Last page",
                                tint = if (safePage < safePageCount - 1) charcoal.textPrimary else charcoal.disabled
                            )
                        }
                    }

                    val submitDirectPage = {
                        interactionNonce++
                        when (val parsed = StudyDocumentGeometry.validateDirectPageInput(pageInput, safePageCount)) {
                            is StudyDocumentGeometry.DirectPageParseResult.Valid -> {
                                inputError = null
                                onJumpToPage(parsed.zeroBasedPage, true)
                                onExpandedChange(false)
                            }
                            is StudyDocumentGeometry.DirectPageParseResult.Invalid -> {
                                inputError = parsed.errorMessage
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = {
                                interactionNonce++
                                pageInput = it
                                inputError = null
                            },
                            placeholder = { Text("1–$safePageCount", fontSize = 12.sp) },
                            singleLine = true,
                            isError = inputError != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { submitDirectPage() }),
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = charcoal.textPrimary,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_floating_page_input")
                        )
                        Button(
                            onClick = submitDirectPage,
                            colors = ButtonDefaults.buttonColors(containerColor = charcoal.accentAmber),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_floating_page_go_btn")
                        ) {
                            Text(
                                text = "Go",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = contrastOn(charcoal.accentAmber)
                            )
                        }
                    }

                    if (inputError != null) {
                        Text(
                            text = inputError ?: "",
                            fontSize = 11.sp,
                            color = colors.red,
                            modifier = Modifier.testTag("pdf_floating_page_error")
                        )
                    }
                }
            }
        }

        // Compact 24dp Visual Pill (`14 / 128`) inside accessible 48dp touch container; auto-fades after idle
        AnimatedVisibility(
            visible = expanded || pillVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = if (expanded) "Collapse page navigator" else "Open page navigator"
                    ) {
                        onExpandedChange(!expanded)
                    }
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = "Page ${safePage + 1} of $safePageCount. Tap to open page navigator"
                    }
                    .testTag("pdf_floating_page_hud_pill")
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = charcoal.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (expanded) charcoal.accentAmber else charcoal.border
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier.height(24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${safePage + 1}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (expanded) charcoal.accentWarmYellow else charcoal.textPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.testTag("pdf_floating_page_hud_pill_num")
                        )
                        Text(
                            text = "/ $safePageCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = charcoal.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        if (!chapterTitle.isNullOrBlank() && !expanded) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "• $chapterTitle",
                                fontSize = 11.sp,
                                color = charcoal.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
