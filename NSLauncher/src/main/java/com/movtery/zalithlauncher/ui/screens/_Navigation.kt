/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.scene.Scene
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.utils.animation.SwapClock
import com.movtery.zalithlauncher.utils.animation.SwapTimeline
import kotlin.reflect.KClass

/**
 * 兼容嵌套NavDisplay的返回事件处理
 */
fun <E: TitledNavKey> onBack(currentBackStack: NavBackStack<E>) {
    when (val key = currentBackStack.lastOrNull()) {
        //普通的屏幕，直接退出当前堆栈的上层
        is NormalNavKey -> currentBackStack.removeLastOrNull()
        is BackStackNavKey<*> -> {
            if (key.backStack.size <= 1) {
                //嵌套屏幕的堆栈处于最后一个屏幕的状态
                //可以退出当前堆栈的上层了
                currentBackStack.removeLastOrNull()
            } else {
                //退出子堆栈的上层屏幕
                key.backStack.removeLastOrNull()
            }
        }
    }
}

fun <E: TitledNavKey> NavBackStack<E>.navigateOnce(key: E) {
    if (key == lastOrNull()) return //防止反复加载
    clearWith(key)
}

fun <E: TitledNavKey> NavBackStack<E>.navigateTo(screenKey: E, useClassEquality: Boolean = false) {
    val current = lastOrNull()
    if (useClassEquality) {
        if (current != null && screenKey::class == current::class) return //防止反复加载
    } else {
        if (screenKey == current) return //防止反复加载
    }
    add(screenKey)
}

fun <E: TitledNavKey> NavBackStack<E>.removeAndNavigateTo(remove: KClass<*>, screenKey: E, useClassEquality: Boolean = false) {
    removeIf { key ->
        key::class == remove
    }
    navigateTo(screenKey, useClassEquality)
}

fun <E: TitledNavKey> NavBackStack<E>.removeAndNavigateTo(removes: List<KClass<*>>, screenKey: E, useClassEquality: Boolean = false) {
    removeIf { key ->
        key::class in removes
    }
    navigateTo(screenKey, useClassEquality)
}

/**
 * 清除所有栈，并加入指定的key
 */
fun <E: TitledNavKey> NavBackStack<E>.clearWith(navKey: E) {
    val targetClass = navKey::class.java
    if (none { it::class.java == targetClass }) {
        //提前加入，避免让 Nav3 看到空帧
        add(navKey)
    }
    removeIf { it::class.java != targetClass }
}

/**
 * 清除指定的key
 */
fun <E: TitledNavKey> NavBackStack<E>.clearKeys(vararg navKeys: E) {
    val classes = navKeys.map { it::class.java }
    removeIf { it::class.java in classes }
}

fun <E: TitledNavKey> NavBackStack<E>.addIfEmpty(navKey: E) {
    if (isEmpty()) {
        add(navKey)
    }
}

/**
 * Shared silky glide curve (Material 3 emphasized decelerate) — GPU-only transforms,
 * zero blur or idle overhead.
 */
object NsMotion {
    // Crisp decisive enter/move easing curve — zero sluggish start, silky settle
    val GlideEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    const val TAB_ENTER_MS = 220
    const val TAB_EXIT_MS = 160
    const val PUSH_ENTER_MS = 210
    const val PUSH_EXIT_MS = 150

    /** Returns +1 when moving right across root tabs, -1 when moving left, 0 otherwise. */
    fun tabDirection(fromIndex: Int?, toIndex: Int?): Int = when {
        fromIndex == null || toIndex == null || fromIndex == toIndex -> 0
        toIndex > fromIndex -> 1
        else -> -1
    }
}

@Composable
fun rememberSwapTween(): FiniteAnimationSpec<Float> = remember {
    tween(durationMillis = 150, easing = NsMotion.GlideEasing)
}

/**
 * Pure GPU translationX + alpha forward transition (zero scale/offscreen texture, zero sizeTransform clip).
 */
@Composable
fun <T : Any> rememberTransitionSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    remember {
        {
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.PUSH_ENTER_MS, easing = NsMotion.GlideEasing),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 180, easing = NsMotion.GlideEasing)
                ),
                initialContentExit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.PUSH_EXIT_MS, easing = NsMotion.GlideEasing),
                    targetOffsetX = { fullWidth -> -(fullWidth * 0.05f).toInt() }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 130, easing = NsMotion.GlideEasing)
                ),
                sizeTransform = null
            )
        }
    }

/**
 * Pure GPU translationX + alpha pop transition mirroring forward push.
 */
@Composable
fun <T : Any> rememberPopTransitionSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    remember {
        {
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.PUSH_ENTER_MS, easing = NsMotion.GlideEasing),
                    initialOffsetX = { fullWidth -> -(fullWidth * 0.05f).toInt() }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 180, easing = NsMotion.GlideEasing)
                ),
                initialContentExit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.PUSH_EXIT_MS, easing = NsMotion.GlideEasing),
                    targetOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 130, easing = NsMotion.GlideEasing)
                ),
                sizeTransform = null
            )
        }
    }

/**
 * Directional silky glide for bottom-nav root tab switching (GPU translationX + alpha only, no size clip).
 */
@Composable
fun <T : Any> rememberDirectionalTabTransitionSpec(
    directionProvider: () -> Int
): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    remember(directionProvider) {
        {
            val dir = directionProvider()
            val sign = if (dir < 0) -1 else 1
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.TAB_ENTER_MS, easing = NsMotion.GlideEasing),
                    initialOffsetX = { fullWidth -> sign * (fullWidth * 0.09f).toInt() }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 180, easing = NsMotion.GlideEasing)
                ),
                initialContentExit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = NsMotion.TAB_EXIT_MS, easing = NsMotion.GlideEasing),
                    targetOffsetX = { fullWidth -> -sign * (fullWidth * 0.06f).toInt() }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 130, easing = NsMotion.GlideEasing)
                ),
                sizeTransform = null
            )
        }
    }