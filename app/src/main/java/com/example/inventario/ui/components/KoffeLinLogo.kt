package com.example.inventario.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.R

@Composable
fun KoffeLinLogo(
    modifier: Modifier = Modifier,
    size: Int = 120,
    showText: Boolean = true,
    textSize: Int = 16
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Logo de KoffeLin
        Card(
            modifier = Modifier.size(size.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Tu logo real de KoffeLin
                Image(
                    painter = painterResource(id = R.drawable.logo_koffelin),
                    contentDescription = "Logo de KoffeLin",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        
        // Texto del logo (opcional)
        if (showText) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "KoffeLin",
                fontSize = textSize.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2D1B1A), // DarkBrown más oscuro para mejor contraste sobre fondo beige
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun KoffeLinLogoSmall(
    modifier: Modifier = Modifier
) {
    KoffeLinLogo(
        modifier = modifier,
        size = 60,
        showText = false,
        textSize = 12
    )
}

@Composable
fun KoffeLinLogoLarge(
    modifier: Modifier = Modifier
) {
    KoffeLinLogo(
        modifier = modifier,
        size = 150,
        showText = true,
        textSize = 20
    )
}

@Composable
fun AnimatedLogo(size: Int = 32) {
    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    Image(
        painter = painterResource(id = R.drawable.logo_koffelin),
        contentDescription = "Logo KoffeLin",
        modifier = Modifier
            .size(size.dp)
            .rotate(rotation),
        contentScale = ContentScale.Fit
    )
}
