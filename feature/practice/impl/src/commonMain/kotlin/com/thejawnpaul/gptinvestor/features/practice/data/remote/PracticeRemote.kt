package com.thejawnpaul.gptinvestor.features.practice.data.remote

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive

internal object DecimalStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DecimalString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String =
        (decoder as? JsonDecoder)?.decodeJsonElement()?.jsonPrimitive?.content ?: decoder.decodeString()

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

@Serializable
internal data class MoneyRemote(val amount: Long, val currency: String)

@Serializable
internal data class RateRemote(
    @SerialName("naira_per_dollar") val nairaPerDollar: String,
    @SerialName("as_of") val asOf: Long? = null
)

@Serializable
internal data class MarketsResponse(
    val practice: Boolean = false,
    val markets: List<MarketRemote> = emptyList(),
    @SerialName("starting_cash") val startingCash: MoneyRemote? = null,
    @SerialName("buy_reasons") val buyReasons: List<ReasonRemote>? = null,
    @SerialName("leaderboard_holdings") val leaderboardHoldings: Boolean = false,
    @SerialName("share_cards") val shareCards: Boolean = false
)

@Serializable
internal data class ReasonRemote(val id: String? = null, val label: String? = null)

@Serializable
internal data class MarketRemote(
    val market: String,
    val currency: String,
    @SerialName("fractional_shares") val fractionalShares: Boolean = false,
    @SerialName("is_open") val isOpen: Boolean = false,
    @SerialName("next_open") val nextOpen: Long? = null,
    @SerialName("minimum_buy") val minimumBuy: MoneyRemote,
    @SerialName("fill_price") val fillPrice: String? = null
)

@Serializable
internal data class AccountResponse(val account: AccountRemote)

@Serializable
internal data class AccountRemote(
    @SerialName("opened_at") val openedAt: Long? = null,
    @SerialName("starting_cash") val startingCash: MoneyRemote,
    val cash: MoneyRemote,
    @SerialName("held_cash") val heldCash: MoneyRemote,
    val valuation: ValuationRemote,
    val holdings: List<HoldingRemote> = emptyList(),
    @SerialName("open_orders") val openOrders: List<OrderRemote> = emptyList(),
    @SerialName("trade_count") val tradeCount: Int? = null,
    @SerialName("circles_question") val circlesQuestion: CirclesQuestionRemote? = null,
    @SerialName("starting_cash_choice") val startingCashChoice: StartingCashChoiceRemote? = null,
    @SerialName("check_in") val checkIn: CheckInReminderRemote? = null
)

@Serializable
internal data class CheckInReminderRemote(val ticker: String? = null, val name: String? = null)

@Serializable
internal data class CheckInResponse(@SerialName("check_in") val checkIn: CheckInRemote)

@Serializable
internal data class CheckInRemote(
    val ticker: String,
    val name: String? = null,
    val market: String,
    val status: String,
    val value: MoneyRemote,
    @SerialName("gain_pct") val gainPct: Double? = null,
    val benchmark: BenchmarkRemote? = null,
    val reason: ReasonRemote? = null,
    val answer: String? = null
)

@Serializable
internal data class BenchmarkRemote(val name: String, @SerialName("change_pct") val changePct: Double)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class CheckInAnswerRequest(
    val answer: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val reason: String? = null
)

@Serializable
internal data class StartingCashChoiceRemote(
    val min: MoneyRemote? = null,
    val max: MoneyRemote? = null,
    val step: MoneyRemote? = null,
    val suggested: MoneyRemote? = null,
    @SerialName("quick_picks") val quickPicks: List<MoneyRemote>? = null
)

@Serializable
internal data class PickStartingCashRequest(val amount: Long)

@Serializable
internal data class CirclesQuestionRemote(val options: List<CirclesOptionRemote>? = null)

@Serializable
internal data class CirclesOptionRemote(val id: String? = null, val label: String? = null)

@Serializable
internal data class CirclesInterestRequest(val who: String)

@Serializable
internal data class CirclesInterestResponse(val who: String? = null)

@Serializable
internal data class ValuationRemote(
    val total: MoneyRemote,
    val gain: MoneyRemote,
    @SerialName("return_pct") val returnPct: Double = 0.0,
    val rate: RateRemote? = null,
    @SerialName("as_of") val asOf: Long? = null
)

@Serializable
internal data class HoldingRemote(
    val ticker: String,
    val name: String,
    val market: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    @Serializable(with = DecimalStringSerializer::class) val shares: String,
    @Serializable(with = DecimalStringSerializer::class) @SerialName("held_shares") val heldShares: String = "0",
    val price: MoneyRemote,
    @SerialName("price_as_of") val priceAsOf: Long? = null,
    val value: MoneyRemote,
    @SerialName("value_local") val valueLocal: MoneyRemote? = null,
    val cost: MoneyRemote,
    @SerialName("cost_local") val costLocal: MoneyRemote? = null,
    val gain: MoneyRemote,
    @SerialName("gain_pct") val gainPct: Double = 0.0,
    val reason: ReasonRemote? = null,
    @SerialName("bought_at") val boughtAt: Long? = null
)

@Serializable
internal data class OrderRemote(
    val id: String,
    val ticker: String,
    val market: String,
    val name: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    val side: String,
    val status: String,
    val amount: MoneyRemote? = null,
    @Serializable(with = DecimalStringSerializer::class)
    @SerialName("shares_requested")
    val sharesRequested: String? = null,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("fills_at") val fillsAt: Long? = null,
    @SerialName("cancellable_until") val cancellableUntil: Long? = null,
    val fill: FillRemote? = null,
    val failure: FailureRemote? = null,
    val reason: ReasonRemote? = null
)

@Serializable
internal data class FillRemote(
    @SerialName("filled_at") val filledAt: Long? = null,
    @Serializable(with = DecimalStringSerializer::class) val shares: String,
    val price: MoneyRemote,
    val rate: RateRemote? = null,
    val total: MoneyRemote,
    @SerialName("total_local") val totalLocal: MoneyRemote? = null,
    @SerialName("left_over") val leftOver: MoneyRemote? = null,
    val gain: MoneyRemote? = null,
    @SerialName("gain_local") val gainLocal: MoneyRemote? = null
)

@Serializable
internal data class FailureRemote(
    val code: String,
    val message: String? = null,
    val minimum: MoneyRemote? = null,
    @SerialName("share_price") val sharePrice: MoneyRemote? = null
)

@Serializable
internal data class RatesResponse(val buy: RateRemote, val sell: RateRemote)

@Serializable
internal data class PreviewResponse(val preview: PreviewRemote)

@Serializable
internal data class PreviewRemote(
    val ticker: String,
    val market: String,
    val side: String,
    @Serializable(with = DecimalStringSerializer::class) val shares: String,
    val price: MoneyRemote,
    val rate: RateRemote? = null,
    val total: MoneyRemote,
    @SerialName("total_local") val totalLocal: MoneyRemote? = null,
    @SerialName("left_over") val leftOver: MoneyRemote? = null,
    val queued: Boolean = false,
    val estimate: Boolean = false,
    @SerialName("fills_at") val fillsAt: Long? = null,
    @SerialName("cancellable_until") val cancellableUntil: Long? = null
)

@Serializable
internal data class OrderResponse(
    val order: OrderRemote,
    val account: AccountRemote? = null,
    @SerialName("real_money_ask") val realMoneyAsk: JsonElement? = null
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class OrderRequestRemote(
    val ticker: String,
    val side: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val amount: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val shares: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val reason: String? = null
)

@Serializable
internal data class SaveReasonRequest(val reason: String?)

@Serializable
internal data class RealMoneyShownRequest(@SerialName("order_id") val orderId: String)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class RealMoneyAnswerRequest(
    @EncodeDefault(EncodeDefault.Mode.NEVER) val answer: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val market: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val country: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val amount: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val notify: Boolean? = null
)

@Serializable
internal data class RealMoneyAskRemote(val markets: List<RealMoneyMarketRemote>)

@Serializable
internal data class RealMoneyMarketRemote(
    val id: String,
    val name: String,
    val amounts: List<RealMoneyAmountRemote> = emptyList(),
    val place: String? = null
)

@Serializable
internal data class RealMoneyAmountRemote(val id: String, val label: String)

@Serializable
internal data class SupportedCountriesResponse(
    val countries: List<SupportedCountryRemote>,
    val currencies: List<SupportedCurrencyRemote>
)

@Serializable
internal data class SupportedCountryRemote(
    val code: String,
    val name: String,
    val currency: String,
    val place: String? = null
)

@Serializable
internal data class SupportedCurrencyRemote(val code: String, val amounts: List<RealMoneyAmountRemote>)

@Serializable
internal data class TradesResponse(
    val trades: List<OrderRemote> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
    val summary: TradesSummaryRemote? = null
)

@Serializable
internal data class TradesSummaryRemote(
    val trades: Int,
    @SerialName("gain_from_sales") val gainFromSales: MoneyRemote? = null
)

@Serializable
internal data class LeaderboardResponse(
    val period: String,
    val players: Int = 0,
    @SerialName("as_of") val asOf: Long? = null,
    val page: Int = 1,
    @SerialName("has_more") val hasMore: Boolean = false,
    val entries: List<LeaderboardEntryRemote> = emptyList()
)

@Serializable
internal data class LeaderboardEntryRemote(
    val rank: Int,
    @SerialName("investor_number") val investorNumber: Long,
    @SerialName("return_pct") val returnPct: Double,
    @SerialName("country_code") val countryCode: String? = null,
    @SerialName("country_flag") val countryFlag: String? = null
)

@Serializable
internal data class StandingResponse(
    val period: String,
    val players: Int = 0,
    @SerialName("as_of") val asOf: Long? = null,
    val ranked: Boolean = false,
    val rank: Int? = null,
    @SerialName("investor_number") val investorNumber: Long? = null,
    @SerialName("return_pct") val returnPct: Double? = null,
    @SerialName("country_code") val countryCode: String? = null,
    @SerialName("country_flag") val countryFlag: String? = null
)

@Serializable
internal data class InvestorHoldingsResponse(val holdings: List<InvestorHoldingRemote> = emptyList())

@Serializable
internal data class InvestorHoldingRemote(
    val ticker: String,
    val name: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("gain_pct") val gainPct: Double,
    val reason: ReasonRemote? = null
)

@Serializable
internal data class SuggestionsResponse(val stocks: List<SuggestionRemote> = emptyList())

@Serializable
internal data class SuggestionRemote(
    val ticker: String,
    val name: String,
    val market: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    val price: MoneyRemote,
    @SerialName("change_pct") val changePct: Double,
    val reason: String
)

@Serializable
internal data class SearchResponse(val sections: List<SearchSectionRemote> = emptyList())

@Serializable
internal data class SearchSectionRemote(val id: String, val items: List<SearchItemRemote> = emptyList())

@Serializable
internal data class SearchItemRemote(
    val ticker: String,
    val name: String,
    val market: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    val price: MoneyRemote,
    @SerialName("change_pct") val changePct: Double
)

@Serializable
internal data class PracticeErrorRemote(
    val error: String? = null,
    val message: String? = null,
    val minimum: MoneyRemote? = null,
    @SerialName("share_price") val sharePrice: MoneyRemote? = null,
    val available: JsonElement? = null,
    val order: JsonElement? = null
)
