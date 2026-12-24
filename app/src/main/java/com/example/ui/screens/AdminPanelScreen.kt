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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ADMIN_EMAIL
import com.example.data.ContentTypes
import com.example.data.Episode
import com.example.data.MediaContent
import com.example.data.Season
import com.example.data.SocialSettings
import com.example.data.UserProfile
import com.example.data.formatJoinedDate
import com.example.ui.components.FlixoraAvatar
import com.example.ui.components.FlixoraGradientButton
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraSuccess
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraSurfaceElevated
import com.example.ui.theme.FlixoraTextMuted
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.viewmodel.FlixoraViewModel

@Composable
fun AdminPanelScreen(
    viewModel: FlixoraViewModel,
    members: List<UserProfile>,
    contentList: List<MediaContent>,
    seasons: List<Season>,
    episodes: List<Episode>,
    socialSettings: SocialSettings,
    initialManageContent: MediaContent? = null,
    onOpenMemberProfile: (UserProfile) -> Unit,
    onBackClick: () -> Unit
) {
    // Defense-in-depth UI guard (real authorization is strictly enforced in firestore.rules!)
    if (!viewModel.isAdmin) {
        Box(
            modifier = Modifier.fillMaxSize().background(FlixoraBg).windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = FlixoraError, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("Admin Access Denied", style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Only the authorized Administrator account ($ADMIN_EMAIL) can access this panel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlixoraTextSecondary
                )
                Spacer(Modifier.height(18.dp))
                FlixoraGradientButton(text = "Back", onClick = onBackClick)
            }
        }
        return
    }

    var selectedTab by remember(initialManageContent) { mutableIntStateOf(if (initialManageContent != null) 1 else 0) }
    val tabs = listOf("Dashboard", "Content", "Members", "Social")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = FlixoraTextPrimary)
            }
            Column {
                Text("Admin Panel", style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)
                Text(ADMIN_EMAIL, style = MaterialTheme.typography.labelSmall, color = FlixoraCyanLight)
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = FlixoraBg,
            contentColor = FlixoraCyanLight,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = FlixoraCyan
                )
            }
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTab == idx) FlixoraCyanLight else FlixoraTextSecondary
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminDashboardTab(
                members = members,
                contentList = contentList,
                episodes = episodes,
                onOpenMemberProfile = onOpenMemberProfile,
                onGoToContent = { selectedTab = 1 }
            )
            1 -> AdminContentTab(
                contentList = contentList,
                seasons = seasons,
                episodes = episodes,
                initialManageContent = initialManageContent,
                viewModel = viewModel
            )
            2 -> AdminMembersTab(
                members = members,
                viewModel = viewModel,
                onOpenMemberProfile = onOpenMemberProfile
            )
            3 -> AdminSocialTab(
                socialSettings = socialSettings,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun AdminDashboardTab(
    members: List<UserProfile>,
    contentList: List<MediaContent>,
    episodes: List<Episode>,
    onOpenMemberProfile: (UserProfile) -> Unit,
    onGoToContent: () -> Unit
) {
    val totalMovies = contentList.count { it.type == ContentTypes.MOVIE }
    val totalAnime = contentList.count { it.type == ContentTypes.ANIME }
    val totalWebSeries = contentList.count { it.type == ContentTypes.WEB_SERIES }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Total Members", members.size.toString(), Modifier.weight(1f))
                StatCard("Total Movies", totalMovies.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Total Anime", totalAnime.toString(), Modifier.weight(1f))
                StatCard("Web Series", totalWebSeries.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Total Episodes", episodes.size.toString(), Modifier.weight(1f))
                StatCard("Blocked Users", members.count { it.blocked }.toString(), Modifier.weight(1f))
            }
        }
        item {
            FlixoraGradientButton(
                text = "+ Add Movie / Anime / Web Series",
                onClick = onGoToContent,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text("Recently Registered Members", style = MaterialTheme.typography.titleLarge, color = FlixoraTextPrimary)
        }
        items(members.take(8), key = { it.uid.ifBlank { it.docId } }) { member ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FlixoraSurface)
                    .border(1.dp, FlixoraBorder, RoundedCornerShape(14.dp))
                    .clickable { onOpenMemberProfile(member) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlixoraAvatar(member.profilePic, member.fullName, size = 42.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.fullName, style = MaterialTheme.typography.titleSmall, color = FlixoraTextPrimary)
                    Text("@${member.username} • ${formatJoinedDate(member.createdAt)}", style = MaterialTheme.typography.bodySmall, color = FlixoraTextSecondary)
                }
                StatusBadge(blocked = member.blocked)
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(FlixoraPurple.copy(alpha = 0.22f), FlixoraSurface)
                )
            )
            .border(1.dp, FlixoraBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(value, style = MaterialTheme.typography.displayMedium, color = FlixoraCyanLight)
        Text(label, style = MaterialTheme.typography.labelMedium, color = FlixoraTextSecondary)
    }
}

@Composable
private fun AdminMembersTab(
    members: List<UserProfile>,
    viewModel: FlixoraViewModel,
    onOpenMemberProfile: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(members, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) members
        else members.filter {
            it.fullName.lowercase().contains(q) || it.usernameLower.contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search members by name or @username...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FlixoraCyanLight) },
            singleLine = true,
            colors = adminFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("admin_member_search_input")
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.uid.ifBlank { it.docId } }) { member ->
                val targetUid = member.uid.ifBlank { member.docId }
                val isSelf = targetUid == viewModel.currentUserId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FlixoraSurface)
                        .border(1.dp, if (member.blocked) FlixoraError.copy(alpha = 0.5f) else FlixoraBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenMemberProfile(member) }
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlixoraAvatar(member.profilePic, member.fullName, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleSmall, color = FlixoraTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("@${member.username}", style = MaterialTheme.typography.bodySmall, color = FlixoraCyanLight)
                            Text("Joined ${formatJoinedDate(member.createdAt)}", style = MaterialTheme.typography.labelSmall, color = FlixoraTextMuted)
                        }
                        StatusBadge(blocked = member.blocked)
                    }
                    if (!isSelf) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                color = if (member.blocked) FlixoraSuccess.copy(alpha = 0.16f) else FlixoraError.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .border(1.dp, if (member.blocked) FlixoraSuccess else FlixoraError, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setMemberBlocked(targetUid, !member.blocked) }
                                    .testTag("admin_block_toggle_$targetUid")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Icon(
                                        imageVector = if (member.blocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = if (member.blocked) FlixoraSuccess else FlixoraError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = if (member.blocked) "Unblock" else "Block",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (member.blocked) FlixoraSuccess else FlixoraError
                                    )
                                }
                            }
                            IconButton(
                                onClick = { pendingDelete = member },
                                modifier = Modifier
                                    .border(1.dp, FlixoraBorder, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove account", tint = FlixoraError)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = FlixoraSurface,
            title = { Text("Remove @${member.username}?", color = FlixoraTextPrimary) },
            text = { Text("This deletes the member's profile record and releases their username.", color = FlixoraTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMember(member)
                    pendingDelete = null
                }) { Text("Remove", color = FlixoraError) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = FlixoraTextSecondary) }
            }
        )
    }
}

@Composable
private fun AdminSocialTab(
    socialSettings: SocialSettings,
    viewModel: FlixoraViewModel
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    var instagram by remember(socialSettings) { mutableStateOf(socialSettings.instagramLink) }
    var telegram by remember(socialSettings) { mutableStateOf(socialSettings.telegramLink) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Official Social Links", style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)
        Text(
            "These official links automatically appear on member profile pages as Follow Me on Instagram & Telegram.",
            style = MaterialTheme.typography.bodyMedium,
            color = FlixoraTextSecondary
        )
        OutlinedTextField(
            value = instagram,
            onValueChange = { instagram = it },
            label = { Text("Official Instagram URL") },
            placeholder = { Text("https://instagram.com/flixora") },
            leadingIcon = { Icon(Icons.Rounded.Link, null, tint = FlixoraPurple) },
            singleLine = true,
            colors = adminFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("admin_instagram_input")
        )
        OutlinedTextField(
            value = telegram,
            onValueChange = { telegram = it },
            label = { Text("Official Telegram URL") },
            placeholder = { Text("https://t.me/flixora") },
            leadingIcon = { Icon(Icons.Rounded.Send, null, tint = FlixoraCyanLight) },
            singleLine = true,
            colors = adminFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("admin_telegram_input")
        )
        FlixoraGradientButton(
            text = "Save Social Links",
            isLoading = isBusy,
            onClick = { viewModel.updateSocialSettings(instagram, telegram) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "admin_save_social_button"
        )
    }
}

@Composable
private fun StatusBadge(blocked: Boolean) {
    val color = if (blocked) FlixoraError else FlixoraSuccess
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
    ) {
        Text(
            text = if (blocked) "Blocked" else "Active",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
