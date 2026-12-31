package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class AppTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CONNECT("connect", R.string.tab_connect, Icons.Rounded.Router, Icons.Outlined.Router, "nav_connect"),
    KEYBOARD("keyboard", R.string.tab_keyboard, Icons.Rounded.Keyboard, Icons.Outlined.Keyboard, "nav_keyboard"),
    TOUCHPAD("touchpad", R.string.tab_touchpad, Icons.Rounded.TouchApp, Icons.Outlined.TouchApp, "nav_touchpad"),
    LICENSE("license", R.string.tab_license, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag, "nav_license"),
    ADMIN("admin", R.string.tab_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
}
