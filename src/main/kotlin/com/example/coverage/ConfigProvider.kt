package com.example.coverage

/**
 * Selects an [IConfig] implementation based on whether the user is a consumer.
 *
 * A two-branch factory that selects between enterprise and consumer implementations
 * based on a boolean flag.
 *
 * Plain Kotlin function types (`() -> IConfig`) are used as providers to keep
 * this project dependency-free. The structural behaviour — lazily constructing
 * the chosen implementation on demand — mirrors a standard provider/factory pattern.
 *
 * @param enterpriseProvider factory lambda that creates the enterprise implementation
 * @param consumerProvider   factory lambda that creates the consumer implementation
 */
class ConfigProvider(
    private val enterpriseProvider: () -> IConfig,
    private val consumerProvider: () -> IConfig
) {

    /**
     * Returns the result of [consumerProvider] when [isConsumer] is `true`,
     * or the result of [enterpriseProvider] otherwise.
     *
     * @param isConsumer `true` for a consumer user; `false` for enterprise
     */
    fun provideFor(isConsumer: Boolean): IConfig =
        if (isConsumer) consumerProvider() else enterpriseProvider()
}
