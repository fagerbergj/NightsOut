package com.wit.jasonfagerberg.nightsout.profile

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.compositionLocalOf
import com.wit.jasonfagerberg.nightsout.models.Drink

data class ProfileActions(
    val context: Context,
    val favoritesList: MutableList<Drink>,
    val drinksList: MutableList<Drink>,
    val onAddFavorite: () -> Unit,
    val onRemoveFavorite: suspend (Drink) -> Unit,
    val clearFavorites: suspend () -> Unit,
)

val LocalProfileActions = compositionLocalOf {
    ProfileActions(
        context = ContextWrapper(null as Context?),
        favoritesList = ArrayList(),
        drinksList = ArrayList(),
        onAddFavorite = {},
        onRemoveFavorite = {},
        clearFavorites = {}
    )
}
