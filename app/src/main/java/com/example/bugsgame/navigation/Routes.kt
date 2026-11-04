package com.example.bugsgame.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val GAME = "game"
    const val REGISTRATION = "registration"
    const val RULES = "rules"
    const val AUTHORS = "authors"
    const val RECORDS = "records"
    const val SETTINGS = "settings"
}

data class NavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
)

val navItems = listOf(
    NavItem(Routes.GAME, "Игра", Icons.Filled.PlayArrow),
    NavItem(Routes.REGISTRATION, "Игрок", Icons.Filled.Person),
    NavItem(Routes.RULES, "Правила", Icons.Filled.Info),
    NavItem(Routes.AUTHORS, "Авторы", Icons.Filled.Face),
    NavItem(Routes.RECORDS, "Рекорды", Icons.AutoMirrored.Filled.List),
    NavItem(Routes.SETTINGS, "Настройки", Icons.Filled.Settings),
)
