package com.driveverse.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.driveverse.app.core.domain.vehicle.FuelType
import com.driveverse.app.core.domain.vehicle.VehicleDraft
import com.driveverse.app.core.domain.vehicle.VehicleProfile
import com.driveverse.app.core.domain.vehicle.VehicleType
import com.driveverse.app.ui.screens.GarageScreen
import com.driveverse.app.ui.screens.HomeDashboardScreen
import com.driveverse.app.ui.screens.VehicleDetailsScreen
import com.driveverse.app.ui.screens.VehicleFormScreen
import com.driveverse.app.ui.theme.DriveVerseTheme
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyGarageShowsAddActionAndReportsItsSelection() {
        var addRequested = false
        composeRule.setContent {
            DriveVerseTheme {
                GarageScreen(
                    state = VehicleUiState(loading = false, signedIn = true),
                    onAddVehicle = { addRequested = true },
                    onOpenVehicle = {},
                    onOpenProfile = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Your vehicles").assertIsDisplayed()
        composeRule.onNodeWithText("No vehicles yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add a vehicle").performClick()
        assertEquals(true, addRequested)
    }

    @Test
    fun garageOpensOnlyTheSelectedVehicleFromItsOwnerScopedState() {
        var openedVehicleId = ""
        composeRule.setContent {
            DriveVerseTheme {
                GarageScreen(
                    state = VehicleUiState(loading = false, signedIn = true, vehicles = listOf(vehicle())),
                    onAddVehicle = {},
                    onOpenVehicle = { openedVehicleId = it },
                    onOpenProfile = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithTag("vehicle-item-vehicle-a").performClick()
        assertEquals("vehicle-a", openedVehicleId)
        composeRule.onNodeWithText("Test car").assertIsDisplayed()
    }

    @Test
    fun homeGarageOpensTheDisplayedVehicle() {
        var openedVehicleId = ""
        composeRule.setContent {
            DriveVerseTheme {
                HomeDashboardScreen(
                    onOpenModule = {},
                    vehicleState = VehicleUiState(loading = false, signedIn = true, vehicles = listOf(vehicle())),
                    onOpenVehicle = { openedVehicleId = it },
                )
            }
        }
        composeRule.onNodeWithText("Test car").performScrollTo().performClick()
        assertEquals("vehicle-a", openedVehicleId)
    }

    @Test
    fun missingOrForeignVehicleDetailsDoNotRenderPrivateData() {
        composeRule.setContent {
            DriveVerseTheme {
                VehicleDetailsScreen(
                    vehicle = null, signedIn = true, loading = false, errorMessage = null,
                    busy = false, onEdit = {}, onDelete = {}, onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Vehicle unavailable").assertIsDisplayed()
        composeRule.onNodeWithTag("vehicle-edit").assertDoesNotExist()
        composeRule.onNodeWithTag("vehicle-delete").assertDoesNotExist()
    }

    @Test
    fun vehicleFormShowsOnlyApplicableFieldsAndSendsInitialOdometer() {
        var savedDraft: VehicleDraft? = null
        composeRule.setContent {
            DriveVerseTheme {
                VehicleFormScreen(
                    editingVehicle = null,
                    editing = false,
                    loading = false,
                    signedIn = true,
                    busy = false,
                    errorMessage = null,
                    fieldErrors = emptyMap(),
                    onSave = { savedDraft = it },
                    onCancel = {},
                )
            }
        }

        composeRule.onNodeWithTag("dropdown-vehicle-type-*").performClick()
        composeRule.onNodeWithText("Car").performClick()
        composeRule.onNodeWithText("Transmission", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("vehicle-nickname").performScrollTo().performTextInput("Daily car")
        composeRule.onNodeWithTag("vehicle-initial-odometer").performScrollTo().performTextInput("1234.5")

        composeRule.onNodeWithTag("dropdown-fuel-type").performScrollTo().performClick()
        composeRule.onNodeWithText("Electric").performClick()
        assertTrue(composeRule.onAllNodes(hasText("Engine capacity (cm³)")).fetchSemanticsNodes().isEmpty())
        assertTrue(
            composeRule.onAllNodes(
                hasText("Fuel tank capacity", substring = true),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("vehicle-save").performScrollTo().performClick()
        assertEquals(VehicleType.CAR, savedDraft?.vehicleType)
        assertEquals("Daily car", savedDraft?.nickname)
        assertEquals(FuelType.ELECTRIC, savedDraft?.fuelType)
        assertEquals(BigDecimal("1234.5"), savedDraft?.initialOdometerKm)
    }

    @Test
    fun vehicleFormDisplaysValidationFeedback() {
        composeRule.setContent {
            DriveVerseTheme {
                VehicleFormScreen(
                    editingVehicle = null, editing = false, loading = false, signedIn = true,
                    busy = false, errorMessage = null,
                    fieldErrors = mapOf("nickname" to "Enter a nickname (up to 60 characters)."),
                    onSave = {}, onCancel = {},
                )
            }
        }
        composeRule.onNodeWithText("Enter a nickname (up to 60 characters).").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun deleteConfirmationExplainsScopeAndCallsDeleteOnlyAfterConfirmation() {
        var deleteRequested = false
        composeRule.setContent {
            DriveVerseTheme {
                VehicleDetailsScreen(
                    vehicle = vehicle(),
                    signedIn = true,
                    loading = false,
                    errorMessage = null,
                    busy = false,
                    onEdit = {},
                    onDelete = { deleteRequested = true },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("vehicle-delete").performClick()
        composeRule.onNodeWithText("Delete Test car?").assertIsDisplayed()
        composeRule.onNodeWithText("This removes this vehicle and its documents, readings, services, expenses and reminders from this device. Other vehicles and accounts are not affected.").assertIsDisplayed()
        assertEquals(false, deleteRequested)
        composeRule.onNodeWithText("Delete", useUnmergedTree = true).performClick()
        assertEquals(true, deleteRequested)
    }

    private fun vehicle() = VehicleProfile(
        vehicleId = "vehicle-a",
        vehicleType = VehicleType.CAR,
        nickname = "Test car",
        manufacturer = null,
        model = null,
        variant = null,
        manufacturingYear = null,
        registrationNumber = null,
        fuelType = null,
        engineCapacityCc = null,
        fuelCapacity = null,
        currentOdometerKm = BigDecimal("1234.5"),
        purchaseDate = null,
        colour = null,
        transmissionType = null,
        registrationDate = null,
        registrationExpiryDate = null,
        insuranceProvider = null,
        insurancePolicyNumber = null,
        insuranceStartDate = null,
        insuranceExpiryDate = null,
    )
}
