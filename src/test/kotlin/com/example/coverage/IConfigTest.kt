package com.example.coverage

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

/**
 * Tests for [IConfig.forUser].
 *
 * ## Why these tests trigger the JaCoCo bug
 *
 * All call sites are Kotlin. When a Kotlin caller writes `IConfig.forUser(...)`,
 * the Kotlin compiler resolves the call **directly** to `IConfig$Companion.forUser(...)`,
 * bypassing the synthetic static bridge that `@JvmStatic` causes the Kotlin compiler
 * to emit on `IConfig.class` for Java interop.
 *
 * JaCoCo instruments the bridge but never sees it executed, so it reports
 * the closing `}` of [IConfig.forUser] as a missed instruction and line,
 * despite the method being fully exercised by these tests.
 *
 * To observe the bug:
 * 1. Run `./gradlew test jacocoTestReport`
 * 2. Open `build/reports/jacoco/test/html/index.html`
 * 3. Navigate to `com.example.coverage` → `IConfig`
 * 4. Observe `forUser` reported as 0% covered with 1 missed instruction
 */
class IConfigTest {

    @Test
    fun `forUser returns EnterpriseConfig when isConsumer is false`() {
        val config = IConfig.forUser(isConsumer = false)

        assertInstanceOf(EnterpriseConfig::class.java, config)
    }

    @Test
    fun `forUser returns ConsumerConfig when isConsumer is true`() {
        val config = IConfig.forUser(isConsumer = true)

        assertInstanceOf(ConsumerConfig::class.java, config)
    }

    @Test
    fun `EnterpriseConfig returns expected base URL`() {
        val config = IConfig.forUser(isConsumer = false)

        assert(config.getBaseUrl() == "https://enterprise.example.com/api")
    }

    @Test
    fun `ConsumerConfig strips query parameters from URL`() {
        val config = IConfig.forUser(isConsumer = true)
        val result = config.processUrl("https://consumer.example.com/resource?token=abc")

        assert(result == "https://consumer.example.com/resource")
    }
}
