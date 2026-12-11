package com.driveverse.app.core.data.routing

import com.driveverse.app.core.common.CloudConfigurationProvider
import com.driveverse.app.core.domain.routing.MapConfigurationProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultMapConfigurationProvider @Inject constructor(
    private val cloudConfigurationProvider: CloudConfigurationProvider,
) : MapConfigurationProvider {
    override fun styleUrl(): String = cloudConfigurationProvider.value.mapStyleUrl
}
