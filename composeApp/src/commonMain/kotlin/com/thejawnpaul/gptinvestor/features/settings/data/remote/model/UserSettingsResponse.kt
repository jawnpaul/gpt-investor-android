package com.thejawnpaul.gptinvestor.features.settings.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val TIER_PREMIUM = "premium"

@Serializable
data class UserSettingsResponse(
    @SerialName("digest_delivery_hour") val digestDeliveryHour: Int? = null,
    @SerialName("digest_delivery_hour_is_default") val digestDeliveryHourIsDefault: Boolean? = null,
    @SerialName("digest_utc_hour") val digestUtcHour: Int? = null,
    @SerialName("notif_digest_enabled") val notifDigestEnabled: Boolean? = null,
    @SerialName("timezone_iana") val timezoneIana: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("utc_offset_minutes") val utcOffsetMinutes: Int? = null,
    @SerialName("tier") val tier: String? = null,
    @SerialName("is_trial") val isTrial: Boolean? = null,
    @SerialName("trial_expires_at") val trialExpiresAt: String? = null,
    @SerialName("notif_push_marketing") val notifPushMarketing: Boolean? = null,
    @SerialName("notif_push_reminder") val notifPushReminder: Boolean? = null,
    @SerialName("notif_email_marketing") val notifEmailMarketing: Boolean? = null,
    @SerialName("notif_email_reminder") val notifEmailReminder: Boolean? = null
)
