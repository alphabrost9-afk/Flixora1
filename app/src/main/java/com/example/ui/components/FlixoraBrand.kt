package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ContentTypes
import com.example.data.MediaContent
import com.example.data.WatchProgress
import com.example.data.decodeDataUriBytes
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraBorderSubtle
import com.example.ui.theme.FlixoraButtonGradient
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraHeart
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraPurpleLight
import com.example.ui.theme.FlixoraScrimBottom
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraSurfaceElevated
import com.example.ui.theme.FlixoraTextMuted
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.ui.theme.FlixoraViolet
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun FlixoraLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    fontSize: TextUnit = 20.sp,
    showIcon: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showIcon) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_flixora_icon)
            } else null
            AsyncImage(
                model = R.drawable.img_flixora_icon,
                contentDescription = "FLIXORA logo mark",
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(iconSize * 0.28f))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(FlixoraPurple.copy(alpha = 0.7f), FlixoraCyan.copy(alpha = 0.7f))),
                        shape = RoundedCornerShape(iconSize * 0.28f)
                    ),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            text = "FLIXORA",
            style = TextStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = 2.4.sp,
                brush = Brush.linearGradient(
                    colors = listOf(FlixoraTextPrimary, FlixoraPurpleLight, FlixoraCyanLight)
                )
            ),
            maxLines = 1
        )
    }
}

@Composable
fun DeveloperCredit(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = FlixoraTextMuted, fontSize = 11.5.sp)) {
                    append("Developed by ")
                }
                withStyle(
                    SpanStyle(
                        color = FlixoraTextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                ) {
                    append("Ansh")
                }
                withStyle(SpanStyle(color = FlixoraHeart, fontSize = 12.sp)) {
                    append(" \u2764\uFE0F")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun FlixoraAvatar(
    profilePic: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showRing: Boolean = false
) {
    val imageModel = remember(profilePic) {
        when {
            profilePic.startsWith("data:image/") -> decodeDataUriBytes(profilePic) ?: R.drawable.img_default_avatar
            profilePic.startsWith("http://", true) || profilePic.startsWith("https://", true) -> profilePic
            else -> R.drawable.img_default_avatar
        }
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_default_avatar) else null
    val fallbackPainter = painterResource(R.drawable.img_default_avatar)

    val ringMod = if (showRing) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(listOf(FlixoraPurple, FlixoraCyan)),
            shape = CircleShape
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(ringMod)
            .background(FlixoraSurfaceElevated)
    ) {
        AsyncImage(
            model = imageModel,
            contentDescription = contentDescription,
            placeholder = previewPainter ?: fallbackPainter,
            error = fallbackPainter,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun SafePosterImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackRes: Int = R.drawable.img_hero_featured
) {
    val fallback = painterResource(fallbackRes)
    val model: Any = if (url.startsWith("http://", true) || url.startsWith("https://", true)) url else fallbackRes
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = fallback,
        error = fallback,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
fun FlixoraGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(
                if (enabled) FlixoraButtonGradient
                else Brush.horizontalGradient(listOf(FlixoraSurfaceElevated, FlixoraSurface))
            )
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = FlixoraTextPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) FlixoraTextPrimary else FlixoraTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) FlixoraTextPrimary else FlixoraTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    content: MediaContent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 132.dp
) {
    Column(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("poster_card_${content.contentId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(FlixoraSurfaceElevated)
                .border(1.dp, FlixoraBorderSubtle, RoundedCornerShape(14.dp))
        ) {
            SafePosterImage(
                url = content.posterUrl,
                contentDescription = content.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(FlixoraScrimBottom)
            )
            // Type pill top-left
            Surface(
                color = Color(0xCC0A0B1D),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .border(0.5.dp, FlixoraPurple.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            ) {
                Text(
                    text = ContentTypes.displayLabel(content.type).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                    color = FlixoraCyanLight,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (content.duration.isNotBlank() && content.type == ContentTypes.MOVIE) {
                Text(
                    text = content.duration,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = FlixoraTextPrimary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = content.title,
            style = MaterialTheme.typography.titleSmall,
            color = FlixoraTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${content.releaseYear} • ${content.genre.substringBefore(",").trim()}",
            style = MaterialTheme.typography.bodySmall,
            color = FlixoraTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ContinueWatchingCard(
    progress: WatchProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = if (progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0.03f, 1f)
    } else 0.1f

    Column(
        modifier = modifier
            .width(196.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FlixoraSurface)
            .border(1.dp, FlixoraBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(FlixoraSurfaceElevated)
        ) {
            SafePosterImage(
                url = progress.posterUrl,
                contentDescription = progress.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55070714))
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color(0xCC0A0B1D))
                    .border(1.dp, FlixoraCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume ${progress.title}",
                    tint = FlixoraCyanLight,
                    modifier = Modifier.size(24.dp)
                )
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.BottomCenter),
                color = FlixoraCyan,
                trackColor = Color(0x66FFFFFF),
                strokeCap = StrokeCap.Butt
            )
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = progress.title,
                style = MaterialTheme.typography.titleSmall,
                color = FlixoraTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress.episodeLabel.isNotBlank()) {
                Text(
                    text = progress.episodeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = FlixoraCyanLight,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun HorizontalMediaRail(
    title: String,
    items: List<MediaContent>,
    onItemClick: (MediaContent) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAllClick: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(FlixoraPurple, FlixoraCyan)))
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FlixoraTextPrimary
                )
            }
            if (onSeeAllClick != null) {
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelMedium,
                    color = FlixoraCyanLight,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeAllClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${title}_${it.contentId}" }) { item ->
                MediaPosterCard(content = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
fun EmptyCatalogView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_empty_catalog),
            contentDescription = null,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, FlixoraBorderSubtle, RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = FlixoraTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = FlixoraTextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(Modifier.height(20.dp))
            FlixoraGradientButton(text = actionLabel, onClick = onActionClick)
        }
    }
}

@Composable
fun ShimmerLoadingScreen(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val brush = Brush.linearGradient(
        colors = listOf(FlixoraSurface, FlixoraSurfaceElevated, FlixoraViolet.copy(alpha = 0.18f), FlixoraSurface),
        start = Offset(translate - 400f, 0f),
        end = Offset(translate, 200f)
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(brush)
        )
        repeat(2) {
            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}
