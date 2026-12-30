package com.example.core_ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector

object IconRegistry {
    val map: Map<String, ImageVector> = linkedMapOf(
        "Star" to Icons.Default.Star,
        "Home" to Icons.Default.Home,
        "Person" to Icons.Default.Person,
        "Settings" to Icons.Default.Settings,
        "Search" to Icons.Default.Search,
        "Notifications" to Icons.Default.Notifications,
        "Favorite" to Icons.Default.Favorite,
        "ShoppingBag" to Icons.Default.ShoppingBag,
        "ShoppingCart" to Icons.Default.ShoppingCart,
        "CreditCard" to Icons.Default.CreditCard,
        "Wallet" to Icons.Default.AccountBalanceWallet,
        "Send" to Icons.Default.Send,
        "Bolt" to Icons.Default.Bolt,
        "AutoAwesome" to Icons.Default.AutoAwesome,
        "ArrowBack" to Icons.AutoMirrored.Filled.ArrowBack,
        "ArrowForward" to Icons.AutoMirrored.Filled.ArrowForward,
        "Check" to Icons.Default.Check,
        "CheckCircle" to Icons.Default.CheckCircle,
        "Close" to Icons.Default.Close,
        "Add" to Icons.Default.Add,
        "Edit" to Icons.Default.Edit,
        "Delete" to Icons.Default.Delete,
        "Share" to Icons.Default.Share,
        "Download" to Icons.Default.Download,
        "Email" to Icons.Default.Email,
        "Phone" to Icons.Default.Phone,
        "Location" to Icons.Default.LocationOn,
        "Calendar" to Icons.Default.CalendarToday,
        "Camera" to Icons.Default.PhotoCamera,
        "Image" to Icons.Default.Image,
        "Music" to Icons.Default.MusicNote,
        "Cloud" to Icons.Default.Cloud,
        "Lock" to Icons.Default.Lock,
        "Fingerprint" to Icons.Default.Fingerprint,
        "Verified" to Icons.Default.Verified,
        "Bookmark" to Icons.Default.Bookmark,
        "Menu" to Icons.Default.Menu,
        "More" to Icons.Default.MoreVert,
        "Filter" to Icons.Default.FilterList,
        "Tune" to Icons.Default.Tune,
        "Palette" to Icons.Default.Palette,
        "Layers" to Icons.Default.Layers,
        "Grid" to Icons.Default.GridView,
        "Widgets" to Icons.Default.Widgets,
        "Code" to Icons.Default.Code,
        "Folder" to Icons.Default.Folder,
        "Play" to Icons.Default.PlayArrow,
        "Info" to Icons.Default.Info,
        "DarkMode" to Icons.Default.DarkMode,
        "Visibility" to Icons.Default.Visibility,
        "List" to Icons.AutoMirrored.Filled.List,
        "AlignLeft" to Icons.AutoMirrored.Filled.FormatAlignLeft
    )

    val names: List<String> = map.keys.toList()

    fun get(name: String): ImageVector = map[name] ?: Icons.Default.Star
}
