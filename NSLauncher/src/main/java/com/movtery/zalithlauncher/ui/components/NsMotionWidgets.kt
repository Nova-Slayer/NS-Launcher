/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.movtery.zalithlauncher.ui.theme.NsPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Lightweight, zero-FBO, zero-blur flowing ambient gradient mesh inspired by the NS Launcher logo
 * (Matte Obsidian base + muted dark moss, warm earth, slate, and graphite).
 * Automatically pauses when the app leaves RESUMED so background battery draw is zero.
 */
@Composable
fun NsAmbientMeshBackground(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val active = enabled && isResumed
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "ns_ambient_mesh")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ns_ambient_mesh_phase"
        )
    } else {
        null
    }

    Canvas(modifier = modifier) {
        drawRect(color = NsPalette.Canvas)
        if (!enabled) return@Canvas

        val w = size.width
        val h = size.height
        val t = phase?.value ?: 0.6f
        val maxDim = maxOf(w, h)

        // 4 muted, non-neon NS Launcher logo-inspired tones
        val moss = Color(0xFF18281C)      // grass block top (deep muted moss)
        val earth = Color(0xFF281D13)     // dirt block (muted warm umber)
        val slate = Color(0xFF161C27)     // cool matte night slate
        val graphite = Color(0xFF24242B)  // metallic NS sheen charcoal

        val c1 = Offset(
            x = w * (0.20f + 0.14f * sin(t)),
            y = h * (0.22f + 0.12f * cos(t * 0.9f))
        )
        val c2 = Offset(
            x = w * (0.82f + 0.12f * cos(t + 1.4f)),
            y = h * (0.76f + 0.12f * sin(t + 0.8f))
        )
        val c3 = Offset(
            x = w * (0.78f + 0.13f * sin(t * 0.8f + 2.6f)),
            y = h * (0.26f + 0.14f * cos(t + 2.1f))
        )
        val c4 = Offset(
            x = w * (0.24f + 0.13f * cos(t * 0.7f + 3.9f)),
            y = h * (0.78f + 0.10f * sin(t * 1.1f + 3.2f))
        )

        val r1 = maxDim * 0.62f
        val r2 = maxDim * 0.58f
        val r3 = maxDim * 0.56f
        val r4 = maxDim * 0.54f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(moss.copy(alpha = 0.72f), Color.Transparent),
                center = c1,
                radius = r1
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(earth.copy(alpha = 0.62f), Color.Transparent),
                center = c2,
                radius = r2
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(slate.copy(alpha = 0.66f), Color.Transparent),
                center = c3,
                radius = r3
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(graphite.copy(alpha = 0.56f), Color.Transparent),
                center = c4,
                radius = r4
            )
        )
    }
}

/**
 * True single-shape vector morph between Play triangle (▶) and Pause dual bars (❚❚).
 * One continuous interpolated polygon pair — zero icon swap, zero offscreen layers.
 */
@Composable
fun NsMorphPlayPauseIcon(
    showPause: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val progress = animateFloatAsState(
        targetValue = if (showPause) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ns_morph_play_pause"
    )
    val leftPath = remember { Path() }
    val rightPath = remember { Path() }

    Canvas(modifier = modifier) {
        val t = progress.value.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height

        // Left half: Play triangle left trapezoid -> Pause left vertical bar
        leftPath.reset()
        leftPath.moveTo(w * lerpF(0.22f, 0.22f, t), h * lerpF(0.16f, 0.18f, t))
        leftPath.lineTo(w * lerpF(0.535f, 0.42f, t), h * lerpF(0.335f, 0.18f, t))
        leftPath.lineTo(w * lerpF(0.535f, 0.42f, t), h * lerpF(0.665f, 0.82f, t))
        leftPath.lineTo(w * lerpF(0.22f, 0.22f, t), h * lerpF(0.84f, 0.82f, t))
        leftPath.close()

        // Right half: Play triangle right tip -> Pause right vertical bar
        rightPath.reset()
        rightPath.moveTo(w * lerpF(0.525f, 0.58f, t), h * lerpF(0.33f, 0.18f, t))
        rightPath.lineTo(w * lerpF(0.86f, 0.78f, t), h * lerpF(0.50f, 0.18f, t))
        rightPath.lineTo(w * lerpF(0.86f, 0.78f, t), h * lerpF(0.50f, 0.82f, t))
        rightPath.lineTo(w * lerpF(0.525f, 0.58f, t), h * lerpF(0.67f, 0.82f, t))
        rightPath.close()

        drawPath(path = leftPath, color = tint)
        drawPath(path = rightPath, color = tint)
    }
}

/**
 * Continuous symbol morph between a Copy stacked-rect icon and a Checkmark stroke.
 * Confirms actions in place directly on the button that triggered them.
 */
@Composable
fun NsMorphCopyCheckIcon(
    copied: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val progress = animateFloatAsState(
        targetValue = if (copied) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ns_morph_copy_check"
    )
    val checkPath = remember { Path() }

    Canvas(modifier = modifier) {
        val t = progress.value.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val strokeW = (minOf(w, h) * 0.10f).coerceAtLeast(1.5f)
        val copyAlpha = (1f - t * 1.45f).coerceIn(0f, 1f)
        val checkAlpha = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)

        if (copyAlpha > 0.01f) {
            val scale = 1f - 0.18f * t
            val pad = w * (1f - scale) * 0.5f
            val c = tint.copy(alpha = tint.alpha * copyAlpha)
            // Back sheet
            drawRoundRect(
                color = c,
                topLeft = Offset(pad + w * 0.18f * scale, pad + h * 0.14f * scale),
                size = Size(w * 0.50f * scale, h * 0.56f * scale),
                cornerRadius = CornerRadius(w * 0.08f),
                style = Stroke(width = strokeW)
            )
            // Front sheet
            drawRoundRect(
                color = c,
                topLeft = Offset(pad + w * 0.34f * scale, pad + h * 0.30f * scale),
                size = Size(w * 0.50f * scale, h * 0.56f * scale),
                cornerRadius = CornerRadius(w * 0.08f),
                style = Stroke(width = strokeW)
            )
        }

        if (checkAlpha > 0.01f) {
            val c = tint.copy(alpha = tint.alpha * checkAlpha)
            val s = 0.72f + 0.28f * checkAlpha
            val cx = w * 0.5f
            val cy = h * 0.5f
            checkPath.reset()
            checkPath.moveTo(cx + (w * 0.20f - cx) * s, cy + (h * 0.54f - cy) * s)
            checkPath.lineTo(cx + (w * 0.42f - cx) * s, cy + (h * 0.75f - cy) * s)
            checkPath.lineTo(cx + (w * 0.82f - cx) * s, cy + (h * 0.28f - cy) * s)
            drawPath(
                path = checkPath,
                color = c,
                style = Stroke(width = strokeW * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Single continuous shape morph between Plus (+) and Close (×) via smooth 45-degree rotation.
 */
@Composable
fun NsMorphPlusCloseIcon(
    isOpen: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val rotation = animateFloatAsState(
        targetValue = if (isOpen) 45f else 0f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ns_morph_plus_close"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = rotation.value
        }
    ) {
        val w = size.width
        val h = size.height
        val strokeW = (minOf(w, h) * 0.14f).coerceAtLeast(1.6f)
        val inset = minOf(w, h) * 0.18f
        drawLine(
            color = tint,
            start = Offset(inset, h / 2f),
            end = Offset(w - inset, h / 2f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w / 2f, inset),
            end = Offset(w / 2f, h - inset),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
