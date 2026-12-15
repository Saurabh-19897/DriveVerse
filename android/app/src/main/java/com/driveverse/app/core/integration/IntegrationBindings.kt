package com.driveverse.app.core.integration

import com.driveverse.app.core.data.auth.FirebaseAuthRepository
import com.driveverse.app.core.data.auth.SupabaseRoleClaimProvisioner
import com.driveverse.app.core.data.auth.AndroidGoogleCredentialProvider
import com.driveverse.app.core.data.auth.GoogleCredentialProvider
import com.driveverse.app.core.data.account.RoomUserAccountRepository
import com.driveverse.app.core.data.vehicle.RoomVehicleRepository
import com.driveverse.app.core.data.vehicle.RoomVehicleM2Repository
import com.driveverse.app.core.data.vehicle.VehicleDocumentViewer
import com.driveverse.app.core.domain.vehicle.VehicleM2Repository
import com.driveverse.app.core.data.account.AccountDeletionConfirmationJournal
import com.driveverse.app.core.data.account.SharedPreferencesAccountDeletionConfirmationJournal
import com.driveverse.app.core.data.notifications.FirebaseDeviceTokenRepository
import com.driveverse.app.core.data.routing.DefaultMapConfigurationProvider
import com.driveverse.app.core.data.routing.EdgeFunctionPlaceRepository
import com.driveverse.app.core.data.routing.EdgeFunctionRouteRepository
import com.driveverse.app.core.data.storage.SupabaseCloudStorageRepository
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.GoogleIdTokenSource
import com.driveverse.app.core.domain.auth.SupabaseIdentityClaimProvisioner
import com.driveverse.app.core.domain.account.UserAccountRepository
import com.driveverse.app.core.domain.vehicle.VehicleRepository
import com.driveverse.app.core.domain.routing.MapConfigurationProvider
import com.driveverse.app.core.domain.routing.PlaceRepository
import com.driveverse.app.core.domain.routing.RouteRepository
import com.driveverse.app.core.domain.storage.CloudStorageRepository
import com.driveverse.app.core.integration.connectivity.AndroidConnectivityMonitor
import com.driveverse.app.core.integration.connectivity.ConnectivityMonitor
import com.driveverse.app.core.integration.firebase.FirebaseRealtimeDatabaseDataSource
import com.driveverse.app.core.integration.firebase.RealtimeDatabaseDataSource
import com.driveverse.app.core.integration.notifications.AndroidNotificationRouter
import com.driveverse.app.core.integration.notifications.AndroidNotificationPreferences
import com.driveverse.app.core.integration.notifications.NotificationPreferences
import com.driveverse.app.core.integration.notifications.NotificationRouter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class IntegrationBindings {
    @Binds abstract fun bindVehicleHistoryRepository(implementation: com.driveverse.app.core.data.vehicle.RoomVehicleHistoryRepository): com.driveverse.app.core.domain.vehicle.VehicleHistoryRepository
    @Binds abstract fun bindVehicleMaintenanceRepository(implementation: com.driveverse.app.core.data.vehicle.RoomVehicleMaintenanceRepository): com.driveverse.app.core.domain.vehicle.VehicleMaintenanceRepository
    @Binds abstract fun bindAuthRepository(implementation: FirebaseAuthRepository): AuthRepository
    @Binds abstract fun bindGoogleIdTokenSource(implementation: com.driveverse.app.core.data.auth.CredentialManagerGoogleIdTokenSource): GoogleIdTokenSource
    @Binds abstract fun bindGoogleCredentialProvider(implementation: AndroidGoogleCredentialProvider): GoogleCredentialProvider
    @Binds abstract fun bindRoleClaimProvisioner(implementation: SupabaseRoleClaimProvisioner): SupabaseIdentityClaimProvisioner
    @Binds abstract fun bindUserAccountRepository(implementation: RoomUserAccountRepository): UserAccountRepository
    @Binds abstract fun bindVehicleRepository(implementation: RoomVehicleRepository): VehicleRepository
    @Binds abstract fun bindVehicleM2Repository(implementation: RoomVehicleM2Repository): VehicleM2Repository
    @Binds abstract fun bindVehicleDocumentViewer(implementation: RoomVehicleM2Repository): VehicleDocumentViewer
    @Binds abstract fun bindAccountDeletionConfirmationJournal(
        implementation: SharedPreferencesAccountDeletionConfirmationJournal,
    ): AccountDeletionConfirmationJournal
    @Binds abstract fun bindDeviceTokenRepository(implementation: FirebaseDeviceTokenRepository): com.driveverse.app.core.data.notifications.DeviceTokenRepository
    @Binds abstract fun bindRealtimeDatabaseDataSource(implementation: FirebaseRealtimeDatabaseDataSource): RealtimeDatabaseDataSource
    @Binds abstract fun bindConnectivityMonitor(implementation: AndroidConnectivityMonitor): ConnectivityMonitor
    @Binds abstract fun bindNotificationRouter(implementation: AndroidNotificationRouter): NotificationRouter
    @Binds abstract fun bindNotificationPreferences(implementation: AndroidNotificationPreferences): NotificationPreferences
    @Binds abstract fun bindRouteRepository(implementation: EdgeFunctionRouteRepository): RouteRepository
    @Binds abstract fun bindPlaceRepository(implementation: EdgeFunctionPlaceRepository): PlaceRepository
    @Binds abstract fun bindMapConfigurationProvider(implementation: DefaultMapConfigurationProvider): MapConfigurationProvider
    @Binds abstract fun bindCloudStorageRepository(implementation: SupabaseCloudStorageRepository): CloudStorageRepository
}
