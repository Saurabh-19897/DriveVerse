package com.driveverse.app

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.driveverse.app.core.data.vehicle.VehicleDocumentViewer
import com.driveverse.app.core.domain.vehicle.*
import com.driveverse.app.ui.screens.VehicleM2Screen
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleM2ScreensTest {
    @get:Rule val compose = createComposeRule()
    private val vehicle = VehicleProfile(
        vehicleId = "test", vehicleType = VehicleType.CAR, nickname = "Synthetic car",
        manufacturer = null, model = null, variant = null, manufacturingYear = null,
        registrationNumber = null, fuelType = FuelType.PETROL, engineCapacityCc = null,
        fuelCapacity = null, currentOdometerKm = null, purchaseDate = null, colour = null,
        transmissionType = null, registrationDate = null, registrationExpiryDate = null,
        insuranceProvider = null, insurancePolicyNumber = null, insuranceStartDate = null, insuranceExpiryDate = null,
    )
    private val repo = FakeRepository(VehicleM2Data(vehicle, emptyList(), emptyList(), emptyList()))
    private fun show(section: String) {
        val vm = VehicleM2ViewModel(repo, object : VehicleDocumentViewer {
            override suspend fun render(vehicleId: String, documentId: String, page: Int): M2Result<Pair<Bitmap, Int>> =
                M2Result.Failed(M2Error.MISSING_FILE)
        })
        compose.setContent { MaterialTheme { VehicleM2Screen("test", section, vm) } }
        compose.waitUntil(5_000) { repo.observed }
    }

    @Test fun documentCategoryAndDeletionRequireConfirmation() {
        repo.state.value = repo.state.value?.copy(documents = listOf(VehicleDocument("doc", DocumentCategory.PUC, "Synthetic.png", "image/png", 20, false)))
        show("documents")
        compose.onNodeWithText("Import document").performClick()
        compose.onNodeWithText("Choose document category").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Delete this record?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        assertNull(repo.deleted)
    }

    @Test fun fuelFormSavesExactValuesAndReturnsToList() {
        show("fuel")
        compose.onNodeWithText("Mileage: insufficient data").assertExists()
        compose.onNodeWithText("Add fuel log").performClick()
        compose.onNodeWithText("Quantity").performTextInput("10.125")
        compose.onNodeWithText("Total cost").performTextInput("100.25")
        compose.onNodeWithText("Save fuel log").performScrollTo().performClick()
        compose.waitUntil(5_000) { repo.savedFuel != null }
        assertEquals(BigDecimal("10.125"), repo.savedFuel?.quantity)
        assertEquals(BigDecimal("100.25"), repo.savedFuel?.cost)
        compose.onNodeWithText("Add fuel log").assertExists()
    }

    @Test fun odometerFormAndLinkedRestrictions() {
        repo.state.value = repo.state.value?.copy(readings = listOf(
            OdometerReading("reading", BigDecimal("123.4"), 100, "FUEL", true),
        ))
        show("odometer")
        compose.onNodeWithText("Edit").assertIsNotEnabled()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        compose.onNodeWithText("Add reading").performClick()
        compose.onNodeWithText("Odometer km").performTextInput("200.0")
        compose.onNodeWithText("Save reading").performScrollTo().performClick()
        compose.waitUntil(5_000) { repo.savedReading != null }
        assertEquals(BigDecimal("200.0"), repo.savedReading)
    }

    private class FakeRepository(initial: VehicleM2Data) : VehicleM2Repository {
        val state = MutableStateFlow<VehicleM2Data?>(initial)
        @Volatile var observed = false
        @Volatile var savedFuel: FuelDraft? = null
        @Volatile var savedReading: BigDecimal? = null
        @Volatile var deleted: String? = null
        override fun observe(vehicleId: String): Flow<VehicleM2Data?> { observed = true; return state }
        override suspend fun importDocument(vehicleId: String, source: String, category: DocumentCategory) = M2Result.Ok(Unit)
        override suspend fun deleteDocument(vehicleId: String, documentId: String): M2Result<Unit> { deleted = documentId; return M2Result.Ok(Unit) }
        override suspend fun saveFuel(vehicleId: String, id: String?, draft: FuelDraft): M2Result<Unit> { savedFuel = draft; return M2Result.Ok(Unit) }
        override suspend fun deleteFuel(vehicleId: String, id: String) = M2Result.Ok(Unit)
        override suspend fun saveReading(vehicleId: String, id: String?, time: Long, km: BigDecimal): M2Result<Unit> {
            savedReading = km; return M2Result.Ok(Unit)
        }
        override suspend fun deleteReading(vehicleId: String, id: String) = M2Result.Ok(Unit)
    }
}
