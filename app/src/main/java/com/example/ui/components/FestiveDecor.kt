package com.example.ui.components

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Organic squircle shape inspired by Google Material 3 Expressive polygon tokens.
 * Cached lightweight Bezier outline — zero GPU overdraw and never blocks UI content.
 */
fun wobbleShape(base: Dp = 20.dp): Shape = ExpressivePillWaveShape(corners = base)
