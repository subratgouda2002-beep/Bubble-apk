package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BubbleColor
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaTurquoise
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.SkyBlue
import kotlin.math.sin

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.75f) }
    val infinite = rememberInfiniteTransition(label = "splash_bubbles")
    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "float_phase"
    )

    LaunchedEffect(Unit) {
        logoScale.animateTo(1.04f, tween(550))
        logoScale.animateTo(1.0f, tween(250))
        progress.animateTo(1f, tween(1300))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SkyBlue, BubblozaPurple.copy(alpha = 0.85f), BubblozaPink.copy(alpha = 0.8f))
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Floating animated bubbles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = BubbleColor.entries
            for (i in 0 until 14) {
                val x = size.width * ((i * 0.17f + 0.08f) % 0.92f)
                val baseY = size.height * ((i * 0.13f + 0.1f) % 0.88f)
                val dy = sin(floatPhase + i * 0.9f) * 28f
                val r = 24f + (i % 4) * 16f
                val c = colors[i % colors.size]
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.lightColor, c.primaryColor.copy(alpha = 0.72f)),
                        center = Offset(x - r * 0.25f, baseY + dy - r * 0.25f),
                        radius = r * 1.2f
                    ),
                    radius = r,
                    center = Offset(x, baseY + dy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = r * 0.22f,
                    center = Offset(x - r * 0.3f, baseY + dy - r * 0.3f)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(136.dp)
                    .shadow(18.dp, CircleShape)
                    .clip(CircleShape)
                    .border(5.dp, Color.White, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bubbloza_icon_1795144088716),
                    contentDescription = "Bubbloza Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "BUBBLOZA",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(id = R.string.tagline),
                style = MaterialTheme.typography.titleLarge,
                color = BubblozaYellow,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(36.dp))

            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = BubblozaYellow,
                trackColor = Color.White.copy(alpha = 0.28f)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Loading 500 Levels & 10 Worlds...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}
