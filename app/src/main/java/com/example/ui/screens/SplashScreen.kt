package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.DeveloperCredit
import com.example.ui.theme.FlixoraAccentGlow
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraPurpleLight
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val logoScale = remember { Animatable(0.65f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        textAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        delay(950)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBg),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(340.dp)
                .scale(pulseScale)
                .background(FlixoraAccentGlow, CircleShape)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(FlixoraPurple, FlixoraCyan)),
                        shape = RoundedCornerShape(30.dp)
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_flixora_icon,
                    contentDescription = "FLIXORA Emblem",
                    placeholder = painterResource(R.drawable.img_flixora_icon),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "FLIXORA",
                modifier = Modifier.alpha(textAlpha.value),
                style = TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    letterSpacing = 6.sp,
                    brush = Brush.linearGradient(
                        listOf(FlixoraTextPrimary, FlixoraPurpleLight, FlixoraCyanLight)
                    )
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "CINEMA • ANIME • SERIES",
                modifier = Modifier.alpha(textAlpha.value),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                color = FlixoraTextSecondary
            )
        }
        DeveloperCredit(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}
