package dev.faizksen.kursor.converter.di

import dev.faizksen.kursor.converter.ConverterViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val converterModule = module {
    viewModelOf(::ConverterViewModel)
}
