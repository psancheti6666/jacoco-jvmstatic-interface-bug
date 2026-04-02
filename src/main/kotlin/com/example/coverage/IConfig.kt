package com.example.coverage

/**
 * Configuration interface with two implementations: enterprise and consumer.
 *
 * The companion object's [forUser] factory method is annotated with [@JvmStatic]
 * so Java callers can invoke it without the `IConfig.Companion.` qualifier.
 *
 * ## JaCoCo Bug
 *
 * Despite tests fully exercising [forUser] (all assertions pass), JaCoCo 0.8.14
 * reports the closing brace of [forUser] as a coverable-but-uncovered line with
 * 1 missed instruction and 0% method coverage. See [README.md] for a full
 * explanation and the `ISSUE.md` for the upstream JaCoCo bug report.
 */
interface IConfig {

    /**
     * Returns the base URL for API calls appropriate to this configuration.
     */
    fun getBaseUrl(): String

    /**
     * Processes a raw request URL before it is sent to the network.
     *
     * @param url the raw URL to process
     * @return the processed URL
     */
    fun processUrl(url: String): String

    companion object {

        /**
         * Returns the appropriate [IConfig] implementation for the given user type.
         *
         * Uses [ConfigProvider] to choose between [EnterpriseConfig] (enterprise/default)
         * and [ConsumerConfig] (consumer/personal) based on [isConsumer].
         *
         * @param isConsumer `true` for a consumer (personal) user; `false` for enterprise.
         */
        @JvmStatic
        fun forUser(isConsumer: Boolean): IConfig {
            return ConfigProvider(
                enterpriseProvider = { EnterpriseConfig() },
                consumerProvider   = { ConsumerConfig() }
            ).provideFor(isConsumer)
        }
    }
}
