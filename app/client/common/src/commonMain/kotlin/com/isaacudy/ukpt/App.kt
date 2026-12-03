package com.isaacudy.ukpt

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.enro.ui.NavigationDisplay
import feature.ukpt.client.ui.UkptDestination
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import platform.design.ProvideUkptViewport
import platform.design.UkptTheme

@Composable
fun App() {
    // Start Koin for the composition. The Enro ViewModel factory (in UkptNavigation)
    // resolves ViewModels from this Koin scope.
    KoinApplication(configuration = koinConfiguration { modules(clientDependencies) }) {
        AppContent()
    }
}

/** The application below its Koin graph. End-to-end tests host it with their own `KoinApplication`. */
@Composable
fun AppContent() {
    // The design system is installed once, here, above navigation — so every destination
    // renders inside it and no screen wraps a theme of its own. UkptTheme wraps a
    // MaterialTheme derived from the tokens, so raw material internals inherit them too.
    UkptTheme {
        ProvideUkptViewport {
            val rootContainer = rememberRootNavigationContainer(UkptDestination)
            NavigationDisplay(
                state = rootContainer,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
