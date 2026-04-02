package com.example.coverage

/**
 * Enterprise implementation of [IConfig].
 *
 * Uses a corporate API base URL and passes URLs through unchanged.
 */
class EnterpriseConfig : IConfig {

    override fun getBaseUrl(): String = "https://enterprise.example.com/api"

    override fun processUrl(url: String): String = url
}
