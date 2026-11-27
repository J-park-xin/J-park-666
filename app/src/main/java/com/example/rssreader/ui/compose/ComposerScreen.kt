package com.example.rssreader.ui.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rssreader.data.repository.RssRepository

/**
 * 创作页：写一篇自己的文章，发布后进入"我的创作"。
 * articleId <= 0 表示新建，否则为编辑。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposerScreen(
    repository: RssRepository,
    articleId: Long,
    onBack: () -> Unit,
    onPublished: (Long) -> Unit,
) {
    val editingId = articleId.takeIf { it > 0 }
    val viewModel: ComposerViewModel = viewModel(
        key = "composer-${editingId ?: "new"}",
        factory = ComposerViewModel.factory(repository, editingId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedArticleId) {
        state.savedArticleId?.let(onPublished)
    }

    val canSave = state.title.isNotBlank() && state.content.isNotBlank() && !state.isSaving

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "编辑文章" else "写文章") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::save, enabled = canSave) {
                        Text(
                            when {
                                state.isSaving -> "保存中…"
                                viewModel.isEditing -> "保存"
                                else -> "发布"
                            }
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("标题") },
                placeholder = { Text("给这篇文章起个名字") },
                singleLine = true,
                enabled = !state.isSaving,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::onContentChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = { Text("正文") },
                placeholder = { Text("写点什么吧…") },
                enabled = !state.isSaving,
            )

            state.error?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "发布后会出现在「我的创作」中，随时可以导出为 RSS 分享",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
