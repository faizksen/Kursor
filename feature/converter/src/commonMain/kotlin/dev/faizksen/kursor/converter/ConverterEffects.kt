package dev.faizksen.kursor.converter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow

@Composable
internal fun ConverterEffects(
    effects: Flow<ConverterUiEffect>,
    onPairClick: (Long) -> Unit,
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is ConverterUiEffect.OpenPair -> onPairClick(effect.id)
            }
        }
    }
}
