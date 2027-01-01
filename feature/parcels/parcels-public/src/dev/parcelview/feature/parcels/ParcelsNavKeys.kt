package dev.parcelview.feature.parcels

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every NavKey of the parcels feature. */
sealed interface ParcelsNavKey : NavKey {
    companion object {
        /** Feature name used to register this feature's navigation entries (`navigationEntries`). */
        const val FEATURE_NAME = "parcels"
    }
}

@Serializable data object ParcelsList : ParcelsNavKey
@Serializable data class ParcelDetail(val trackingId: String) : ParcelsNavKey
