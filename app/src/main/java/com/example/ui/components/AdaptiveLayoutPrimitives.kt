package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamTheme

/**
 * Editorial 2-line constructed prompt header: uppercase kicker followed cleanly
 * on the next line by a crisp status/type badge so high DPI, narrow split windows,
 * or wide fonts (e.g. JetBrains Mono / Plus Jakarta Sans) never wrap badge text
 * onto awkward vertical fragments.
 */
@Composable
fun AdaptivePromptHeader(
    kickerTitle: String,
    badgeText: String,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    modifier: Modifier = Modifier,
    badgeBorderColor: Color? = badgeContentColor.copy(alpha = 0.4f),
    kickerColor: Color = ExamTheme.colors.inkMuted,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val tokens = ExamTheme.tokens
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                leadingIcon()
                Text(
                    text = kickerTitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = kickerColor,
                    letterSpacing = 0.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = kickerTitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = kickerColor,
                letterSpacing = 0.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(tokens.pillRadius),
            color = badgeContainerColor,
            border = badgeBorderColor?.let { BorderStroke(0.5.dp, it) }
        ) {
            Text(
                text = badgeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeContentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

/**
 * Single-line text placeholder that guarantees zero 2-line placeholder wrapping
 * and zero vertical height collapse on focus across all fontScale/DPI settings.
 */
@Composable
fun SingleLineEllipsizedPlaceholder(
    text: String,
    fontSizeSp: Float = 12f,
    color: Color = ExamTheme.colors.inkMuted
) {
    Text(
        text = text,
        fontSize = fontSizeSp.sp,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Reusable single-line search bar with stable minimum height (56.dp),
 * single-line ellipsized placeholder, and accessible 48.dp clear button.
 */
@Composable
fun AdaptiveSingleLineSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier,
    clearContentDescription: String = "Clear search",
    leadingContentDescription: String? = "Search",
    colors: TextFieldColors? = null
) {
    val palette = ExamTheme.colors
    val tokens = ExamTheme.tokens
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { SingleLineEllipsizedPlaceholder(text = placeholderText) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = leadingContentDescription,
                tint = palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = if (value.isNotBlank()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(tokens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = clearContentDescription,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(tokens.controlRadius),
        colors = colors ?: OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.teal,
            unfocusedBorderColor = palette.border,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    )
}
