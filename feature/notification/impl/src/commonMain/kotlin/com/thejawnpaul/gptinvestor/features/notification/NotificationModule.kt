package com.thejawnpaul.gptinvestor.features.notification

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

@Module(includes = [NotificationApiModule::class])
@ComponentScan("com.thejawnpaul.gptinvestor.features.notification")
object NotificationModule
