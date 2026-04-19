package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CommuteColors {
    val Background = Color(0xFFF2F2F7)
    val Card = Color(0xFFFFFFFF)
    val Primary = Color(0xFF007AFF)
    val Success = Color(0xFF34C759)
    val Warning = Color(0xFFFF9500)
    val Danger = Color(0xFFFF3B30)
    val TextMain = Color(0xFF000000)
    val TextSecondary = Color(0xFF8A8A8E)
    val TextMuted = Color(0xFFC7C7CC)
    val Divider = Color(0x143C3C43)
    val Line = Color(0xFFE5E5EA)
    val Shadow = Color(0x0A000000)
}

enum class CommuteChipTone {
    Primary,
    Success,
    Warning,
    Danger,
    Neutral,
}

@Composable
fun CommutePage(
    paddingValues: PaddingValues,
    contentPadding: PaddingValues = PaddingValues(top = 36.dp, bottom = 54.dp, start = 20.dp, end = 20.dp),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CommuteColors.Background)
            .padding(paddingValues),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
fun CommutePageHeader(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeTone: CommuteChipTone = CommuteChipTone.Primary,
) {
    Text(
        text = subtitle,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = CommuteColors.TextSecondary,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = CommuteColors.TextMain,
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            CommuteStatusChip(text = badgeText, tone = badgeTone)
        }
    }
}

@Composable
fun CommuteStatusChip(
    text: String,
    tone: CommuteChipTone,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor) = when (tone) {
        CommuteChipTone.Primary -> CommuteColors.Primary.copy(alpha = 0.12f) to CommuteColors.Primary
        CommuteChipTone.Success -> CommuteColors.Success.copy(alpha = 0.14f) to CommuteColors.Success
        CommuteChipTone.Warning -> CommuteColors.Warning.copy(alpha = 0.16f) to CommuteColors.Warning
        CommuteChipTone.Danger -> CommuteColors.Danger.copy(alpha = 0.14f) to CommuteColors.Danger
        CommuteChipTone.Neutral -> CommuteColors.Line to CommuteColors.TextSecondary
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}

@Composable
fun CommuteCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    backgroundBrush: Brush? = null,
    backgroundColor: Color = CommuteColors.Card,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardModifier = modifier
        .shadow(16.dp, shape, spotColor = CommuteColors.Shadow)

    Box(
        modifier = if (backgroundBrush != null) {
            cardModifier.background(brush = backgroundBrush, shape = shape)
        } else {
            cardModifier.background(color = backgroundColor, shape = shape)
        },
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun CommuteSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = CommuteColors.TextSecondary,
    )
}

@Composable
fun CommuteMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    CommuteCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CommuteColors.TextSecondary)
        Text(value, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
fun CommuteGroupRow(
    label: String,
    valueText: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 16.sp, color = CommuteColors.TextMain)
        Spacer(modifier = Modifier.weight(1f))
        when {
            trailing != null -> trailing()
            valueText != null -> {
                Text(valueText, fontSize = 16.sp, color = CommuteColors.TextSecondary)
                if (showChevron) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = CommuteColors.TextMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun CommuteGroupCard(content: @Composable ColumnScope.() -> Unit) {
    CommuteCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp), content = content)
    }
}

@Composable
fun CommuteGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 12.dp),
        thickness = 1.dp,
        color = CommuteColors.Divider,
    )
}

@Composable
fun CommuteTimelineDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun CommuteTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val isFocused = interactionSource.collectIsFocusedAsState().value
    val inputShape = RoundedCornerShape(18.dp)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(CommuteColors.Primary),
        textStyle = TextStyle(
            color = CommuteColors.TextMain,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(inputShape)
                    .background(Color.White)
                    .border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) CommuteColors.Primary else Color(0x338A8A8E),
                        shape = inputShape,
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
            ) {
                if (value.isBlank()) {
                    Text(
                        text = placeholder,
                        fontSize = 15.sp,
                        color = CommuteColors.TextMuted,
                        fontWeight = FontWeight.Medium,
                    )
                }
                innerTextField()
            }
        },
    )
}