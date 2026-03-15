package com.kergru.di

import com.kergru.config.AppConfig
import com.kergru.config.OpenAiConfig
import com.kergru.service.AskService
import com.kergru.openai.OpenAiClient
import org.koin.dsl.module

fun appModule(appConfig: AppConfig) = module {
    single<OpenAiConfig> { appConfig.openAi }

    single { OpenAiClient(get()) }

    single { AskService(get(), get()) }
}