package com.example.mymedifetchproject.medifetch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {

    val darkTeal = Color(0xFF2E5B5B)
    val mintGreen = Color(0xFF4DB6AC)
    val oceanBlue = Color(0xFF1976D2)

    val logoProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(2000, easing = LinearOutSlowInEasing),
        label = "logoAnimation"
    )

    var showText by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(2200)
        showText = true
        delay(2000)
        onAnimationFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Canvas(modifier = Modifier.size(260.dp)) {
                val strokeW = 38f // Bolder, architectural stroke
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.minDimension / 2.8f

                // Connection Points
                val leftTorsionX = center.x - radius
                val rightTorsionX = center.x + radius
                val topY = center.y - 40f
                val bottomY = center.y + 50f

                // 1. THE CIRCLE (Base Structure)
                drawArc(
                    color = darkTeal,
                    startAngle = -90f,
                    sweepAngle = 360f * logoProgress,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2)
                )

                // 2. THE INTERLOCKED M-F PATH
                val logoPath = Path().apply {
                    // M starts as a diagonal slash from the circle's left edge
                    moveTo(leftTorsionX + (strokeW/2), center.y + 10f)
                    lineTo(center.x - 30f, topY)      // Up to first peak
                    lineTo(center.x, center.y + 10f)  // Tight V-notch
                    lineTo(center.x + 35f, topY)      // Up to Shared Pillar top
                    lineTo(center.x + 35f, bottomY)   // Down to Shared Pillar bottom
                }

                drawPath(
                    path = logoPath,
                    color = mintGreen,
                    style = Stroke(
                        width = strokeW,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.cornerPathEffect(8f)
                    )
                )

                // 3. THE "F" ARMS (Connecting back to the circle)
                if (logoProgress > 0.6f) {
                    val armAnim = (logoProgress - 0.6f) / 0.4f

                    // Top Arm: Connects shared pillar to the right side of the circle
                    drawLine(
                        color = darkTeal,
                        start = Offset(center.x + 35f, topY + 5f),
                        end = Offset(center.x + 35f + ((rightTorsionX - (center.x + 35f)) * armAnim), topY + 5f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Butt
                    )

                    // Middle "Splash" Arm
                    drawLine(
                        color = oceanBlue,
                        start = Offset(center.x + 35f, center.y + 15f),
                        end = Offset(center.x + 35f + (60f * armAnim), center.y + 15f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.height(60.dp))

            AnimatedVisibility(
                visible = showText,
                enter = fadeIn(tween(1000)) + slideInVertically { 20 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Medi Fetch",
                        color = darkTeal,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp
                    )
                    Text(
                        text = "Your Health, Our Priority",
                        color = Color.Gray,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreview() {
    SplashScreen(onAnimationFinished = {})
}