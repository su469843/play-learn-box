package xyz.doaluan.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import xyz.doaluan.ToolboxApp
import xyz.doaluan.di.AppContainer

fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ToolboxApp).container

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer 未提供") }
