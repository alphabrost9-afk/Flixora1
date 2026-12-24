package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.ContentCategories
import com.example.data.ContentTypes
import com.example.data.MediaContent
import com.example.data.UiState
import com.example.ui.components.EmptyCatalogView
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.ShimmerLoadingScreen
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary

@Composable
fun CategoryScreen(
    initialCategory: String,
    contentState: UiState<List<MediaContent>>,
    onContentClick: (String) -> Unit,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlixoraBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = FlixoraTextPrimary)
                }
            }
            Column(modifier = Modifier.padding(horizontal = if (showBackButton) 4.dp else 8.dp)) {
                Text(
                    text = selectedCategory,
                    style = MaterialTheme.typography.headlineLarge,
                    color = FlixoraTextPrimary
                )
                Text(
                    text = "Browse curated $selectedCategory titles",
                    style = MaterialTheme.typography.bodySmall,
                    color = FlixoraTextSecondary
                )
            }
        }

        // Category Switcher Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ContentCategories.ALL) { cat ->
                val active = cat == selectedCategory
                Surface(
                    color = if (active) FlixoraPurple.copy(alpha = 0.25f) else FlixoraSurface,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (active) FlixoraCyan else FlixoraBorder,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) FlixoraTextPrimary else FlixoraTextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (contentState) {
            is UiState.Loading -> ShimmerLoadingScreen()
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyCatalogView(title = "Could not load $selectedCategory", subtitle = contentState.message)
                }
            }
            is UiState.Success -> {
                val filtered = remember(contentState.data, selectedCategory) {
                    contentState.data.filter { item ->
                        when (selectedCategory) {
                            ContentCategories.MOVIES -> item.type == ContentTypes.MOVIE || item.category == ContentCategories.MOVIES
                            ContentCategories.ANIME -> item.type == ContentTypes.ANIME || item.category == ContentCategories.ANIME
                            ContentCategories.WEB_SERIES -> item.type == ContentTypes.WEB_SERIES || item.category == ContentCategories.WEB_SERIES
                            else -> item.category.equals(selectedCategory, ignoreCase = true)
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyCatalogView(
                            title = "No $selectedCategory yet",
                            subtitle = "New $selectedCategory titles published by the Admin will appear right here."
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.contentId }) { item ->
                            MediaPosterCard(
                                content = item,
                                onClick = { onContentClick(item.contentId) },
                                width = 140.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
