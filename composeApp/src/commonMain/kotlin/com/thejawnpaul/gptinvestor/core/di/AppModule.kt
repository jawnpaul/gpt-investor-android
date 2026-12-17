package com.thejawnpaul.gptinvestor.core.di

import com.thejawnpaul.gptinvestor.core.preferences.CorePreferencesModule
import com.thejawnpaul.gptinvestor.core.session.CoreSessionModule
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationModule
import com.thejawnpaul.gptinvestor.features.guest.GuestModule
import com.thejawnpaul.gptinvestor.features.notification.NotificationModule
import com.thejawnpaul.gptinvestor.features.practice.PracticeModule
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

@Module(
    includes = [
        CommonAppModule::class,
        AuthModule::class,
        DatabaseModule::class,
        PreferenceModule::class,
        CorePreferencesModule::class,
        CoreSessionModule::class,
        NotificationModule::class,
        AuthenticationModule::class,
        GuestModule::class,
        PracticeModule::class,
        RemoteConfigModule::class
    ]
)
@ComponentScan("com.thejawnpaul.gptinvestor.features", "com.thejawnpaul.gptinvestor.core")
class AppModule
