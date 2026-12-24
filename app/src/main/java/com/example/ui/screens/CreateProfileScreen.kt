package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.encodeAvatarToDataUri
import com.example.ui.components.DeveloperCredit
import com.example.ui.components.FlixoraAvatar
import com.example.ui.components.FlixoraGradientButton
import com.example.ui.components.FlixoraLogo
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraSuccess
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraTextMuted
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.viewmodel.FlixoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

@Composable
fun CreateProfileScreen(
    viewModel: FlixoraViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val currentAuthUser = remember { Firebase.auth.currentUser }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val usernameAvailable by viewModel.usernameAvailable.collectAsStateWithLifecycle()

    var fullName by remember { mutableStateOf(currentAuthUser?.displayName.orEmpty()) }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var profilePic by remember { mutableStateOf(currentAuthUser?.photoUrl?.toString().orEmpty()) }
    var instagramLink by remember { mutableStateOf("") }
    var telegramLink by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarToDataUri(context, uri)
            if (encoded != null) {
                profilePic = encoded
            } else {
                viewModel.emitMessage("Could not process selected photo.")
            }
        }
    }

    LaunchedEffect(username) {
        val clean = username.trim()
        if (clean.length >= 3) {
            delay(350)
            viewModel.checkUsernameAvailability(clean)
        } else {
            viewModel.clearUsernameCheck()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlixoraCyan,
        unfocusedBorderColor = FlixoraBorder,
        focusedTextColor = FlixoraTextPrimary,
        unfocusedTextColor = FlixoraTextPrimary,
        focusedLabelColor = FlixoraCyanLight,
        unfocusedLabelColor = FlixoraTextSecondary,
        cursorColor = FlixoraCyan,
        focusedContainerColor = FlixoraSurface,
        unfocusedContainerColor = FlixoraSurface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlixoraLogo(iconSize = 30.dp, fontSize = 18.spCompat)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Create Your Profile",
            style = MaterialTheme.typography.headlineLarge,
            color = FlixoraTextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Claim your unique @username and personalize your FLIXORA identity.",
            style = MaterialTheme.typography.bodyMedium,
            color = FlixoraTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        // Photo Picker avatar
        Box(
            modifier = Modifier
                .clickable {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
                .testTag("create_profile_avatar_picker")
        ) {
            FlixoraAvatar(
                profilePic = profilePic,
                contentDescription = "Profile picture preview",
                size = 104.dp,
                showRing = true
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(FlixoraPurple)
                    .border(2.dp, FlixoraBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = "Choose photo",
                    tint = FlixoraTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap to upload photo",
            style = MaterialTheme.typography.labelSmall,
            color = FlixoraCyanLight
        )

        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { if (it.length <= 80) fullName = it },
                label = { Text("Full Name *") },
                leadingIcon = { Icon(Icons.Rounded.Person, null, tint = FlixoraCyanLight) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_fullname_input")
            )

            OutlinedTextField(
                value = username,
                onValueChange = { input ->
                    val filtered = input.filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                    if (filtered.length <= 30) username = filtered
                },
                label = { Text("Unique Username *") },
                placeholder = { Text("e.g. ansh_cinema") },
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null, tint = FlixoraPurple) },
                trailingIcon = {
                    when {
                        username.trim().length < 3 -> null
                        usernameAvailable == true -> Icon(Icons.Rounded.CheckCircle, "Available", tint = FlixoraSuccess)
                        usernameAvailable == false -> Icon(Icons.Rounded.ErrorOutline, "Unavailable", tint = FlixoraError)
                        else -> null
                    }
                },
                supportingText = {
                    val text = when {
                        username.trim().length < 3 -> "3–30 chars (letters, numbers, . or _)"
                        usernameAvailable == true -> "@${username.lowercase()} is available!"
                        usernameAvailable == false -> "That username is taken or invalid."
                        else -> "Checking availability..."
                    }
                    val color = when (usernameAvailable) {
                        true -> FlixoraSuccess
                        false -> if (username.trim().length >= 3) FlixoraError else FlixoraTextMuted
                        null -> FlixoraTextMuted
                    }
                    Text(text, color = color)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_username_input")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 300) bio = it },
                label = { Text("Bio (optional)") },
                placeholder = { Text("Tell members your favorite movies & anime...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_bio_input")
            )

            OutlinedTextField(
                value = instagramLink,
                onValueChange = { instagramLink = it },
                label = { Text("Instagram Profile Link (optional)") },
                placeholder = { Text("https://instagram.com/yourhandle") },
                leadingIcon = { Icon(Icons.Rounded.Link, null, tint = FlixoraPurple) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = telegramLink,
                onValueChange = { telegramLink = it },
                label = { Text("Telegram Profile Link (optional)") },
                placeholder = { Text("https://t.me/yourhandle") },
                leadingIcon = { Icon(Icons.Rounded.Send, null, tint = FlixoraCyanLight) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            FlixoraGradientButton(
                text = "Enter FLIXORA",
                isLoading = isBusy,
                enabled = fullName.isNotBlank() && username.trim().length >= 3 && usernameAvailable != false,
                onClick = {
                    viewModel.createProfile(
                        fullName = fullName,
                        username = username,
                        profilePic = profilePic,
                        bio = bio,
                        instagramLink = instagramLink,
                        telegramLink = telegramLink
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_new_profile_button"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Switch Google account",
                    style = MaterialTheme.typography.labelMedium,
                    color = FlixoraTextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSignOut)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        DeveloperCredit()
    }
}

private val Int.spCompat get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
