package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthResultState
import com.example.auth.AutoLockGuard
import com.example.auth.BiometricAuthManager
import com.example.auth.BiometricAvailability
import com.example.auth.BiometricPromptOutcome
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.data.SiasnRepository
import com.example.ui.SiasnAppShell
import com.example.ui.SiasnViewModel
import com.example.ui.SiasnViewModelFactory
import com.example.ui.components.SiasnThemeTransitionWave
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.theme.SiasnInstansiTheme
import com.example.ui.theme.SiasnThemeMode
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        val auth = FirebaseAuth.getInstance()
        val firestore = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        val repository = SiasnRepository(firestore = firestore, auth = auth)
        val authHelper = GoogleAuthHelper(auth = auth)
        val biometricManager = BiometricAuthManager(applicationContext)

        val themePrefs = applicationContext.getSharedPreferences(THEME_PREFS_NAME, MODE_PRIVATE)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeModeName by rememberSaveable {
                mutableStateOf(
                    SiasnThemeMode.fromStored(
                        raw = themePrefs.getString(KEY_THEME_MODE, null),
                        systemDark = systemDark
                    ).name
                )
            }
            val themeMode = SiasnThemeMode.fromStored(themeModeName, systemDark)
            val isDarkTheme = themeMode.isDarkPalette
            val updateThemeMode: (SiasnThemeMode) -> Unit = { newMode ->
                themeModeName = newMode.name
                themePrefs.edit().putString(KEY_THEME_MODE, newMode.name).apply()
            }
            val cycleThemeMode: () -> Unit = { updateThemeMode(themeMode.next()) }

            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val scope = rememberCoroutineScope()
            val currentUser by remember { auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = auth.currentUser)

            var isSigningIn by remember { mutableStateOf(false) }
            var authErrorMessage by remember { mutableStateOf<String?>(null) }

            var biometricAvailability by remember {
                mutableStateOf(biometricManager.checkBiometricAvailability())
            }
            var canUseDeviceCredential by remember {
                mutableStateOf(biometricManager.canAuthenticateWithDeviceCredential())
            }
            var biometricEnabled by remember(currentUser?.uid) {
                mutableStateOf(
                    currentUser?.uid?.let { biometricManager.isBiometricLockEnabled(it) } ?: false
                )
            }
            var autoLockOnBackground by remember(currentUser?.uid) {
                mutableStateOf(
                    currentUser?.uid?.let { biometricManager.isAutoLockOnBackgroundEnabled(it) } ?: true
                )
            }
            var isBiometricUnlocked by rememberSaveable(currentUser?.uid) {
                val uid = currentUser?.uid
                mutableStateOf(uid == null || !biometricManager.isBiometricLockEnabled(uid))
            }
            var hasCompletedInitialUnlock by rememberSaveable(currentUser?.uid) {
                val uid = currentUser?.uid
                mutableStateOf(uid == null || !biometricManager.isBiometricLockEnabled(uid))
            }
            var biometricErrorMessage by remember { mutableStateOf<String?>(null) }
            var isBiometricPromptActive by remember { mutableStateOf(false) }
            var backgroundedAtMillis by remember { mutableLongStateOf(0L) }
            var pendingInteractiveUnlockUid by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(currentUser?.uid, pendingInteractiveUnlockUid) {
                val uid = currentUser?.uid
                if (uid != null && uid == pendingInteractiveUnlockUid) {
                    isBiometricUnlocked = true
                    hasCompletedInitialUnlock = true
                    biometricErrorMessage = null
                    pendingInteractiveUnlockUid = null
                }
            }

            DisposableEffect(lifecycleOwner, currentUser?.uid, biometricEnabled, autoLockOnBackground) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            biometricAvailability = biometricManager.checkBiometricAvailability()
                            canUseDeviceCredential = biometricManager.canAuthenticateWithDeviceCredential()
                        }
                        Lifecycle.Event.ON_STOP -> {
                            if (AutoLockGuard.isSuppressed()) {
                                // In-app document/photo picker or external preview launched by user:
                                // do not schedule biometric auto-lock for this return.
                                backgroundedAtMillis = 0L
                            } else if (currentUser != null &&
                                biometricEnabled &&
                                autoLockOnBackground &&
                                isBiometricUnlocked &&
                                !isBiometricPromptActive
                            ) {
                                backgroundedAtMillis = System.currentTimeMillis()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            if (AutoLockGuard.consumeSuppressionIfActive()) {
                                backgroundedAtMillis = 0L
                            } else if (backgroundedAtMillis > 0L) {
                                val elapsed = System.currentTimeMillis() - backgroundedAtMillis
                                backgroundedAtMillis = 0L
                                if (elapsed >= AUTO_LOCK_GRACE_MS &&
                                    currentUser != null &&
                                    biometricEnabled &&
                                    autoLockOnBackground
                                ) {
                                    isBiometricUnlocked = false
                                    biometricErrorMessage = null
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            SideEffect {
                val useLightStatusBar = !isDarkTheme &&
                    currentUser != null &&
                    !(biometricEnabled && !isBiometricUnlocked)
                val statusStyle = if (useLightStatusBar) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                }
                val navStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = statusStyle, navigationBarStyle = navStyle)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            LaunchedEffect(Unit) {
                if (auth.currentUser == null) {
                    authHelper.attemptAutoSignIn(context)
                }
            }

            fun openEnrollSettings() {
                AutoLockGuard.beginExternalActivity()
                runCatching {
                    startActivity(biometricManager.createEnrollBiometricIntent())
                }
            }

            SiasnInstansiTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                val user = currentUser
                val isLocked = user != null && biometricEnabled && !isBiometricUnlocked
                if (user == null) {
                    AuthScreen(
                        isSigningIn = isSigningIn,
                        errorMessage = authErrorMessage,
                        isDarkTheme = isDarkTheme,
                        themeMode = themeMode,
                        biometricAvailability = biometricAvailability,
                        onToggleTheme = cycleThemeMode,
                        onGoogleSignIn = {
                            scope.launch {
                                isSigningIn = true
                                authErrorMessage = null
                                when (val result = authHelper.onGoogleSignInClicked(context)) {
                                    is AuthResultState.Success -> {
                                        authErrorMessage = null
                                        pendingInteractiveUnlockUid = result.user.uid
                                    }
                                    is AuthResultState.Cancelled -> {
                                        authErrorMessage = null
                                    }
                                    is AuthResultState.Failure -> {
                                        authErrorMessage = result.message
                                    }
                                }
                                isSigningIn = false
                            }
                        }
                    )
                } else {
                    val triggerBiometricUnlock: () -> Unit = {
                        if (!isBiometricPromptActive) {
                            isBiometricPromptActive = true
                            biometricErrorMessage = null
                            biometricManager.authenticate(
                                activity = this@MainActivity,
                                title = "Buka Portal SNIPERS",
                                subtitle = "Verifikasi sidik jari atau wajah untuk mengakses data sensitif ASN",
                                negativeButtonText = "Batal",
                                allowDeviceCredential = false
                            ) { outcome ->
                                isBiometricPromptActive = false
                                when (outcome) {
                                    BiometricPromptOutcome.Success -> {
                                        biometricErrorMessage = null
                                        isBiometricUnlocked = true
                                        hasCompletedInitialUnlock = true
                                    }
                                    BiometricPromptOutcome.Cancelled -> {
                                        biometricErrorMessage = "Verifikasi dibatalkan. Ketuk tombol di bawah untuk mencoba lagi."
                                    }
                                    is BiometricPromptOutcome.Error -> {
                                        biometricErrorMessage = outcome.message
                                    }
                                }
                            }
                        }
                    }

                    val triggerDeviceCredentialUnlock: () -> Unit = {
                        if (!isBiometricPromptActive) {
                            isBiometricPromptActive = true
                            biometricErrorMessage = null
                            biometricManager.authenticate(
                                activity = this@MainActivity,
                                title = "Buka Portal SNIPERS",
                                subtitle = "Gunakan biometrik atau PIN/Pola perangkat",
                                allowDeviceCredential = true
                            ) { outcome ->
                                isBiometricPromptActive = false
                                when (outcome) {
                                    BiometricPromptOutcome.Success -> {
                                        biometricErrorMessage = null
                                        isBiometricUnlocked = true
                                        hasCompletedInitialUnlock = true
                                    }
                                    BiometricPromptOutcome.Cancelled -> {
                                        biometricErrorMessage = "Verifikasi dibatalkan."
                                    }
                                    is BiometricPromptOutcome.Error -> {
                                        biometricErrorMessage = outcome.message
                                    }
                                }
                            }
                        }
                    }

                    if (!hasCompletedInitialUnlock && isLocked) {
                        BiometricLockScreen(
                            userUid = user.uid,
                            userDisplayName = user.displayName ?: "Operator ASN",
                            userEmail = user.email ?: "",
                            isDarkTheme = isDarkTheme,
                            themeMode = themeMode,
                            biometricAvailability = biometricAvailability,
                            canUseDeviceCredential = canUseDeviceCredential,
                            errorMessage = biometricErrorMessage,
                            onToggleTheme = cycleThemeMode,
                            onRequestBiometricUnlock = triggerBiometricUnlock,
                            onRequestDeviceCredentialUnlock = triggerDeviceCredentialUnlock,
                            onOpenBiometricEnroll = { openEnrollSettings() },
                            onSignOut = {
                                scope.launch {
                                    AutoLockGuard.clear()
                                    biometricErrorMessage = null
                                    authHelper.signOut(context)
                                }
                            }
                        )
                    } else {
                        // Keep SiasnAppShell mounted once initially unlocked so re-locking never resets
                        // the user's current screen, open modal sheet, or running file uploads.
                        Box(modifier = Modifier.fillMaxSize()) {
                            key(user.uid) {
                                val siasnViewModel: SiasnViewModel = viewModel(
                                    key = user.uid,
                                    factory = SiasnViewModelFactory(
                                        uid = user.uid,
                                        repository = repository
                                    )
                                )
                                SiasnAppShell(
                                    viewModel = siasnViewModel,
                                    userDisplayName = user.displayName ?: "Operator ASN",
                                    userEmail = user.email ?: "",
                                    isDarkTheme = isDarkTheme,
                                    themeMode = themeMode,
                                    onToggleTheme = cycleThemeMode,
                                    onSelectThemeMode = updateThemeMode,
                                    biometricEnabled = biometricEnabled,
                                    autoLockOnBackground = autoLockOnBackground,
                                    biometricAvailability = biometricAvailability,
                                    onToggleBiometric = { enable ->
                                        if (enable) {
                                            if (biometricAvailability != BiometricAvailability.AVAILABLE) {
                                                siasnViewModel.showToast("Daftarkan sidik jari atau wajah di Setelan perangkat terlebih dahulu.")
                                                return@SiasnAppShell
                                            }
                                            isBiometricPromptActive = true
                                            biometricManager.authenticate(
                                                activity = this@MainActivity,
                                                title = "Aktifkan Login Biometrik",
                                                subtitle = "Konfirmasi identitas Anda untuk mengaktifkan perlindungan data ASN",
                                                negativeButtonText = "Batal",
                                                allowDeviceCredential = false
                                            ) { outcome ->
                                                isBiometricPromptActive = false
                                                when (outcome) {
                                                    BiometricPromptOutcome.Success -> {
                                                        biometricManager.setBiometricLockEnabled(user.uid, true)
                                                        biometricEnabled = true
                                                        siasnViewModel.logBiometricEvent(
                                                            judul = "Biometrik Diaktifkan",
                                                            detail = "Kunci sidik jari / pengenalan wajah diaktifkan untuk akun ${user.email ?: user.uid}."
                                                        )
                                                        siasnViewModel.showToast("Login Biometrik berhasil diaktifkan!")
                                                    }
                                                    BiometricPromptOutcome.Cancelled -> {
                                                        siasnViewModel.showToast("Aktivasi biometrik dibatalkan.")
                                                    }
                                                    is BiometricPromptOutcome.Error -> {
                                                        siasnViewModel.showToast(outcome.message)
                                                    }
                                                }
                                            }
                                        } else {
                                            if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                                isBiometricPromptActive = true
                                                biometricManager.authenticate(
                                                    activity = this@MainActivity,
                                                    title = "Nonaktifkan Login Biometrik",
                                                    subtitle = "Verifikasi identitas untuk menonaktifkan kunci biometrik",
                                                    negativeButtonText = "Batal",
                                                    allowDeviceCredential = false
                                                ) { outcome ->
                                                    isBiometricPromptActive = false
                                                    when (outcome) {
                                                        BiometricPromptOutcome.Success -> {
                                                            biometricManager.setBiometricLockEnabled(user.uid, false)
                                                            biometricEnabled = false
                                                            siasnViewModel.logBiometricEvent(
                                                                judul = "Biometrik Dinonaktifkan",
                                                                detail = "Kunci biometrik dinonaktifkan untuk akun ${user.email ?: user.uid}."
                                                            )
                                                            siasnViewModel.showToast("Login Biometrik dinonaktifkan.")
                                                        }
                                                        BiometricPromptOutcome.Cancelled -> {
                                                            siasnViewModel.showToast("Pembatalan penonaktifan biometrik.")
                                                        }
                                                        is BiometricPromptOutcome.Error -> {
                                                            siasnViewModel.showToast(outcome.message)
                                                        }
                                                    }
                                                }
                                            } else {
                                                biometricManager.setBiometricLockEnabled(user.uid, false)
                                                biometricEnabled = false
                                                siasnViewModel.showToast("Login Biometrik dinonaktifkan.")
                                            }
                                        }
                                    },
                                    onToggleAutoLock = { enableAutoLock ->
                                        biometricManager.setAutoLockOnBackgroundEnabled(user.uid, enableAutoLock)
                                        autoLockOnBackground = enableAutoLock
                                        siasnViewModel.showToast(
                                            if (enableAutoLock) "Kunci otomatis saat pindah aplikasi diaktifkan."
                                            else "Kunci otomatis saat pindah aplikasi dimatikan."
                                        )
                                    },
                                    onLockNow = {
                                        if (biometricEnabled) {
                                            biometricErrorMessage = null
                                            isBiometricUnlocked = false
                                        }
                                    },
                                    onOpenBiometricEnroll = { openEnrollSettings() },
                                    onSignOut = {
                                        scope.launch {
                                            AutoLockGuard.clear()
                                            authHelper.signOut(context)
                                        }
                                    }
                                )
                            }

                            if (isLocked) {
                                Dialog(
                                    onDismissRequest = {},
                                    properties = DialogProperties(
                                        dismissOnBackPress = false,
                                        dismissOnClickOutside = false,
                                        usePlatformDefaultWidth = false,
                                        decorFitsSystemWindows = false
                                    )
                                ) {
                                    BiometricLockScreen(
                                        userUid = user.uid,
                                        userDisplayName = user.displayName ?: "Operator ASN",
                                        userEmail = user.email ?: "",
                                        isDarkTheme = isDarkTheme,
                                        themeMode = themeMode,
                                        biometricAvailability = biometricAvailability,
                                        canUseDeviceCredential = canUseDeviceCredential,
                                        errorMessage = biometricErrorMessage,
                                        onToggleTheme = cycleThemeMode,
                                        onRequestBiometricUnlock = triggerBiometricUnlock,
                                        onRequestDeviceCredentialUnlock = triggerDeviceCredentialUnlock,
                                        onOpenBiometricEnroll = { openEnrollSettings() },
                                        onSignOut = {
                                            scope.launch {
                                                AutoLockGuard.clear()
                                                biometricErrorMessage = null
                                                authHelper.signOut(context)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                SiasnThemeTransitionWave(themeMode = themeMode)
                }
            }
        }
    }

    companion object {
        private const val AUTO_LOCK_GRACE_MS = 3_000L
        private const val THEME_PREFS_NAME = "siasn_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
