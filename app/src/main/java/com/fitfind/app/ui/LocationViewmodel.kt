package com.fitfind.app.ui

import androidx.lifecycle.ViewModel

class LocationViewModel : ViewModel() {
    // null means no custom pin set, use GPS
    var customLat: Double? = null
    var customLng: Double? = null

    fun setCustomLocation(lat: Double, lng: Double) {
        customLat = lat
        customLng = lng
    }

    fun clearCustomLocation() {
        customLat = null
        customLng = null
    }

    fun hasCustomLocation(): Boolean {
        return customLat != null && customLng != null
    }
}