package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk

data class RealMoneyPrompt(val orderId: String, val ask: RealMoneyAsk)

data class RealMoneyUiState(val sheet: RealMoneySheetUi? = null)

data class RealMoneySheetUi(val orderId: String, val step: RealMoneyStepUi, val closing: Boolean = false)

sealed interface RealMoneyStepUi {
    data object Question : RealMoneyStepUi

    sealed interface Pick : RealMoneyStepUi {
        val canContinue: Boolean
    }

    data class Market(val options: List<RealMoneyOptionUi>, override val canContinue: Boolean) : Pick

    data class Country(val query: String, val content: CountryListUi, override val canContinue: Boolean) : Pick

    data class Amount(val options: List<RealMoneyOptionUi>, override val canContinue: Boolean) : Pick

    data class Thanks(val place: String, val saving: Boolean, val failed: Boolean) : RealMoneyStepUi
}

data class RealMoneyOptionUi(val id: String, val label: String, val selected: Boolean)

sealed interface CountryListUi {
    data object Loading : CountryListUi

    data object Error : CountryListUi

    data object NoMatches : CountryListUi

    data class Countries(val options: List<RealMoneyOptionUi>) : CountryListUi
}

enum class RealMoneyMessage { Answered, WillNotify }
