package com.droiddeck.launcher.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** The app's progress bars: Material 3 Expressive's wavy line in the current accent. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LinearProgressIndicator(
    progress: () -> Float, modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.signal, trackColor: Color = LocalPalette.current.selected,
) = LinearWavyProgressIndicator(progress = { progress().coerceIn(0f, 1f) }, modifier = modifier, color = color, trackColor = trackColor)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.signal, trackColor: Color = LocalPalette.current.selected,
) = LinearWavyProgressIndicator(modifier = modifier, color = color, trackColor = trackColor)

/** A page waiting for its content: the shape that keeps changing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BusyShape(modifier: Modifier = Modifier) = LoadingIndicator(modifier = modifier, color = LocalPalette.current.signal)
