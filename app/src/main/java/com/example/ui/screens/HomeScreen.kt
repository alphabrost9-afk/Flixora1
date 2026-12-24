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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContentCategories
import com.example.data.ContentTypes
import com.example.data.MediaContent
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WatchProgress
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.DeveloperCredit
import com.example.ui.components.EmptyCatalogView
import com.example.ui.components.FlixoraAvatar
import com.example.ui.components.FlixoraGradientButton
import com.example.ui.components.FlixoraLogo
import com.example.ui.components.HorizontalMediaRail
import com.example.ui.components.SafePosterImage
import com.example.ui.components.ShimmerLoadingScreen
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraScrimBottom
import com.example.ui.theme.FlixoraScrimTop
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraSurfaceElevated
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary

@Composable
fun HomeScreen(
    contentState: UiState<List<MediaContent>>,
    watchProgress: List<WatchProgress>,
    userProfile: UserProfile?,
    isAdmin: Boolean,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAdminClick: () -> Unit,
    onContentClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlixoraBg)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlixoraLogo(iconSize = 30.dp, fontSize = 19.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isAdmin) {
                    IconButton(
                        onClick = onAdminClick,
                        modifier = Modifier.testTag("home_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Open Admin Panel",
                            tint = FlixoraCyanLight,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search catalog",
                        tint = FlixoraTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onProfileClick)
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    FlixoraAvatar(
                        profilePic = userProfile?.profilePic.orEmpty(),
                        contentDescription = "My Profile",
                        size = 34.dp,
                        showRing = true
                    )
                }
            }
        }

        when (contentState) {
            is UiState.Loading -> ShimmerLoadingScreen()
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyCatalogView(
                        title = "Unable to load catalog",
                        subtitle = contentState.message
                    )
                }
            }
            is UiState.Success -> {
                val allItems = contentState.data
                val featured = remember(allItems) {
                    allItems.firstOrNull { it.featured } ?: allItems.firstOrNull()
                }
                val trendingMovies = remember(allItems) {
                    val t = allItems.filter { it.trending && it.type == ContentTypes.MOVIE }
                    t.ifEmpty { allItems.filter { it.type == ContentTypes.MOVIE } }
                }
                val popularAnime = remember(allItems) {
                    allItems.filter { it.type == ContentTypes.ANIME || it.category == ContentCategories.ANIME }
                }
                val latestWebSeries = remember(allItems) {
                    allItems.filter { it.type == ContentTypes.WEB_SERIES || it.category == ContentCategories.WEB_SERIES }
                }
                val bollywood = remember(allItems) {
                    allItems.filter { it.category == ContentCategories.BOLLYWOOD }
                }
                val hollywood = remember(allItems) {
                    allItems.filter { it.category == ContentCategories.HOLLYWOOD }
                }
                val southIndian = remember(allItems) {
                    allItems.filter { it.category == ContentCategories.SOUTH_INDIAN }
                }
                val koreanSeries = remember(allItems) {
                    allItems.filter { it.category == ContentCategories.KOREAN_SERIES }
                }
                val popularContent = remember(allItems) {
                    allItems.filter { it.popular }
                }
                val recentlyAdded = remember(allItems) {
                    allItems.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(15)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Quick Category Navigation Pills
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ContentCategories.ALL) { category ->
                                Surface(
                                    color = FlixoraSurface,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .border(1.dp, FlixoraBorder, RoundedCornerShape(999.dp))
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onCategoryClick(category) }
                                        .testTag("category_chip_${category.replace(" ", "_").lowercase()}")
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FlixoraTextPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Featured Hero Banner
                    if (featured != null) {
                        item {
                            FeaturedHeroBanner(
                                item = featured,
                                onWatchClick = { onContentClick(featured.contentId) },
                                onDetailsClick = { onContentClick(featured.contentId) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        item {
                            EmptyCatalogView(
                                title = "Your FLIXORA theater awaits",
                                subtitle = if (isAdmin) {
                                    "You're signed in as Admin. Open the Admin Panel to publish Movies, Anime, Web Series, and Episodes."
                                } else {
                                    "No titles have been published yet. Check back soon as new releases arrive!"
                                },
                                actionLabel = if (isAdmin) "Open Admin Panel" else null,
                                onActionClick = if (isAdmin) onAdminClick else null
                            )
                        }
                    }

                    // Continue Watching Rail
                    if (watchProgress.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Brush.verticalGradient(listOf(FlixoraCyan, FlixoraPurple)))
                                    )
                                    Text(
                                        text = "Continue Watching",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FlixoraTextPrimary
                                    )
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(watchProgress, key = { it.contentId }) { wp ->
                                        ContinueWatchingCard(
                                            progress = wp,
                                            onClick = { onContentClick(wp.contentId) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (trendingMovies.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Trending Movies",
                                items = trendingMovies,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.MOVIES) }
                            )
                        }
                    }

                    if (popularAnime.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Popular Anime",
                                items = popularAnime,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.ANIME) }
                            )
                        }
                    }

                    if (latestWebSeries.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Latest Web Series",
                                items = latestWebSeries,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.WEB_SERIES) }
                            )
                        }
                    }

                    if (bollywood.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Bollywood Movies",
                                items = bollywood,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.BOLLYWOOD) }
                            )
                        }
                    }

                    if (hollywood.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Hollywood Movies",
                                items = hollywood,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.HOLLYWOOD) }
                            )
                        }
                    }

                    if (southIndian.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "South Indian Movies",
                                items = southIndian,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.SOUTH_INDIAN) }
                            )
                        }
                    }

                    if (koreanSeries.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Korean Series",
                                items = koreanSeries,
                                onItemClick = { onContentClick(it.contentId) },
                                onSeeAllClick = { onCategoryClick(ContentCategories.KOREAN_SERIES) }
                            )
                        }
                    }

                    if (recentlyAdded.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Recently Added",
                                items = recentlyAdded,
                                onItemClick = { onContentClick(it.contentId) }
                            )
                        }
                    }

                    if (popularContent.isNotEmpty()) {
                        item {
                            HorizontalMediaRail(
                                title = "Popular Content",
                                items = popularContent,
                                onItemClick = { onContentClick(it.contentId) }
                            )
                        }
                    }

                    item {
                        DeveloperCredit()
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    item: MediaContent,
    onWatchClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(22.dp))
            .background(FlixoraSurfaceElevated)
            .border(1.dp, FlixoraPurple.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            .clickable(onClick = onDetailsClick)
            .testTag("featured_hero_banner")
    ) {
        SafePosterImage(
            url = item.bannerUrl.ifBlank { item.posterUrl },
            contentDescription = item.title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.TopCenter)
                .background(FlixoraScrimTop)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .align(Alignment.BottomCenter)
                .background(FlixoraScrimBottom)
        )

        Surface(
            color = Color(0xCC0D0E1F),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
                .border(1.dp, FlixoraCyan.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
        ) {
            Text(
                text = "FEATURED • ${item.category.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = FlixoraCyanLight,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = FlixoraTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            val meta = buildList {
                add(item.releaseYear.toString())
                if (item.duration.isNotBlank()) add(item.duration)
                if (item.genre.isNotBlank()) add(item.genre.substringBefore(",").trim())
            }.joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = FlixoraTextSecondary
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FlixoraGradientButton(
                    text = if (item.type == ContentTypes.MOVIE) "Watch Now" else "View Episodes",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onWatchClick,
                    modifier = Modifier.weight(1f).height(44.dp),
                    testTag = "hero_watch_button"
                )
                Surface(
                    color = Color(0xBB13152B),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .border(1.dp, FlixoraBorder, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onDetailsClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = FlixoraTextPrimary, modifier = Modifier.size(18.dp))
                        Text("Details", style = MaterialTheme.typography.labelLarge, color = FlixoraTextPrimary)
                    }
                }
            }
        }
    }
}
