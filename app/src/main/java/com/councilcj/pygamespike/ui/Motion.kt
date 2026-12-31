package com.councilcj.pygamespike.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/*
 * Drop-in replacements for the Compose animation entry points the UI uses. In low-end mode every
 * transition is skipped (values jump straight to their target), so weak phones never spend frames
 * on animation. Same names and parameters as the originals: files in this package simply don't
 * import the androidx versions.
 */

@Composable
fun animateFloatAsState(targetValue: Float, animationSpec: AnimationSpec<Float> = spring(), label: String = "FloatAnimation"): State<Float> =
    if (LocalLowEnd.current) rememberUpdatedState(targetValue)
    else androidx.compose.animation.core.animateFloatAsState(targetValue, animationSpec, label = label)

@Composable
fun animateIntAsState(targetValue: Int, animationSpec: AnimationSpec<Int> = spring(), label: String = "IntAnimation"): State<Int> =
    if (LocalLowEnd.current) rememberUpdatedState(targetValue)
    else androidx.compose.animation.core.animateIntAsState(targetValue, animationSpec, label = label)

@Composable
fun animateColorAsState(targetValue: Color, animationSpec: AnimationSpec<Color> = spring(), label: String = "ColorAnimation"): State<Color> =
    if (LocalLowEnd.current) rememberUpdatedState(targetValue)
    else androidx.compose.animation.animateColorAsState(targetValue, animationSpec, label = label)

@Composable
fun AnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn() + expandVertically(),
    exit: ExitTransition = fadeOut() + shrinkVertically(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val low = LocalLowEnd.current
    androidx.compose.animation.AnimatedVisibility(
        visible, modifier,
        if (low) EnterTransition.None else enter,
        if (low) ExitTransition.None else exit,
        label, content,
    )
}

@Composable
fun <S> AnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform = { fadeIn() togetherWith fadeOut() },
    contentAlignment: Alignment = Alignment.TopStart,
    label: String = "AnimatedContent",
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit,
) {
    val low = LocalLowEnd.current
    androidx.compose.animation.AnimatedContent(
        targetState, modifier,
        if (low) { { EnterTransition.None togetherWith ExitTransition.None } } else transitionSpec,
        contentAlignment, label, content = content,
    )
}
