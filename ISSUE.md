# GitHub Issue Draft

**Repository**: https://github.com/jacoco/jacoco  
**Labels**: `bug`, `kotlin`

---

## Title

```
False "uncovered" line for @JvmStatic method in Kotlin interface companion object (synthetic Java-interop bridge never called by Kotlin callers)
```

---

## Body

### Summary

JaCoCo 0.8.14 incorrectly reports a `@JvmStatic` method inside a Kotlin **interface**
companion object as 0% covered (1 missed instruction on the closing brace line), even
though tests fully exercise the method and all assertions pass.

The root cause is that `kotlinc` emits a synthetic static bridge on the interface class
(`IConfig.class`) for Java interop, while the actual method body lives in the companion
class (`IConfig$Companion.class`). Kotlin call sites invoke the companion directly,
bypassing the bridge. JaCoCo instruments the bridge, never sees it executed, and
reports a false miss.

---

### Environment

| Component | Version    |
|-----------|------------|
| JaCoCo    | 0.8.14     |
| Kotlin    | 2.1.20     |
| Gradle    | 8.12       |
| JVM       | OpenJDK 17 |

---

### Reproducible Example

A self-contained plain-JVM Gradle project (no Android, no external dependencies) is
available at: _(paste your GitHub repo URL here after pushing)_

Clone and run with:

```bash
gradle wrapper --gradle-version 8.12
./gradlew test jacocoTestReport
```

All 4 tests pass. The HTML report at `build/reports/jacoco/test/html/index.html`
incorrectly shows `IConfig.forUser` as 0% covered.

#### Source: `IConfig.kt`

```kotlin
interface IConfig {

    fun getBaseUrl(): String
    fun processUrl(url: String): String

    companion object {

        @JvmStatic
        fun forUser(isConsumer: Boolean): IConfig {           // line 43 — covered via $Companion
            return ConfigProvider(                            // line 44 — covered via $Companion
                enterpriseProvider = { EnterpriseConfig() }, // line 44
                consumerProvider   = { ConsumerConfig() }    // line 45
            ).provideFor(isConsumer)                         // line 46
        }                                                     // line 47 — mi="1" ci="0" (false miss!)
    }
}
```

#### Test: `IConfigTest.kt`

```kotlin
@Test
fun `forUser returns EnterpriseConfig when isConsumer is false`() {
    val config = IConfig.forUser(isConsumer = false)   // Kotlin call site
    assertInstanceOf(EnterpriseConfig::class.java, config)
}

@Test
fun `forUser returns ConsumerConfig when isConsumer is true`() {
    val config = IConfig.forUser(isConsumer = true)    // Kotlin call site
    assertInstanceOf(ConsumerConfig::class.java, config)
}
```

Both tests pass. Two additional tests exercise `getBaseUrl()` and `processUrl()` on
the returned implementations, also via `IConfig.forUser(...)`.

---

### Observed XML Output

Inside `<class name="com/example/coverage/IConfig">`:

```xml
<method name="forUser" desc="(Z)Lcom/example/coverage/IConfig;" line="47">
  <counter type="INSTRUCTION" missed="1" covered="0"/>
  <counter type="BRANCH"      missed="0" covered="0"/>
  <counter type="LINE"        missed="1" covered="0"/>
  <counter type="COMPLEXITY"  missed="1" covered="0"/>
  <counter type="METHOD"      missed="1" covered="0"/>
</method>
```

Inside `<sourcefile name="IConfig.kt">`:

```xml
<!-- Lines 43-46 are covered (from IConfig$Companion); only the closing brace is missed -->
<line nr="43" mi="0" ci="6" mb="0" cb="0"/>
<line nr="44" mi="0" ci="5" mb="0" cb="0"/>
<line nr="45" mi="0" ci="5" mb="0" cb="0"/>
<line nr="46" mi="0" ci="2" mb="0" cb="0"/>
<line nr="47" mi="1" ci="0" mb="0" cb="0"/>  <!-- closing } — 1 missed, 0 covered -->
```

The companion class entry correctly shows full coverage:

```xml
<class name="com/example/coverage/IConfig$Companion" sourcefilename="IConfig.kt">
  <method name="forUser" desc="(Z)Lcom/example/coverage/IConfig;" line="43">
    <counter type="INSTRUCTION" missed="0" covered="8"/>
    <counter type="METHOD"      missed="0" covered="1"/>
  </method>
</class>
```

---

### Root Cause Analysis

When `@JvmStatic` appears inside a `companion object` of a Kotlin **interface**,
`kotlinc` emits two class files:

1. **`IConfig$Companion.class`** — the real method body.
2. **`IConfig.class`** — a synthetic static bridge for Java interop:

```
// javap -c IConfig.class  →  forUser:(Z)Lcom/example/coverage/IConfig;
0: getstatic     #N  // Field Companion:Lcom/example/coverage/IConfig$Companion;
3: iload_0
4: invokevirtual #M  // Method IConfig$Companion.forUser:(Z)Lcom/example/coverage/IConfig;
7: areturn
```

The bridge's `LineNumberTable` maps all its instructions to the **closing brace line**
of the `forUser` source — it is the only line number the bridge carries.

When a **Kotlin** caller writes `IConfig.forUser(...)`, the Kotlin compiler resolves the
invocation directly to `IConfig$Companion.forUser(...)`. The bridge is **not invoked**.
Only a **Java** caller (`IConfig.forUser(true)` from a `.java` file) goes through it.

Because all tests are Kotlin, the bridge is never executed. JaCoCo sees 1 missed
instruction on the bridge, mapped to the closing brace, and marks the entire `forUser`
method in `IConfig.class` as uncovered — a false negative.

---

### Distinction From Known Issues

| Issue | Subject | Why This Is Different |
|---|---|---|
| [#978](https://github.com/jacoco/jacoco/issues/978) | Kotlin interface `$DefaultImpls` | Concerns default method bodies compiled for JVM targets < Java 8, not `@JvmStatic` factory methods |
| [#1905](https://github.com/jacoco/jacoco/issues/1905) | Kotlin 2.2.0 binary-compat bridges | Bridges added for ABI stability across Kotlin version upgrades; not Java-interop bridges emitted by `@JvmStatic` |

The unique combination triggering this bug:
- `@JvmStatic` annotation
- Inside a `companion object`
- Inside an **interface** (not a class)
- Called **only from Kotlin** (Java-interop bridge is never reached)

---

### Expected Behaviour

Option **(a)** — preferred: JaCoCo should recognise that the synthetic static method on
`IConfig.class` is generated solely for Java interop and **suppress it from
line/instruction/method coverage metrics** of `IConfig.kt`. The bridge cannot be covered
without a Java caller, so it will always produce a false negative in Kotlin-only test
suites.

Option **(b)**: JaCoCo should **merge** coverage of the bridge with the companion method,
so that executing `IConfig$Companion.forUser` also counts the bridge as covered.

Either option would eliminate the misleading 0%-covered report that causes developers to
believe their factory method is untested.

---

### Workarounds

1. **Add a Java test** that calls `IConfig.forUser(...)` from a `.java` source file.
   This triggers the bridge and removes the false negative.

2. **Exclude `IConfig.class`** via a JaCoCo class-directory filter. This over-excludes
   any other coverable code in the interface (e.g., default method implementations).

3. **Remove `@JvmStatic`** if Java interop is not required. The companion method remains
   callable from Kotlin as `IConfig.forUser(...)` without the bridge.
