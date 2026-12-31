package com.chessanalyzer.pro.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.chessanalyzer.pro.engine.EngineScore
import com.chessanalyzer.pro.ui.theme.AppColors

@Composable
fun VerticalEvalBar(
    score: EngineScore?,
    isFlipped: Boolean,
    modifier: Modifier = Modifier
) {
    val targetWhiteFraction = score?.toWhiteBarFraction() ?: 0.5f
    val animatedWhiteFraction by animateFloatAsState(
        targetValue = targetWhiteFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "evalBarFraction"
    )

    val whiteColor = Color(0xFFF1F5F9)
    val blackColor = Color(0xFF1E293B)

    Box(
        modifier = modifier
            .width(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isFlipped) whiteColor else blackColor)
            .border(1.dp, AppColors.Border, RoundedCornerShape(6.dp))
    ) {
        if (!isFlipped) {
            // White pieces at bottom: fill White bar upward from bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(animatedWhiteFraction)
                    .background(whiteColor)
            )
        } else {
            // Black pieces at bottom: fill Black bar upward from bottom
            val blackFraction = (1f - animatedWhiteFraction).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(blackFraction)
                    .background(blackColor)
            )
        }

        // Subtle center equality marker
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .background(AppColors.AccentCyan.copy(alpha = 0.55f))
                    .fillMaxHeight(0.008f)
            )
        }
    }
}
