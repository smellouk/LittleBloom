package io.github.smellouk.littlebloom.di

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.platform.androidPlatformModule
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.context.stopKoin
import org.koin.core.error.DefinitionParameterException
import org.koin.core.error.NoParameterFoundException
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Builds the real Android dependency graph (same modules as LittleBloomApplication, foss flavor)
 * and resolves every definition, so a wiring mistake fails the build instead of crashing the app
 * at startup.
 */
@OptIn(KoinInternalApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KoinGraphTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun everyDefinition_resolves() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val koin =
            initKoin(
                platformModules =
                    listOf(
                        androidPlatformModule,
                        module {
                            single<CrashReporter> { CrashReporter.NoOp }
                            single {
                                BuildInfo(
                                    versionName = "0.0.0-test",
                                    versionCode = 1,
                                    flavor = "foss",
                                    hasCrashReporting = false,
                                    isDebug = true,
                                    platform = BuildInfo.Platform.ANDROID,
                                )
                            }
                        },
                    ),
            ) { androidContext(app) }.koin
        // SQLCipher and the Android Keystore aren't available on the JVM: swap in an in-memory
        // database and key store. Everything else is the production graph.
        koin.loadModules(
            listOf(
                module {
                    single<SqlDriver> {
                        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { LittleBloomDatabase.Schema.create(it) }
                    }
                    single<MasterKeyStore> {
                        object : MasterKeyStore {
                            private val keys = mutableMapOf<String, ByteArray>()

                            override fun getOrCreateKey(alias: String): ByteArray =
                                keys.getOrPut(alias) { Random.nextBytes(32) }
                        }
                    }
                },
            ),
            allowOverride = true,
        )

        val failures = mutableListOf<String>()
        var resolved = 0
        koin.instanceRegistry.instances.values.map { it.beanDefinition }.distinct().forEach { def ->
            try {
                koin.get<Any>(def.primaryType, def.qualifier, null)
                resolved++
            } catch (e: Throwable) {
                if (e.causes().any { it is DefinitionParameterException || it is NoParameterFoundException }) {
                    // Needs runtime parameters (e.g. a record id); covered by its feature tests.
                    return@forEach
                }
                failures += "${def.primaryType.simpleName}${def.qualifier?.let { " ($it)" } ?: ""}: " +
                    "${e::class.simpleName}: ${e.message}"
            }
        }
        if (failures.isNotEmpty()) fail("Unresolvable definitions:\n" + failures.joinToString("\n"))
        assertTrue(resolved > 20, "Expected the full graph, resolved only $resolved definitions")
    }
}

private fun Throwable.causes(): Sequence<Throwable> = generateSequence(this) { it.cause }
