package com.example.coverage

/**
 * Consumer implementation of [IConfig].
 *
 * Uses a consumer-facing API base URL and strips query parameters from
 * request URLs before they are sent to the network.
 */
class ConsumerConfig : IConfig {

    override fun getBaseUrl(): String = "https://consumer.example.com/api"

    /**
     * Strips query parameters from [url] (everything from `?` onwards).
     */
    override fun processUrl(url: String): String = url.substringBefore("?")
}
