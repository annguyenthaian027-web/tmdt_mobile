package com.example.chodocu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme { ChoDoCuApp() } }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoDoCuApp(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Tab("home", "Trang chủ", Icons.Default.Home),
        Tab("cart", "Giỏ hàng", Icons.Default.ShoppingCart),
        Tab("orders", "Đơn hàng", Icons.AutoMirrored.Filled.List),
        Tab("profile", "Tài khoản", Icons.Default.Person)
    )

    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.message = null }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (route in tabs.map { it.route }) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = {
                            if (t.route == "home") {
                                // Về thẳng Trang chủ: bỏ hết các màn hình phía trên home
                                if (!nav.popBackStack("home", false)) nav.navigate("home") { launchSingleTop = true }
                            } else {
                                nav.navigate(t.route) {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = { Icon(t.icon, t.label) }, label = { Text(t.label) }
                    )
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = if (vm.loggedIn) "home" else "login", modifier = Modifier.padding(pad)) {
            composable("login") {
                LoginScreen(vm) { nav.navigate("home") { popUpTo("login") { inclusive = true } } }
            }
            composable("home") { HomeScreen(vm, { id -> nav.navigate("detail/$id") }, { nav.navigate("sell") }) }
            composable("detail/{id}") { e ->
                DetailScreen(
                    vm, e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() }, onCart = { nav.navigate("cart") },
                    onSeller = { u -> nav.navigate("seller/$u") }, onOpen = { id -> nav.navigate("detail/$id") }
                )
            }
            composable("seller/{username}") { e ->
                SellerScreen(vm, e.arguments?.getString("username").orEmpty(), { nav.popBackStack() }, { id -> nav.navigate("detail/$id") })
            }
            composable("cart") { CartScreen(vm) { nav.navigate("checkout") } }
            composable("checkout") {
                CheckoutScreen(
                    vm, onBack = { nav.popBackStack() },
                    onDone = { nav.navigate("orders") { popUpTo("home") } },
                    onVnpay = { nav.navigate("vnpay") { popUpTo("cart") } }
                )
            }
            composable("vnpay") { VnpayScreen(vm) { nav.navigate("orders") { popUpTo("home") } } }
            composable("orders") { OrdersScreen(vm) }
            composable("profile") {
                ProfileScreen(
                    vm, onEdit = { nav.navigate("editprofile") }, onMyProducts = { nav.navigate("myproducts") },
                    onSell = { nav.navigate("sell") }, onLogout = { nav.navigate("login") { popUpTo(0) } }
                )
            }
            composable("editprofile") { EditProfileScreen(vm) { nav.popBackStack() } }
            composable("myproducts") {
                MyProductsScreen(vm, { nav.popBackStack() }, { nav.navigate("sell") }, { id -> nav.navigate("sell/$id") })
            }
            composable("sell") { ProductFormScreen(vm, null, { nav.popBackStack() }) { nav.navigate("myproducts") { popUpTo("home") } } }
            composable("sell/{id}") { e ->
                ProductFormScreen(vm, e.arguments?.getString("id"), { nav.popBackStack() }) { nav.popBackStack() }
            }
        }
    }
}
