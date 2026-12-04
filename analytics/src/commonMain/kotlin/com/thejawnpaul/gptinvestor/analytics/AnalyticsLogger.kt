package com.thejawnpaul.gptinvestor.analytics

interface AnalyticsLogger {
    fun logEvent(eventName: String, params: Map<String, Any>)
    fun logViewEvent(screenName: String)
    fun identifyUser(eventName: String, params: Map<String, Any>)
    fun resetUser(eventName: String)
    fun setUserProperty(name: String, value: String) {}
    fun setUserPropertiesOnce(properties: Map<String, String>) {}
}
