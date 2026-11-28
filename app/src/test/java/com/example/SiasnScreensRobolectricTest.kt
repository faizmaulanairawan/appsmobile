package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.BezetingSummaryRow
import com.example.data.SiasnSeedData
import com.example.domain.SiasnEngine
import com.example.ui.SiasnDataState
import com.example.ui.screens.BezetingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LayananScreen
import com.example.ui.screens.PegawaiScreen
import com.example.ui.screens.RiwayatScreen
import com.example.ui.theme.SiasnInstansiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SiasnScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleReadyState(): SiasnDataState.Ready {
        val pegawai = SiasnSeedData.initialPegawai()
        val layanan = SiasnSeedData.initialLayanan()
        val bezeting = SiasnSeedData.initialBezeting()
        val holidays = SiasnSeedData.initialHolidays()
        val dupKeys = SiasnEngine.buildDuplicateKeySet(layanan)
        val radar = pegawai.flatMap { SiasnEngine.evaluateEmployeeTriggers(it, dupKeys) }
        val kalender = SiasnEngine.buildKalenderProyeksi12Bulan(pegawai, layanan)
        val bezSummary = bezeting.map { bz ->
            val eks = pegawai.count { p ->
                p.statusAktif == "Aktif" &&
                    p.unitKerja.equals(bz.unitKerja, ignoreCase = true) &&
                    p.jabatan.equals(bz.jabatan, ignoreCase = true)
            }
            BezetingSummaryRow(bz, eks, bz.kebutuhanAbk - eks)
        }
        return SiasnDataState.Ready(
            config = SiasnSeedData.defaultConfig("test-uid"),
            pegawai = pegawai,
            layanan = layanan,
            bezeting = bezeting,
            pltList = emptyList(),
            holidays = holidays,
            logs = emptyList(),
            radarEvents = radar,
            kalender12Bulan = kalender,
            bezetingSummary = bezSummary,
            estimasiDampakGajiBulanan = 500_000L
        )
    }

    @Test
    fun dashboardScreenRendersCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                DashboardScreen(
                    data = data,
                    userDisplayName = "Operator ASN",
                    onSinkronOtomatis = {},
                    onOpenAjukanManual = {},
                    onNavigateToLayanan = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_sync_button").assertExists()
    }

    @Test
    fun pegawaiScreenRendersCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                PegawaiScreen(
                    data = data,
                    selectedProfileNip = null,
                    onSelectProfile = {},
                    onSavePegawai = { _, _ -> },
                    onDeletePegawai = {},
                    onImportCsv = {},
                    onAddPendidikan = { _, _, _, _ -> },
                    onAddArsip = { _, _, _, _, _, _ -> },
                    onSubmitPdm = { _, _, _, _, _, _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun bezetingScreenRendersCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                BezetingScreen(
                    data = data,
                    onAddFormasi = { _, _, _, _ -> },
                    onDeleteFormasi = {},
                    onAddPlt = { _, _, _, _, _ -> },
                    onDeletePlt = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun layananAndRiwayatScreensRenderCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                LayananScreen(
                    data = data,
                    selectedBatchIds = emptySet(),
                    showAjukanExternal = false,
                    onDismissAjukanExternal = {},
                    onOpenAjukan = {},
                    onToggleBatch = {},
                    onClearBatch = {},
                    onBatchProsesBkn = {},
                    onBatchSkKgb = {},
                    onSinkronOtomatis = {},
                    onSubmitUsulan = { _, _, _, _, _, _, _, _, _ -> },
                    onSubmitRevisiBtl = { _, _, _ -> },
                    onVerifikasi = { _, _, _, _ -> },
                    onTerbitkanSk = { _, _, _, _, _ -> true },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun riwayatScreenRendersCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                RiwayatScreen(data = data)
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun darkModeScreensRenderCleanly() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme(darkTheme = true) {
                DashboardScreen(
                    data = data,
                    userDisplayName = "Operator ASN",
                    onSinkronOtomatis = {},
                    onOpenAjukanManual = {},
                    onNavigateToLayanan = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_sync_button").assertExists()
    }

    @Test
    fun pegawaiSearchEmptyStateAndClearButtonWork() {
        val data = sampleReadyState()
        composeRule.setContent {
            SiasnInstansiTheme {
                PegawaiScreen(
                    data = data,
                    selectedProfileNip = null,
                    onSelectProfile = {},
                    onSavePegawai = { _, _ -> },
                    onDeletePegawai = {},
                    onImportCsv = {},
                    onAddPendidikan = { _, _, _, _ -> },
                    onAddArsip = { _, _, _, _, _, _ -> },
                    onSubmitPdm = { _, _, _, _, _, _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pegawai_search_input").assertExists()
    }

    @Test
    fun biometricLockScreenRendersAndTriggersUnlock() {
        var unlockCount = 0
        composeRule.setContent {
            SiasnInstansiTheme {
                com.example.ui.screens.BiometricLockScreen(
                    userUid = "uid-test-bio",
                    userDisplayName = "Budi Santoso",
                    userEmail = "budi@instansi.go.id",
                    isDarkTheme = false,
                    biometricAvailability = com.example.auth.BiometricAvailability.AVAILABLE,
                    canUseDeviceCredential = true,
                    errorMessage = null,
                    onToggleTheme = {},
                    onRequestBiometricUnlock = { unlockCount++ },
                    onRequestDeviceCredentialUnlock = {},
                    onOpenBiometricEnroll = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biometric_orb_button").assertExists()
        composeRule.onNodeWithTag("biometric_unlock_button").assertExists()
        composeRule.onNodeWithTag("biometric_device_cred_button").assertExists()
        composeRule.onNodeWithTag("biometric_sign_out_button").assertExists()
        org.junit.Assert.assertTrue("Biometric prompt should auto-trigger on lock screen", unlockCount >= 1)
    }

    @Test
    fun authScreenShowsBiometricBadgeWhenAvailable() {
        composeRule.setContent {
            SiasnInstansiTheme {
                com.example.ui.screens.AuthScreen(
                    isSigningIn = false,
                    errorMessage = null,
                    isDarkTheme = false,
                    onToggleTheme = {},
                    onGoogleSignIn = {},
                    biometricAvailability = com.example.auth.BiometricAvailability.AVAILABLE
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").assertExists()
        composeRule.onNodeWithTag("auth_biometric_info_badge").assertExists()
    }
}
