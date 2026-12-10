package com.thejawnpaul.gptinvestor.core.platform

interface EmailAppOpener {
    fun canOpen(email: String): Boolean

    fun open(email: String): Boolean
}
