package com.thejawnpaul.gptinvestor.features.practice.domain

internal expect fun stripAccents(text: String): String

internal fun foldForSearch(text: String): String = stripAccents(text).lowercase().replace('’', '\'').trim()
