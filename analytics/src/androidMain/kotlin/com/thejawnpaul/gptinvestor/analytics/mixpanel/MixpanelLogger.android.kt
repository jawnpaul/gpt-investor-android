package com.thejawnpaul.gptinvestor.analytics.mixpanel

import android.content.Context
import com.mixpanel.android.mpmetrics.MixpanelAPI
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.analytics.BuildConfig
import com.thejawnpaul.gptinvestor.analytics.di.MixpanelAnalytics
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject
import org.koin.core.annotation.Singleton

@Singleton(binds = [AnalyticsLogger::class])
@MixpanelAnalytics
actual class MixpanelLogger(context: Context) : AnalyticsLogger {
    private val mixpanel = MixpanelAPI.getInstance(context, BuildConfig.MIXPANEL_TOKEN, true)
    private val onceSuperProperties = ConcurrentHashMap<String, String>()

    actual override fun logEvent(
        eventName: String,
        params: Map<String, Any>
    ) {
        val props = JSONObject()
        params.forEach { (key, value) ->
            props.put(key, value)
        }
        mixpanel.track(eventName, props)
    }

    actual override fun logViewEvent(screenName: String) {

    }

    actual override fun identifyUser(eventName: String, params: Map<String, Any>) {
        val eventProps = JSONObject()
        params.forEach { (key, value) ->
            if (key != "email") {
                eventProps.put(key, value)
            }
        }
        mixpanel.track(eventName, eventProps)
        val props = JSONObject()
        params.forEach { (key, value) ->
            if (key != "user_id") {
                props.put(key, value)
            }
        }
        mixpanel.identify(params["user_id"].toString(), true)
        mixpanel.people.set(props)
    }

    actual override fun resetUser(eventName: String) {
        mixpanel.track(eventName)
        mixpanel.reset()
        if (onceSuperProperties.isNotEmpty()) {
            mixpanel.registerSuperPropertiesOnceMap(onceSuperProperties.toMap())
        }
    }

    actual override fun setUserProperty(name: String, value: String) {
        mixpanel.registerSuperPropertiesMap(mapOf(name to value))
        mixpanel.people.set(name, value)
    }

    override fun setUserPropertiesOnce(properties: Map<String, String>) {
        properties.forEach { (name, value) -> onceSuperProperties.putIfAbsent(name, value) }
        mixpanel.registerSuperPropertiesOnceMap(properties)
        mixpanel.people.setOnceMap(properties)
    }
}