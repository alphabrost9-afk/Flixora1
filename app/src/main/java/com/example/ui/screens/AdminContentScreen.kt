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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ContentCategories
import com.example.data.ContentTypes
import com.example.data.Episode
import com.example.data.MediaContent
import com.example.data.Season
import com.example.ui.components.EmptyCatalogView
import com.example.ui.components.FlixoraGradientButton
import com.example.ui.components.SafePosterImage
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraSurfaceElevated
import com.example.ui.theme.FlixoraTextMuted
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.viewmodel.FlixoraViewModel

data class ContentFormSeed(
    val existing: MediaContent? = null,
    val type: String = ContentTypes.MOVIE,
    val category: String = ContentCategories.MOVIES,
    val label: String = "Add Movie"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminContentTab(
    contentList: List<MediaContent>,
    seasons: List<Season>,
    episodes: List<Episode>,
    initialManageContent: MediaContent?,
    viewModel: FlixoraViewModel
) {
    var showAddMenu by remember { mutableStateOf(false) }
    var formSeed by remember { mutableStateOf<ContentFormSeed?>(null) }
    var managingEpisodesFor by remember { mutableStateOf<MediaContent?>(initialManageContent) }
    var pendingDeleteContent by remember { mutableStateOf<MediaContent?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Catalog (${contentList.size})",
                style = MaterialTheme.typography.titleLarge,
                color = FlixoraTextPrimary
            )
            FlixoraGradientButton(
                text = "+ Add Content",
                icon = Icons.Rounded.Add,
                onClick = { showAddMenu = true },
                modifier = Modifier.height(44.dp),
                testTag = "admin_add_content_button"
            )
        }

        if (contentList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyCatalogView(
                    title = "Catalog is empty",
                    subtitle = "Tap + Add Content to publish your first Movie, Anime, or Web Series.",
                    actionLabel = "+ Add Content",
                    onActionClick = { showAddMenu = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(contentList, key = { it.contentId }) { item ->
                    val epCount = episodes.count { it.contentId == item.contentId }
                    AdminContentRow(
                        item = item,
                        episodeCount = epCount,
                        onEdit = {
                            formSeed = ContentFormSeed(
                                existing = item,
                                type = item.type,
                                category = item.category,
                                label = "Edit ${ContentTypes.displayLabel(item.type)}"
                            )
                        },
                        onManageEpisodes = { managingEpisodesFor = item },
                        onDelete = { pendingDeleteContent = item }
                    )
                }
            }
        }
    }

    // + Add Content Menu Sheet (all 7 prompt options)
    if (showAddMenu) {
        ModalBottomSheet(
            onDismissRequest = { showAddMenu = false },
            containerColor = FlixoraSurface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add Content to FLIXORA", style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)
                Spacer(Modifier.height(4.dp))
                val options = listOf(
                    Triple(Icons.Rounded.Movie, "Add Movie", ContentFormSeed(type = ContentTypes.MOVIE, category = ContentCategories.MOVIES, label = "Add Movie")),
                    Triple(Icons.Rounded.AutoAwesome, "Add Anime", ContentFormSeed(type = ContentTypes.ANIME, category = ContentCategories.ANIME, label = "Add Anime")),
                    Triple(Icons.Rounded.Tv, "Add Web Series", ContentFormSeed(type = ContentTypes.WEB_SERIES, category = ContentCategories.WEB_SERIES, label = "Add Web Series")),
                    Triple(Icons.Rounded.TheaterComedy, "Add Bollywood Movie", ContentFormSeed(type = ContentTypes.MOVIE, category = ContentCategories.BOLLYWOOD, label = "Add Bollywood Movie")),
                    Triple(Icons.Rounded.Public, "Add Hollywood Movie", ContentFormSeed(type = ContentTypes.MOVIE, category = ContentCategories.HOLLYWOOD, label = "Add Hollywood Movie")),
                    Triple(Icons.Rounded.Movie, "Add South Indian Movie", ContentFormSeed(type = ContentTypes.MOVIE, category = ContentCategories.SOUTH_INDIAN, label = "Add South Indian Movie")),
                    Triple(Icons.Rounded.VideoLibrary, "Add Other Content", ContentFormSeed(type = ContentTypes.MOVIE, category = ContentCategories.OTHER_CONTENT, label = "Add Other Content"))
                )
                options.forEach { (icon, title, seed) ->
                    AdminMenuRow(icon = icon, title = title) {
                        showAddMenu = false
                        formSeed = seed
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Add / Edit Content Form Sheet
    formSeed?.let { seed ->
        ContentEditorBottomSheet(
            seed = seed,
            viewModel = viewModel,
            onDismiss = { formSeed = null },
            onSavedSeriesOpenEpisodes = { savedContent ->
                formSeed = null
                managingEpisodesFor = savedContent
            }
        )
    }

    // Seasons & Episodes Manager Sheet
    managingEpisodesFor?.let { seriesItem ->
        EpisodeManagerBottomSheet(
            content = seriesItem,
            allSeasons = seasons,
            allEpisodes = episodes,
            viewModel = viewModel,
            onDismiss = { managingEpisodesFor = null }
        )
    }

    // Confirm Delete Content Dialog
    pendingDeleteContent?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteContent = null },
            containerColor = FlixoraSurface,
            title = { Text("Delete \"${item.title}\"?", color = FlixoraTextPrimary) },
            text = {
                Text(
                    "This permanently removes the title along with any linked seasons and episodes.",
                    color = FlixoraTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteContent(item.contentId)
                    pendingDeleteContent = null
                }) {
                    Text("Delete", color = FlixoraError)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteContent = null }) {
                    Text("Cancel", color = FlixoraTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminMenuRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FlixoraSurfaceElevated)
            .border(1.dp, FlixoraBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = FlixoraCyanLight, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = FlixoraTextPrimary)
    }
}

@Composable
private fun AdminContentRow(
    item: MediaContent,
    episodeCount: Int,
    onEdit: () -> Unit,
    onManageEpisodes: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlixoraSurface)
            .border(1.dp, FlixoraBorder, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(FlixoraSurfaceElevated)
        ) {
            SafePosterImage(item.posterUrl, item.title, Modifier.fillMaxSize())
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, color = FlixoraTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${ContentTypes.displayLabel(item.type)} • ${item.category} • ${item.releaseYear}",
                style = MaterialTheme.typography.bodySmall,
                color = FlixoraCyanLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.type != ContentTypes.MOVIE) {
                Text(
                    text = "$episodeCount episode${if (episodeCount == 1) "" else "s"} — tap to manage",
                    style = MaterialTheme.typography.labelSmall,
                    color = FlixoraTextSecondary,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(FlixoraPurple.copy(alpha = 0.2f))
                        .clickable(onClick = onManageEpisodes)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else if (item.duration.isNotBlank()) {
                Text(item.duration, style = MaterialTheme.typography.labelSmall, color = FlixoraTextMuted)
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit content", tint = FlixoraCyanLight)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete content", tint = FlixoraError)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContentEditorBottomSheet(
    seed: ContentFormSeed,
    viewModel: FlixoraViewModel,
    onDismiss: () -> Unit,
    onSavedSeriesOpenEpisodes: (MediaContent) -> Unit
) {
    val existing = seed.existing
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isMovie = seed.type == ContentTypes.MOVIE

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var posterUrl by remember { mutableStateOf(existing?.posterUrl.orEmpty()) }
    var bannerUrl by remember { mutableStateOf(existing?.bannerUrl.orEmpty()) }
    var streamUrl by remember { mutableStateOf(existing?.streamUrl.orEmpty()) }
    var downloadUrl by remember { mutableStateOf(existing?.downloadUrl.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var duration by remember { mutableStateOf(existing?.duration ?: if (isMovie) "" else "Series") }
    var releaseYear by remember { mutableStateOf((existing?.releaseYear ?: 2025L).toString()) }
    var genre by remember { mutableStateOf(existing?.genre.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: seed.category) }
    var seasonNumber by remember { mutableStateOf("1") }
    var featured by remember { mutableStateOf(existing?.featured ?: false) }
    var trending by remember { mutableStateOf(existing?.trending ?: true) }
    var popular by remember { mutableStateOf(existing?.popular ?: true) }

    val colors = adminFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlixoraSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(seed.label, style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)

            OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_title_input"))
            OutlinedTextField(posterUrl, { posterUrl = it }, label = { Text("Poster URL (https://...)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bannerUrl, { bannerUrl = it }, label = { Text("Banner URL (optional)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())

            if (isMovie) {
                OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Streaming URL (unique for this movie)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_stream_url_input"))
                OutlinedTextField(downloadUrl, { downloadUrl = it }, label = { Text("Download URL (unique for this movie)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_download_url_input"))
                OutlinedTextField(duration, { duration = it }, label = { Text("Movie Length (e.g. 2h 10m)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
            } else {
                OutlinedTextField(
                    seasonNumber,
                    { seasonNumber = it.filter(Char::isDigit) },
                    label = { Text("Initial Season Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    releaseYear,
                    { releaseYear = it.filter(Char::isDigit).take(4) },
                    label = { Text("Release Year *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(genre, { genre = it }, label = { Text("Genre *") }, placeholder = { Text("Action, Sci-Fi") }, singleLine = true, colors = colors, modifier = Modifier.weight(1.3f))
            }

            OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2, maxLines = 4, colors = colors, modifier = Modifier.fillMaxWidth())

            Text("Category", style = MaterialTheme.typography.labelMedium, color = FlixoraTextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ContentCategories.ALL) { cat ->
                    val active = cat == category
                    Surface(
                        color = if (active) FlixoraPurple.copy(alpha = 0.28f) else FlixoraSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (active) FlixoraCyan else FlixoraBorder, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { category = cat }
                    ) {
                        Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) FlixoraCyanLight else FlixoraTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ToggleCheck("Featured", featured) { featured = it }
                ToggleCheck("Trending", trending) { trending = it }
                ToggleCheck("Popular", popular) { popular = it }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel", color = FlixoraTextSecondary)
                }
                FlixoraGradientButton(
                    text = if (isMovie) "Save Content" else "Save & Episodes",
                    isLoading = isBusy,
                    enabled = title.isNotBlank() && genre.isNotBlank(),
                    onClick = {
                        val yr = releaseYear.toLongOrNull() ?: 2025L
                        viewModel.saveContent(
                            existingId = existing?.contentId,
                            title = title,
                            type = seed.type,
                            posterUrl = posterUrl,
                            bannerUrl = bannerUrl,
                            description = description,
                            releaseYear = yr,
                            genre = genre,
                            duration = duration,
                            category = category,
                            streamUrl = if (isMovie) streamUrl else "",
                            downloadUrl = if (isMovie) downloadUrl else "",
                            featured = featured,
                            trending = trending,
                            popular = popular
                        ) { savedId ->
                            if (!isMovie) {
                                val sNum = seasonNumber.toLongOrNull() ?: 1L
                                if (existing == null) {
                                    viewModel.addSeason(savedId, sNum, "Season $sNum")
                                }
                                onSavedSeriesOpenEpisodes(
                                    MediaContent(
                                        contentId = savedId,
                                        title = title,
                                        type = seed.type,
                                        posterUrl = posterUrl,
                                        category = category,
                                        genre = genre,
                                        releaseYear = yr
                                    )
                                )
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.weight(1.3f),
                    testTag = "admin_save_content_button"
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeManagerBottomSheet(
    content: MediaContent,
    allSeasons: List<Season>,
    allEpisodes: List<Episode>,
    viewModel: FlixoraViewModel,
    onDismiss: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val seriesSeasons = remember(allSeasons, content.contentId) {
        allSeasons.filter { it.contentId == content.contentId }.sortedBy { it.seasonNumber }
    }
    val seriesEpisodes = remember(allEpisodes, content.contentId) {
        allEpisodes.filter { it.contentId == content.contentId }.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
    }

    var selectedSeasonNum by remember(seriesSeasons) {
        mutableLongStateOf(seriesSeasons.firstOrNull()?.seasonNumber ?: 1L)
    }
    var editingEpisode by remember { mutableStateOf<Episode?>(null) }
    var showEpisodeForm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlixoraSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Episodes • ${content.title}",
                style = MaterialTheme.typography.headlineMedium,
                color = FlixoraTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Season Tabs + Add Season button
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val seasonNums = (seriesSeasons.map { it.seasonNumber } + seriesEpisodes.map { it.seasonNumber }).distinct().sorted().ifEmpty { listOf(1L) }
                items(seasonNums) { sNum ->
                    val active = sNum == selectedSeasonNum
                    Surface(
                        color = if (active) FlixoraPurple.copy(alpha = 0.28f) else FlixoraSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (active) FlixoraCyan else FlixoraBorder, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedSeasonNum = sNum }
                    ) {
                        Text("Season $sNum", style = MaterialTheme.typography.labelMedium, color = if (active) FlixoraCyanLight else FlixoraTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                }
                item {
                    Surface(
                        color = FlixoraSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, FlixoraPurple, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val nextNum = (seriesSeasons.maxOfOrNull { it.seasonNumber } ?: 0L) + 1L
                                viewModel.addSeason(content.contentId, nextNum, "Season $nextNum")
                                selectedSeasonNum = nextNum
                            }
                    ) {
                        Text("+ Season", style = MaterialTheme.typography.labelMedium, color = FlixoraCyanLight, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                }
            }

            if (showEpisodeForm) {
                val existingEp = editingEpisode
                val matchedSeasonId = seriesSeasons.firstOrNull { it.seasonNumber == selectedSeasonNum }?.seasonId.orEmpty()
                val nextEpNum = (seriesEpisodes.filter { it.seasonNumber == selectedSeasonNum }.maxOfOrNull { it.episodeNumber } ?: 0L) + 1L
                EpisodeFormInline(
                    initialSeasonNum = existingEp?.seasonNumber ?: selectedSeasonNum,
                    initialEpisodeNum = existingEp?.episodeNumber ?: nextEpNum,
                    existing = existingEp,
                    isBusy = isBusy,
                    onCancel = { showEpisodeForm = false; editingEpisode = null },
                    onSave = { sNum, epNum, epTitle, epStream, epDownload, epPoster, epDesc, epDur ->
                        viewModel.saveEpisode(
                            existingId = existingEp?.episodeId,
                            contentId = content.contentId,
                            seasonId = if (sNum == selectedSeasonNum) matchedSeasonId else "",
                            seasonNumber = sNum,
                            episodeNumber = epNum,
                            episodeTitle = epTitle,
                            episodePoster = epPoster,
                            episodeDescription = epDesc,
                            streamUrl = epStream,
                            downloadUrl = epDownload,
                            duration = epDur
                        ) {
                            selectedSeasonNum = sNum
                            showEpisodeForm = false
                            editingEpisode = null
                        }
                    }
                )
            } else {
                FlixoraGradientButton(
                    text = "+ Add Episode to Season $selectedSeasonNum",
                    icon = Icons.Rounded.Add,
                    onClick = { editingEpisode = null; showEpisodeForm = true },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    testTag = "admin_add_episode_button"
                )

                val visibleEps = seriesEpisodes.filter { it.seasonNumber == selectedSeasonNum }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxWidth().height(280.dp)
                ) {
                    if (visibleEps.isEmpty()) {
                        item {
                            Text(
                                "No episodes in Season $selectedSeasonNum yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlixoraTextSecondary,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(visibleEps, key = { it.episodeId }) { ep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(FlixoraSurfaceElevated)
                                    .border(1.dp, FlixoraBorder, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ep ${ep.episodeNumber}: ${ep.episodeTitle}", style = MaterialTheme.typography.titleSmall, color = FlixoraTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "Stream: ${if (ep.streamUrl.isNotBlank()) "✓" else "—"}  •  Download: ${if (ep.downloadUrl.isNotBlank()) "✓" else "—"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                        color = FlixoraCyanLight
                                    )
                                }
                                IconButton(onClick = { editingEpisode = ep; showEpisodeForm = true }) {
                                    Icon(Icons.Rounded.Edit, "Edit episode", tint = FlixoraCyanLight)
                                }
                                IconButton(onClick = { viewModel.deleteEpisode(ep.episodeId) }) {
                                    Icon(Icons.Rounded.Delete, "Delete episode", tint = FlixoraError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeFormInline(
    initialSeasonNum: Long,
    initialEpisodeNum: Long,
    existing: Episode?,
    isBusy: Boolean,
    onCancel: () -> Unit,
    onSave: (Long, Long, String, String, String, String, String, String) -> Unit
) {
    var seasonNum by remember(existing) { mutableStateOf(initialSeasonNum.toString()) }
    var episodeNum by remember(existing) { mutableStateOf(initialEpisodeNum.toString()) }
    var epTitle by remember(existing) { mutableStateOf(existing?.episodeTitle.orEmpty()) }
    var streamUrl by remember(existing) { mutableStateOf(existing?.streamUrl.orEmpty()) }
    var downloadUrl by remember(existing) { mutableStateOf(existing?.downloadUrl.orEmpty()) }
    var posterUrl by remember(existing) { mutableStateOf(existing?.episodePoster.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.episodeDescription.orEmpty()) }
    var duration by remember(existing) { mutableStateOf(existing?.duration.orEmpty()) }

    val colors = adminFieldColors()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(seasonNum, { seasonNum = it.filter(Char::isDigit) }, label = { Text("Season #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = colors, modifier = Modifier.weight(1f))
            OutlinedTextField(episodeNum, { episodeNum = it.filter(Char::isDigit) }, label = { Text("Episode #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = colors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(epTitle, { epTitle = it }, label = { Text("Episode Title *") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_episode_title_input"))
        OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Episode Streaming URL (unique)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_episode_stream_input"))
        OutlinedTextField(downloadUrl, { downloadUrl = it }, label = { Text("Episode Download URL (unique)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().testTag("admin_episode_download_input"))
        OutlinedTextField(duration, { duration = it }, label = { Text("Duration (optional, e.g. 24m)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(posterUrl, { posterUrl = it }, label = { Text("Episode Poster URL (optional)") }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, maxLines = 2, colors = colors, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Cancel", color = FlixoraTextSecondary)
            }
            FlixoraGradientButton(
                text = "Save Episode",
                isLoading = isBusy,
                enabled = epTitle.isNotBlank(),
                onClick = {
                    onSave(
                        seasonNum.toLongOrNull() ?: initialSeasonNum,
                        episodeNum.toLongOrNull() ?: initialEpisodeNum,
                        epTitle, streamUrl, downloadUrl, posterUrl, description, duration
                    )
                },
                modifier = Modifier.weight(1.3f).height(48.dp),
                testTag = "admin_save_episode_button"
            )
        }
    }
}

@Composable
private fun ToggleCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onChange(!checked) }) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = FlixoraCyan, checkmarkColor = FlixoraSurface)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = FlixoraTextPrimary)
    }
}

@Composable
fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FlixoraCyan,
    unfocusedBorderColor = FlixoraBorder,
    focusedTextColor = FlixoraTextPrimary,
    unfocusedTextColor = FlixoraTextPrimary,
    focusedLabelColor = FlixoraCyanLight,
    unfocusedLabelColor = FlixoraTextSecondary,
    cursorColor = FlixoraCyan
)
