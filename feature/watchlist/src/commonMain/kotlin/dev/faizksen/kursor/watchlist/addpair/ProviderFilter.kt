package dev.faizksen.kursor.watchlist.addpair

import dev.faizksen.kursor.model.Provider

internal fun List<Provider>.matching(query: String): List<Provider> {
    val trimmed = query.trim()

    if (trimmed.isEmpty()) return this

    return filter { provider ->
        provider.key.key.contains(trimmed, ignoreCase = true) ||
            provider.name.contains(trimmed, ignoreCase = true)
    }
}
