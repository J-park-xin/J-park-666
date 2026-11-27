package com.example.rssreader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rssreader.util.READING_FONT_SIZES
import com.example.rssreader.util.READING_LINE_SPACINGS
import com.example.rssreader.util.ReadingTheme

/** 阅读设置面板：字号、行距、背景，并带实时预览（文章详情与小说阅读共用） */
@Composable
fun ReadingSettingsSheet(
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    lineSpacing: Float,
    onLineSpacingChange: (Float) -> Unit,
    theme: ReadingTheme,
    onThemeChange: (ReadingTheme) -> Unit,
    showTitle: Boolean = true,
) {
    val fontLabels = listOf("小", "标准", "大", "特大")
    val spacingLabels = listOf("紧凑", "标准", "宽松")
    val previewBackground = Color(theme.background)
    val previewText = Color(theme.textColor)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
    ) {
        if (showTitle) {
            Text(
                text = "阅读设置",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
        }

        Text("字号", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            READING_FONT_SIZES.forEachIndexed { index, size ->
                FilterChip(
                    selected = fontSize == size,
                    onClick = { onFontSizeChange(size) },
                    label = { Text(fontLabels[index]) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("行距", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            READING_LINE_SPACINGS.forEachIndexed { index, spacing ->
                FilterChip(
                    selected = lineSpacing == spacing,
                    onClick = { onLineSpacingChange(spacing) },
                    label = { Text(spacingLabels[index]) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("背景", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingTheme.entries.forEach { item ->
                FilterChip(
                    selected = theme == item,
                    onClick = { onThemeChange(item) },
                    label = { Text(item.label) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(previewBackground)
                .padding(16.dp),
        ) {
            Text(
                text = "阅读是一件很美好的事。这段文字会随字号、行距与背景实时变化。",
                color = previewText,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * lineSpacing).sp,
            )
        }
    }
}
