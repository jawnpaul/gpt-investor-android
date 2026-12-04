package com.thejawnpaul.gptinvestor.analytics.composite

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.analytics.di.FirebaseAnalytics
import com.thejawnpaul.gptinvestor.analytics.di.MixpanelAnalytics
import org.koin.core.annotation.Singleton

@Singleton(binds = [AnalyticsLogger::class])
class CompositeLogger(
    @param:FirebaseAnalytics private val firebaseLogger: AnalyticsLogger,
    @param:MixpanelAnalytics private val mixpanelLogger: AnalyticsLogger
) :
    AnalyticsLogger {

    override fun logEvent(
        eventName: String,
        params: Map<String, Any>
    ) {
        firebaseLogger.logEvent(eventName = eventName, params = params)
        mixpanelLogger.logEvent(eventName = eventName, params = params)
    }

    override fun logViewEvent(screenName: String) {
        firebaseLogger.logViewEvent(screenName = screenName)
        mixpanelLogger.logViewEvent(screenName = screenName)
    }

    override fun identifyUser(
        eventName: String,
        params: Map<String, Any>
    ) {
        firebaseLogger.identifyUser(eventName = eventName, params = params)
        mixpanelLogger.identifyUser(eventName = eventName, params = params)
    }

    override fun resetUser(eventName: String) {
        firebaseLogger.resetUser(eventName)
        mixpanelLogger.resetUser(eventName)
    }

    override fun setUserProperty(name: String, value: String) {
        firebaseLogger.setUserProperty(name, value)
        mixpanelLogger.setUserProperty(name, value)
    }

    override fun setUserPropertiesOnce(properties: Map<String, String>) {
        mixpanelLogger.setUserPropertiesOnce(properties)
    }
}