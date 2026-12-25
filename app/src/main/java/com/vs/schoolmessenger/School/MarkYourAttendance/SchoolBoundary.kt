package com.vs.schoolmessenger.School.MarkYourAttendance

import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffLocationData
import com.vs.schoolmessenger.Utils.LocationDistanceCalculator

object SchoolBoundary {

    /** True within the allowed distance of any location. One with a missing or wrong value is left out. */
    fun isInside(locations: List<StaffLocationData>, latitude: Double, longitude: Double): Boolean {
        val calculator = LocationDistanceCalculator()
        return locations.any { location ->
            val schoolLatitude = location.latitude.orEmpty().toDoubleOrNull()
            val schoolLongitude = location.longitude.orEmpty().toDoubleOrNull()
            val allowedMeters = location.distance.orEmpty().toDoubleOrNull()
            schoolLatitude != null && schoolLongitude != null && allowedMeters != null &&
                    calculator.calculateDistance(latitude, longitude, schoolLatitude, schoolLongitude) <= allowedMeters
        }
    }
}
