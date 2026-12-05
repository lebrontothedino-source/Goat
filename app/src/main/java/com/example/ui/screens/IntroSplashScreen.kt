package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IntroSplashScreen(
    onFinished: () -> Unit
) {
    val wordAlpha = remember { Animatable(0f) }
    val wordScale = remember { Animatable(1.18f) }
    val flashPulse = remember { Animatable(0f) }
    val slashExpand = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            wordAlpha.animateTo(1f, tween(220, delayMillis = 90, easing = FastOutSlowInEasing))
        }
        launch {
            wordScale.animateTo(1f, tween(340, delayMillis = 90, easing = FastOutSlowInEasing))
        }
        launch {
            flashPulse.animateTo(1f, tween(520, delayMillis = 100, easing = LinearOutSlowInEasing))
        }
        launch {
            slashExpand.animateTo(1f, tween(420, delayMillis = 180, easing = FastOutSlowInEasing))
        }
        delay(1450)
        exitAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("intro_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                )
        )

        val compact = maxWidth < 500.dp
        val logoSize = if (compact) 46.dp else 68.dp
        val studioSize = if (compact) 34.sp else 54.sp
        val barWidth = if (compact) 160.dp else 260.dp

        // Kinetic studio flash rings & slash streak on crisp white background
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha.value }
        ) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val p = flashPulse.value
            if (p in 0.01f..0.99f) {
                val maxR = size.minDimension * 0.62f
                val flashStrength = (1f - p)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.24f * flashStrength),
                            CrimsonBlaze.copy(alpha = 0.12f * flashStrength),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * (0.25f + p * 0.9f)
                    ),
                    radius = maxR * (0.25f + p * 0.9f),
                    center = center
                )
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.55f * flashStrength),
                    radius = maxR * (0.14f + p * 0.55f),
                    center = center,
                    style = Stroke(width = (4.dp.toPx() * (1f - p * 0.7f)).coerceAtLeast(1f))
                )
                val sweepHalf = size.width * 0.36f * p
                drawLine(
                    color = CrimsonBlaze.copy(alpha = 0.45f * flashStrength),
                    start = Offset(center.x - sweepHalf, center.y),
                    end = Offset(center.x + sweepHalf, center.y),
                    strokeWidth = 3.dp.toPx() * (1f - p * 0.6f),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    alpha = wordAlpha.value * exitAlpha.value
                    scaleX = wordScale.value
                    scaleY = wordScale.value
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nado_studios_logo),
                    contentDescription = "Nado Studios Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(logoSize)
                        .clip(CircleShape)
                        .testTag("intro_studio_logo")
                )
                Text(
                    text = stringResource(R.string.intro_studio),
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = studioSize,
                    letterSpacing = if (compact) 1.5.sp else 3.sp,
                    color = ObsidianBg,
                    maxLines = 1,
                    modifier = Modifier.testTag("intro_studio_text")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .width(barWidth * slashExpand.value)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(ElectricCyan, CrimsonBlaze)
                        )
                    )
            )
        }

        Text(
            text = stringResource(R.string.intro_tap_continue),
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            color = Color(0xFF7B818E),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .alpha(wordAlpha.value * exitAlpha.value)
        )
    }
}
