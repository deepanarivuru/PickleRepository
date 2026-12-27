package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.isVerifiedOwnerEmail
import com.example.data.auth.signOut
import com.example.data.repository.OrderRepository
import com.example.data.repository.PickleRepository
import com.example.ui.DeepaPicklesApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.DeepaPicklesTheme
import com.example.viewmodel.OrdersViewModel
import com.example.viewmodel.OwnerAdminViewModel
import com.example.viewmodel.ShopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeepaPicklesTheme {
                DeepaPicklesRoot()
            }
        }
    }
}

@Composable
private fun DeepaPicklesRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeUser = currentUser
    if (activeUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = activeUser.uid
        key(uid) {
            val firestore = remember(context) {
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            }
            val pickleRepository = remember(firestore) { PickleRepository(firestore) }
            val orderRepository = remember(firestore) { OrderRepository(firestore) }

            var isOwner by remember(uid) { mutableStateOf(isVerifiedOwnerEmail(activeUser)) }
            LaunchedEffect(uid) {
                if (!isOwner) {
                    isOwner = orderRepository.checkAdminMarker(uid)
                }
            }

            val shopViewModel: ShopViewModel = viewModel(
                key = "shop_$uid",
                factory = viewModelFactory {
                    initializer {
                        ShopViewModel(
                            pickleRepository = pickleRepository,
                            orderRepository = orderRepository,
                            defaultDisplayName = activeUser.displayName.orEmpty()
                        )
                    }
                }
            )

            val ordersViewModel: OrdersViewModel = viewModel(
                key = "orders_$uid",
                factory = viewModelFactory {
                    initializer {
                        OrdersViewModel(
                            orderRepository = orderRepository,
                            customerId = uid
                        )
                    }
                }
            )

            val ownerViewModel: OwnerAdminViewModel? = if (isOwner) {
                viewModel(
                    key = "owner_$uid",
                    factory = viewModelFactory {
                        initializer {
                            OwnerAdminViewModel(
                                pickleRepository = pickleRepository,
                                orderRepository = orderRepository
                            )
                        }
                    }
                )
            } else {
                null
            }

            DeepaPicklesApp(
                userEmail = activeUser.email.orEmpty(),
                userDisplayName = activeUser.displayName.orEmpty(),
                isOwner = isOwner,
                shopViewModel = shopViewModel,
                ordersViewModel = ordersViewModel,
                ownerViewModel = ownerViewModel,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}
