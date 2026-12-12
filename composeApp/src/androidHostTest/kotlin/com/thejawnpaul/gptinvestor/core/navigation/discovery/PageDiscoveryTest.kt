package com.thejawnpaul.gptinvestor.core.navigation.discovery

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.core.navigation.registeredPages
import org.junit.Test
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication

@Single(binds = [PageProvider::class])
class FakePages : PageProvider {
    override val pages = listOf(Page(route = "fake_route") {})
}

@Module
@ComponentScan("com.thejawnpaul.gptinvestor.core.navigation.discovery")
class FakePagesModule

@KoinApplication(modules = [FakePagesModule::class])
object FakePagesApp

class PageDiscoveryTest {

    @Test
    fun `should find pages registered through binds`() {
        val koin = koinApplication<FakePagesApp>().koin

        assertThat(koin.registeredPages().map { it.route }).containsExactly("fake_route")
    }
}
