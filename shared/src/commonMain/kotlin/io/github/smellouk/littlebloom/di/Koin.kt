package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.data.di.dataModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module

/**
 * Starts the app-wide DI graph. Platform entry points (Android Application, iOS app) pass their
 * platform modules (alarm scheduler, crash reporter, build info, …).
 *
 * Owned by integration: features, data and domain modules are added here.
 */
fun initKoin(
    platformModules: List<Module>,
    appDeclaration: KoinApplication.() -> Unit = {},
): KoinApplication =
    startKoin {
        appDeclaration()
        modules(platformModules + appModules())
    }

internal fun appModules(): List<Module> =
    listOf(
        environmentModule,
        domainModule,
        dataModule,
        featureAModule,
        featureBModule,
        featureCModule,
    )
