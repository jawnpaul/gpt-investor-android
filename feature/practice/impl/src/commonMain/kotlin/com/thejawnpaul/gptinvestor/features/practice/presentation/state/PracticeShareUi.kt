package com.thejawnpaul.gptinvestor.features.practice.presentation.state

sealed interface PracticeShareUi {
    data object Loading : PracticeShareUi

    data object Failed : PracticeShareUi

    class Ready(val image: ByteArray) : PracticeShareUi
}
