package com.fitfind.app.map

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.models.Facility
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import com.fitfind.app.ui.LocationViewModel
import com.fitfind.app.utils.TextUtils

class MapFragment : Fragment(), OnMapReadyCallback {

    var mMap: GoogleMap? = null
    var locationClient: FusedLocationProviderClient? = null
    private val markerFacilityMap = mutableMapOf<Marker, Facility>()
    private var allFacilities: List<Facility> = emptyList()
    private lateinit var locationViewModel: LocationViewModel

    private var userMarker: Marker? = null
    private var isPinMode: Boolean = false
    private var isUsingCustomLocation: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        locationViewModel = ViewModelProvider(requireActivity())[LocationViewModel::class.java]
        locationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        view.findViewById<com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton>(
            R.id.btnRecommendFacility
        ).setOnClickListener {

            // for ze recommender
            // if user using custom location, pass the "customed" location
            val bundle = Bundle()
            if (isUsingCustomLocation && userMarker != null) {
                bundle.putDouble("customLat", userMarker!!.position.latitude)
                bundle.putDouble("customLng", userMarker!!.position.longitude)
            } else { // if default or just gps only, pass the sentinel prime
                bundle.putDouble("customLat", -1.0)
                bundle.putDouble("customLng", -1.0)
            }
            findNavController().navigate(R.id.recommenderFragment, bundle)
        }

        // pin mode button
        view.findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnPinLocation
        ).setOnClickListener {
            if (isUsingCustomLocation) {
                // during the state of pin mode, change the button to x
                resetToGpsLocation()
            } else if (!isPinMode) {
                // if not in pin mode, show the pin location mode
                enterPinMode()
            } else {
                // if button is already in pin mode, just go back bradar
                exitPinMode()
            }
        }

        // move pin button. will only be shown if user is in pin mode
        view.findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnMovePinLocation
        ).setOnClickListener {
            enterPinMode()
        }

        // search bar
        view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etMapSearch
        ).addTextChangedListener { text ->
            val query = text.toString().trim().lowercase()
            if (query.isEmpty()) {
                hideSearchResults()
            } else {
                searchFacilities(query)
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        showUserLocation()
        showFacilities()
        setupInfoWindow()
        setupMapTapForPinMode() // listen for taps when pin mode is active
    }

    // Pin mode
    private fun enterPinMode() {
        isPinMode = true
        Toast.makeText(requireContext(), "Tap anywhere on the map to set your location", Toast.LENGTH_SHORT).show()

        // show X on pin button while in pin mode
        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnPinLocation
        ).setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
    }

    // gtfo of pin mode
    private fun exitPinMode() {
        isPinMode = false

        // restore correct icon depending on state
        val icon = if (isUsingCustomLocation) {
            android.R.drawable.ic_menu_close_clear_cancel // still pinned, show X
        } else {
            android.R.drawable.ic_menu_mylocation // no pin, show location icon
        }

        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnPinLocation
        ).setImageResource(icon)
    }

    // for user putting pin in pin mode. tap listner
    private fun setupMapTapForPinMode() {
        mMap?.setOnMapClickListener { latLng ->
            if (isPinMode) {
                placeCustomPin(latLng)
                exitPinMode()
            }
        }
    }

    // putis pin here
    private fun placeCustomPin(latLng: LatLng) {
        userMarker?.remove()

        userMarker = mMap?.addMarker(
            MarkerOptions()
                .position(latLng)
                .title("Pinned location")
                .icon(BitmapDescriptorFactory.fromBitmap(makeBlueDot()))
                .anchor(0.5f, 0.5f)
        )

        isUsingCustomLocation = true
        locationViewModel.setCustomLocation(latLng.latitude, latLng.longitude)

        // pin mode button become x
        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnPinLocation
        ).setImageResource(android.R.drawable.ic_menu_close_clear_cancel)

        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnMovePinLocation
        ).visibility = View.VISIBLE

        mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 14f))

        Toast.makeText(requireContext(), "Location pinned!", Toast.LENGTH_SHORT).show()
    }

    private fun resetToGpsLocation() {
        isUsingCustomLocation = false
        locationViewModel.clearCustomLocation()

        // restore pin icon, hide move pin button
        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnPinLocation
        ).setImageResource(android.R.drawable.ic_menu_mylocation)

        requireView().findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.btnMovePinLocation
        ).visibility = View.GONE

        userMarker?.remove()
        userMarker = null

        showUserLocation()

        Toast.makeText(requireContext(), "Switched back to your GPS location", Toast.LENGTH_SHORT).show()
    }

    private fun searchFacilities(query: String) {
        val container = requireView().findViewById<LinearLayout>(R.id.searchResultsContainer)
        val card      = requireView().findViewById<androidx.cardview.widget.CardView>(R.id.cardSearchResults)

        container.removeAllViews()

        val results = allFacilities.filter { facility ->
            facility.name?.lowercase()?.contains(query) == true
        }

        if (results.isEmpty()) {
            card.visibility = View.GONE
            return
        }

        card.visibility = View.VISIBLE

        results.take(5).forEach { facility ->
            val item = TextView(requireContext()).apply {
                text     = facility.name ?: ""
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor("#1A3A5C"))
                setPadding(40, 32, 40, 32)
                isClickable = true
                isFocusable = true
            }

            item.setOnClickListener {
                val facilityLocation = LatLng(facility.latitude, facility.longitude)
                mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(facilityLocation, 17f))

                markerFacilityMap.entries
                    .find { it.value.id == facility.id }
                    ?.key?.showInfoWindow()

                hideSearchResults()

                requireView().findViewById<com.google.android.material.textfield.TextInputEditText>(
                    R.id.etMapSearch
                ).setText("")
            }

            container.addView(item)

            val divider = View(requireContext()).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
                setBackgroundColor(android.graphics.Color.parseColor("#F0F4F7"))
            }
            container.addView(divider)
        }
    }

    private fun hideSearchResults() {
        requireView().findViewById<androidx.cardview.widget.CardView>(
            R.id.cardSearchResults
        ).visibility = View.GONE
    }

    private fun setupInfoWindow() {
        mMap?.setInfoWindowAdapter(object : GoogleMap.InfoWindowAdapter {
            override fun getInfoWindow(marker: Marker): View? = null

            override fun getInfoContents(marker: Marker): View? {
                // skip info window for user markers
                if (marker.title == "You are here" || marker.title == "Pinned location") return null
                val facility = markerFacilityMap[marker] ?: return null
                val infoView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.map_info_window, null)

                infoView.findViewById<TextView>(R.id.tvInfoName).text    = facility.name
                infoView.findViewById<TextView>(R.id.tvInfoAddress).text = facility.address
                infoView.findViewById<TextView>(R.id.tvInfoHours).text   =
                    TextUtils.getTodayHoursText(facility)
                infoView.findViewById<TextView>(R.id.tvInfoSports).text  =
                    facility.sport_type.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }

                return infoView
            }
        })

        // if info window was tapped
        mMap?.setOnInfoWindowClickListener { marker ->
            val facility = markerFacilityMap[marker] ?: return@setOnInfoWindowClickListener

            val recommendation = com.fitfind.app.models.FacilityRecommendation(
                rank           = 0,
                facility       = facility,
                weighted_score = 0.0,
                distance       = 0.0,
                sport_score    = 0.0,
                hours_score    = 0.0
            )

            val bundle = Bundle().apply {
                putParcelable("recommendation", recommendation)
            }
            findNavController().navigate(R.id.facilityDetailFragment, bundle)
        }
    }

    fun showFacilities() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getFacilities()
                Log.d("FITFIND", "Facilities response code: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val facilities = response.body()!!.facilities
                    allFacilities  = facilities

                    for (facility in facilities) {
                        if (!facility.is_active) continue

                        val facilityLocation = LatLng(facility.latitude, facility.longitude)
                        val marker = mMap?.addMarker(
                            MarkerOptions()
                                .position(facilityLocation)
                                .title(facility.name)
                                .snippet(facility.address)
                                .icon(BitmapDescriptorFactory.fromBitmap(makeTealDot()))
                        )

                        if (marker != null) {
                            markerFacilityMap[marker] = facility
                        }

                        Log.d("FITFIND", "Added marker: ${facility.name}")
                    }
                } else {
                    Log.d("FITFIND", "Failed to fetch facilities: ${response.code()}")
                }

            } catch (e: Exception) {
                Log.d("FITFIND", "Error fetching facilities: ${e.message}")
            }
        }
    }

    fun showUserLocation() {
        val hasPermission = ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
            return
        }

        // ── GPS FIX: use requestLocationUpdates for a fresh fix ───────────────
        // instead of lastLocation (which can be stale), we request a live update
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000L // ask for update every 5 seconds
        ).setMaxUpdates(1) // we only need ONE fresh fix here
            .build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return

                // ── GPS FIX: ignore if accuracy is worse than 30 meters ───────
                if (location.accuracy > 30f) {
                    Log.d("FITFIND", "Location fix too inaccurate (${location.accuracy}m), skipping")
                    return
                }

                val userLatLng = LatLng(location.latitude, location.longitude)

                // remove old marker before placing new one
                userMarker?.remove()

                userMarker = mMap?.addMarker(
                    MarkerOptions()
                        .position(userLatLng)
                        .title("You are here")
                        .icon(BitmapDescriptorFactory.fromBitmap(makeBlueDot()))
                        .anchor(0.5f, 0.5f)
                )

                mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 14f))

                Log.d("FITFIND", "User location set (accuracy: ${location.accuracy}m)")

                // stop listening after we get the good fix
                locationClient?.removeLocationUpdates(this)
            }
        }

        locationClient?.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    fun makeBlueDot(): Bitmap {
        val size = 48
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val white = Paint().apply { color = Color.WHITE; isAntiAlias = true }
        canvas.drawCircle(24f, 24f, 24f, white)
        val blue = Paint().apply { color = Color.parseColor("#4285F4"); isAntiAlias = true }
        canvas.drawCircle(24f, 24f, 17f, blue)
        return bitmap
    }

    fun makeTealDot(): Bitmap {
        val size = 48
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val white = Paint().apply { color = Color.WHITE; isAntiAlias = true }
        canvas.drawCircle(24f, 24f, 24f, white)
        val teal = Paint().apply { color = Color.parseColor("#2BBFB3"); isAntiAlias = true }
        canvas.drawCircle(24f, 24f, 17f, teal)
        return bitmap
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 1001 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showUserLocation()
        }
    }
}