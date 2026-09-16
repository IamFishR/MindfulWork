@file:OptIn(ExperimentalTextApi::class)

package com.app.mindfulwork.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.app.mindfulwork.R

private fun geist(weight: Int) = Font(
    resId = R.font.geist_wght,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val GeistSans = FontFamily(
    geist(100),
    geist(200),
    geist(300),
    geist(400),
    geist(500),
    geist(600),
    geist(700)
)

val QuoteSerif = FontFamily(
    Font(
        resId = R.font.newsreader_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400)
        )
    )
)
