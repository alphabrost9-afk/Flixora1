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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ContentCategories
import com.example.data.MediaContent
import com.example.data.UiState
import com.example.ui.components.EmptyCatalogView
import com.example.ui.components.MediaPosterCard
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary

@Composable
fun SearchScreen(
    contentState: UiState<List<MediaContent>>,
    onContentClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedGenre by remember { mutableStateOf("All") }
    var selectedYear by remember { mutableStateOf("All") }

    val allItems = (contentState as? UiState.Success)?.data ?: emptyList()

    val availableGenres = remember(allItems) {
        val set = mutableSetOf("All")
        allItems.forEach { item ->
            item.genre.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { set.add(it) }
        }
        set.toList()
    }

    val availableYears = remember(allItems) {
        val years = allItems.map { it.releaseYear.toString() }.distinct().sortedDescending()
        listOf("All") + years
    }

    val results = remember(allItems, query, selectedCategory, selectedGenre, selectedYear) {
        val q = query.trim().lowercase()
        allItems.filter { item ->
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.genre.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.releaseYear.toString().contains(q)
            val matchesCat = selectedCategory == "All" || item.category.equals(selectedCategory, true)
            val matchesGenre = selectedGenre == "All" || item.genre.contains(selectedGenre, true)
            val matchesYear = selectedYear == "All" || item.releaseYear.toString() == selectedYear
            matchesQuery && matchesCat && matchesGenre && matchesYear
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlixoraBg)
            .padding(top = 12.dp)
    ) {
        Text(
            text = "Search FLIXORA",
            style = MaterialTheme.typography.headlineLarge,
            color = FlixoraTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search movies, anime, genre, or year...", color = FlixoraTextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = FlixoraCyanLight) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = FlixoraTextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FlixoraCyan,
                unfocusedBorderColor = FlixoraBorder,
                focusedContainerColor = FlixoraSurface,
                unfocusedContainerColor = FlixoraSurface,
                focusedTextColor = FlixoraTextPrimary,
                unfocusedTextColor = FlixoraTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input")
        )

        Spacer(Modifier.height(12.dp))

        // Category Filter Row
        FilterChipRow(
            label = "Category",
            options = listOf("All") + ContentCategories.ALL,
            selected = selectedCategory,
            onSelect = { selectedCategory = it }
        )

        // Genre Filter Row
        if (availableGenres.size > 1) {
            Spacer(Modifier.height(6.dp))
            FilterChipRow(
                label = "Genre",
                options = availableGenres,
                selected = selectedGenre,
                onSelect = { selectedGenre = it }
            )
        }

        // Release Year Filter Row
        if (availableYears.size > 1) {
            Spacer(Modifier.height(6.dp))
            FilterChipRow(
                label = "Year",
                options = availableYears,
                selected = selectedYear,
                onSelect = { selectedYear = it }
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "${results.size} result${if (results.size == 1) "" else "s"}",
            style = MaterialTheme.typography.labelMedium,
            color = FlixoraTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyCatalogView(
                    title = "No matching titles",
                    subtitle = "Try a different keyword or clear one of your filters."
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
                items(results, key = { it.contentId }) { item ->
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

@Composable
private fun FilterChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FlixoraTextSecondary,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(options) { opt ->
                val active = opt == selected
                Surface(
                    color = if (active) FlixoraPurple.copy(alpha = 0.28f) else FlixoraSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, if (active) FlixoraCyan else FlixoraBorder, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(opt) }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) FlixoraCyanLight else FlixoraTextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
