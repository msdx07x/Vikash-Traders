package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MainTab
import com.example.ui.ShopViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.CartScreen
import com.example.ui.screens.FirstLaunchLanguageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MakeListScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopQaDialog
import com.example.ui.theme.ApniDukanTheme
import com.example.ui.theme.MarigoldDark
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SaffronOrange
import com.example.util.LocalAppStrings
import com.example.util.NotificationHelper
import com.example.util.stringsForLanguage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ShopViewModel by viewModels()
    private var hasResumedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ApniDukanTheme(darkTheme = state.darkMode) {
                ApniDukanApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasResumedOnce) {
            viewModel.loadAllData(initial = false)
        } else {
            hasResumedOnce = true
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestination(
        tab = MainTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavDestination(
        tab = MainTab.LIST,
        labelRes = R.string.nav_list,
        selectedIcon = Icons.Rounded.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_list"
    ),
    NavDestination(
        tab = MainTab.CART,
        labelRes = R.string.nav_cart,
        selectedIcon = Icons.Rounded.ShoppingCart,
        unselectedIcon = Icons.Outlined.ShoppingCart,
        testTag = "nav_cart"
    ),
    NavDestination(
        tab = MainTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
private fun ApniDukanApp(viewModel: ShopViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var lastToastIsError by remember { mutableStateOf(false) }
    var showQaDialog by remember { mutableStateOf(false) }

    val appStrings = remember(state.language) { stringsForLanguage(state.language) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> {
                    lastToastIsError = event.isError
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarScope.launch {
                        snackbarHostState.showSnackbar(
                            message = event.message,
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        }
    }

    val snackbarHost: @Composable () -> Unit = {
        SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = if (lastToastIsError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.inverseSurface
                },
                contentColor = if (lastToastIsError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.inverseOnSurface
                }
            )
        }
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        // Avoid Home flash while DataStore loads the saved language choice
        if (!state.languageLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RoyalBlue)
            )
            return@CompositionLocalProvider
        }

        // First-launch Language Picker (asks English or हिंदी once)
        if (state.showLanguagePicker) {
            FirstLaunchLanguageScreen(
                shopName = state.shopSetup.shopName,
                logoId = state.shopSetup.logoId,
                initialLanguage = state.language,
                onConfirm = viewModel::selectLanguage
            )
            return@CompositionLocalProvider
        }

        if (showQaDialog) {
            ShopQaDialog(
                questions = state.questions,
                defaultCustomerName = state.customerUser?.name ?: state.deliveryInfo.name,
                isBusy = state.qaBusy,
                onDismiss = { showQaDialog = false },
                onAsk = { name, question ->
                    viewModel.askGeneralQuestion(name, question)
                }
            )
        }

        // Show Product Detail overlay cleanly when a product is selected
        val selectedProduct = state.selectedProduct
        if (selectedProduct != null) {
            Scaffold(
                snackbarHost = snackbarHost,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { _ ->
                ProductDetailScreen(
                    product = selectedProduct,
                    questions = state.questions.filter { it.productId == selectedProduct.id },
                    defaultCustomerName = state.customerUser?.name ?: state.deliveryInfo.name,
                    isQaBusy = state.qaBusy,
                    onBack = { viewModel.closeProductDetail() },
                    onAddToCart = { viewModel.addToCart(selectedProduct) },
                    onAddToList = { viewModel.addToShoppingList(selectedProduct) },
                    onAskQuestion = { customerName, question ->
                        viewModel.askQuestion(selectedProduct, customerName, question)
                    }
                )
            }
            return@CompositionLocalProvider
        }

        // Return to Home on back press from secondary tabs
        BackHandler(enabled = state.currentTab != MainTab.HOME) {
            viewModel.selectTab(MainTab.HOME)
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = snackbarHost,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        mainDestinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            val badgeCount = when (dest.tab) {
                                MainTab.LIST -> state.listCount
                                MainTab.CART -> state.cartCount
                                else -> 0
                            }
                            val navLabel = when (dest.tab) {
                                MainTab.HOME -> appStrings.navHome
                                MainTab.LIST -> appStrings.navList
                                MainTab.CART -> appStrings.navCart
                                MainTab.SETTINGS -> appStrings.navSettings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(
                                                    containerColor = if (dest.tab == MainTab.CART) SaffronOrange else MarigoldYellow,
                                                    contentColor = if (dest.tab == MainTab.CART) Color.White else MarigoldDark
                                                ) {
                                                    Text(badgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = navLabel
                                        )
                                    }
                                },
                                label = { Text(navLabel, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainDestinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            val badgeCount = when (dest.tab) {
                                MainTab.LIST -> state.listCount
                                MainTab.CART -> state.cartCount
                                else -> 0
                            }
                            val navLabel = when (dest.tab) {
                                MainTab.HOME -> appStrings.navHome
                                MainTab.LIST -> appStrings.navList
                                MainTab.CART -> appStrings.navCart
                                MainTab.SETTINGS -> appStrings.navSettings
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(
                                                    containerColor = if (dest.tab == MainTab.CART) SaffronOrange else MarigoldYellow,
                                                    contentColor = if (dest.tab == MainTab.CART) Color.White else MarigoldDark
                                                ) {
                                                    Text(badgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = navLabel
                                        )
                                    }
                                },
                                label = { Text(navLabel) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.currentTab) {
                        MainTab.HOME -> HomeScreen(
                            state = state,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCategorySelect = viewModel::selectCategory,
                            onOpenCart = { viewModel.selectTab(MainTab.CART) },
                            onOpenList = { viewModel.selectTab(MainTab.LIST) },
                            onOpenQa = { showQaDialog = true },
                            onProductClick = { viewModel.openProductDetail(it.id) },
                            onAddToCart = viewModel::addToCart,
                            onAddToList = viewModel::addToShoppingList,
                            onRefresh = { viewModel.loadAllData(initial = false) }
                        )

                        MainTab.LIST -> MakeListScreen(
                            state = state,
                            onQuantityChange = viewModel::updateListQuantity,
                            onAddCustomItem = viewModel::addCustomListItem,
                            onClearList = viewModel::clearShoppingList,
                            onShowMessage = viewModel::showToast
                        )

                        MainTab.CART -> CartScreen(
                            state = state,
                            onQuantityChange = viewModel::updateCartQuantity,
                            onRemoveItem = viewModel::removeFromCart,
                            onClearCart = viewModel::clearCart,
                            onSaveDeliveryInfo = viewModel::updateDeliveryInfo,
                            onBrowseHome = { viewModel.selectTab(MainTab.HOME) },
                            onShowMessage = viewModel::showToast
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onToggleDarkMode = viewModel::setDarkMode,
                            onToggleNotifications = viewModel::setNotificationsEnabled,
                            onSelectLanguage = viewModel::selectLanguage,
                            onCustomerLogin = viewModel::customerLogin,
                            onCustomerSignup = viewModel::customerSignup,
                            onCustomerLogout = viewModel::customerLogout,
                            onUnlockAdmin = viewModel::unlockAdmin,
                            onLockAdmin = viewModel::lockAdmin,
                            onSelectAdminTab = viewModel::selectAdminTab,
                            onAdminAddProduct = viewModel::adminAddProduct,
                            onAdminEditProduct = viewModel::adminEditProduct,
                            onAdminToggleStock = viewModel::adminToggleStock,
                            onAdminDeleteProduct = viewModel::adminDeleteProduct,
                            onAdminSaveShopSetup = viewModel::adminSaveShopSetup,
                            onAdminAddCategory = viewModel::adminAddCategory,
                            onAdminDeleteCategory = viewModel::adminDeleteCategory,
                            onAdminPublishNotice = viewModel::adminPublishNotice,
                            onAdminReplyQuestion = viewModel::adminReplyQuestion,
                            onRefreshAll = { viewModel.loadAllData(initial = false) }
                        )
                    }
                }
            }
        }
    }
    }
}
