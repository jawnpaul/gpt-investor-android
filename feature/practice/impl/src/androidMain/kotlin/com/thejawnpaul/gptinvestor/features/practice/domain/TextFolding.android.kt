package com.thejawnpaul.gptinvestor.features.practice.domain

import java.text.Normalizer

private val combiningMarks = Regex("\\p{Mn}+")

internal actual fun stripAccents(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(combiningMarks, "")
