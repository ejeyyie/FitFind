package com.fitfind.app.ui.facility

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.BuildConfig
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentFacilityDetailBinding
import com.fitfind.app.models.FacilityRecommendation
import com.fitfind.app.models.Lobby
import com.fitfind.app.ui.LocationViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.fitfind.app.utils.TextUtils

class FacilityDetailFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentFacilityDetailBinding? = null
    private val binding get() = _binding!!

    // holds the mini map that shows the route
    private var routeMap: GoogleMap? = null

    // shared container that holds pinned location from MapFragment
    private lateinit var locationViewModel: LocationViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFacilityDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // get the shared location container
        locationViewModel = ViewModelProvider(requireActivity())[LocationViewModel::class.java]

        // gets the facility data from the cards
        val recommendation = arguments?.getParcelable<FacilityRecommendation>("recommendation")

        // if no facility data was passed, just go back
        if (recommendation == null) {
            findNavController().popBackStack()
            return
        }

        val facility = recommendation.facility

        // back button
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        // create lobby button — passes facility id and name to the create lobby screen
        binding.btnCreateLobby.setOnClickListener {
            val bundle = Bundle()
            bundle.putString("facility_id", facility.id ?: "")
            bundle.putString("facility_name", facility.name ?: "")
            findNavController().navigate(R.id.action_facilityDetailFragment_to_createLobbyFragment, bundle)
        }

        // view route button
        binding.btnViewRoute.setOnClickListener {
            val facilityLatLng = LatLng(facility.latitude, facility.longitude)

            // show the route card and scroll down
            binding.cardRouteMap.visibility = View.VISIBLE
            binding.scrollView.post {
                binding.scrollView.smoothScrollTo(0, binding.cardRouteMap.bottom)
            }

            // check if user set a custom pin location on the map
            if (locationViewModel.hasCustomLocation()) {
                // uses the custom pinned location
                val originLat = locationViewModel.customLat!!
                val originLng = locationViewModel.customLng!!
                val origin = LatLng(originLat, originLng)
                fetchAndDrawRoute(origin, facilityLatLng)
            } else {
                // uses the current user location
                val hasPermission = ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (!hasPermission) {
                    Toast.makeText(requireContext(), "Location permission needed to show route", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val locationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
                locationClient.lastLocation.addOnSuccessListener { location ->
                    val originLat = location?.latitude ?: 14.4081
                    val originLng = location?.longitude ?: 121.0415
                    val origin = LatLng(originLat, originLng)
                    fetchAndDrawRoute(origin, facilityLatLng)
                }
            }
        }

        // fills the facility info section
        binding.tvFacilityHeroName.text = facility.name ?: ""
        loadFacilityImages(facility.images)

        // outputs the distance. if distance was not calculated, show blank
        if (recommendation.distance == 0.0) {
            binding.tvFacilityHeroDistance.text = ""
        } else {
            binding.tvFacilityHeroDistance.text = "${"%.1f".format(recommendation.distance)} km away"
        }

        binding.tvHours.text = TextUtils.getTodayHoursText(facility)
        binding.tvAddress.text = facility.address ?: ""
        binding.tvPhone.text = facility.contact ?: ""


        binding.chipGroupSports.removeAllViews()
        for (sport in facility.sport_type) {
            val chip = com.google.android.material.chip.Chip(requireContext())
            chip.text = sport.replaceFirstChar { it.uppercase() }
            chip.setTextColor(android.graphics.Color.WHITE)
            chip.chipBackgroundColor = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#2BBFB3")
            )
            chip.isClickable = false
            chip.isCheckable = false
            binding.chipGroupSports.addView(chip)
        }

        // load the active lobbies available in this facility
        loadFacilityLobbies(facility.id ?: "")

        // set up the mini map inside the route card
        val mapFragment = childFragmentManager.findFragmentById(R.id.routeMapFragment) as? SupportMapFragment
        mapFragment?.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        routeMap = googleMap
        routeMap?.uiSettings?.isZoomControlsEnabled = true
        routeMap?.uiSettings?.isScrollGesturesEnabled = true
    }

    private fun loadFacilityImages(images: List<String>?) {
        // if no images, keep the placeholder visible and do nothing else
        if (images.isNullOrEmpty()) {
            binding.ivFacilityHero.visibility = View.VISIBLE
            binding.vpFacilityImages.visibility = View.GONE
            binding.dotsContainer.visibility = View.GONE
            return
        }

        // has images — show the carousel, hide the placeholder
        binding.ivFacilityHero.visibility = View.GONE
        binding.vpFacilityImages.visibility = View.VISIBLE

        // set up the adapter
        val adapter = FacilityImageAdapter(images)
        binding.vpFacilityImages.adapter = adapter

        // only show dots if there's more than one image
        if (images.size > 1) {
            binding.dotsContainer.visibility = View.VISIBLE
            setupDots(images.size)

            // update dots when user swipes
            binding.vpFacilityImages.registerOnPageChangeCallback(object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    updateDots(position, images.size)
                }
            })
        }
    }

    private fun setupDots(count: Int) {
        binding.dotsContainer.removeAllViews()
        for (i in 0 until count) {
            val dot = android.widget.TextView(requireContext())
            dot.text = "●"
            dot.textSize = 10f
            dot.setTextColor(
                if (i == 0) android.graphics.Color.WHITE
                else android.graphics.Color.parseColor("#80FFFFFF")
            )
            dot.setPadding(4, 0, 4, 0)
            binding.dotsContainer.addView(dot)
        }
    }

    private fun updateDots(activeIndex: Int, count: Int) {
        for (i in 0 until count) {
            val dot = binding.dotsContainer.getChildAt(i) as? android.widget.TextView
            dot?.setTextColor(
                if (i == activeIndex) android.graphics.Color.WHITE
                else android.graphics.Color.parseColor("#80FFFFFF")
            )
        }
    }

    // gets routes and draws it
    private fun fetchAndDrawRoute(origin: LatLng, destination: LatLng) {

        binding.routeProgressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                // call the Routes API in the background so the UI doesn't freeze
                val routePoints = withContext(Dispatchers.IO) {
                    callRoutesApi(origin, destination)
                }

                // if we got no points back, something went wrong
                if (routePoints.isEmpty()) {
                    Toast.makeText(requireContext(), "Could not get route", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // after receiving routesapi response, draw the direction
                drawRouteOnMap(origin, destination, routePoints)

            } catch (e: Exception) {
                Log.d("FITFIND", "Route error: " + e.message)
                Toast.makeText(requireContext(), "Error fetching route", Toast.LENGTH_SHORT).show()
            } finally {
                // always hide the spinner when done, success or fail
                binding.routeProgressBar.visibility = View.GONE
            }
        }
    }

    // sends a request to Google Routes API and returns the route as a list of points
    private fun callRoutesApi(origin: LatLng, destination: LatLng): List<LatLng> {
        val apiKey = BuildConfig.ROUTES_API_KEY

        // open a connection to the Routes API
        val url = URL("https://routes.googleapis.com/directions/v2:computeRoutes")
        val connection = url.openConnection() as HttpURLConnection

        // set up the request headers
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("X-Goog-Api-Key", apiKey)
        connection.setRequestProperty("X-Goog-FieldMask", "routes.polyline.encodedPolyline")
        connection.doOutput = true

        val body = """
            {
                "origin": {
                    "location": {
                        "latLng": {
                            "latitude": ${origin.latitude},
                            "longitude": ${origin.longitude}
                        }
                    }
                },
                "destination": {
                    "location": {
                        "latLng": {
                            "latitude": ${destination.latitude},
                            "longitude": ${destination.longitude}
                        }
                    }
                },
                "travelMode": "WALK",
                "computeAlternativeRoutes": false
            }
        """.trimIndent()

        connection.outputStream.write(body.toByteArray())

        val responseCode = connection.responseCode
        if (responseCode != 200) {
            val errorBody = connection.errorStream?.bufferedReader()?.readText() ?: "no error body"
            Log.d("FITFIND", "Routes API error: " + responseCode + " — " + errorBody)
            return emptyList()
        }

        val response = connection.inputStream.bufferedReader().readText()
        Log.d("FITFIND", "Routes API response: " + response)

        val json = JSONObject(response)
        val encodedPolyline = json
            .getJSONArray("routes")
            .getJSONObject(0)
            .getJSONObject("polyline")
            .getString("encodedPolyline")

        return decodePolyline(encodedPolyline)
    }

    // draws the route line and markers on the mini map
    private fun drawRouteOnMap(origin: LatLng, destination: LatLng, points: List<LatLng>) {

        routeMap?.clear()

        // draws direction line: user -----------> destination
        routeMap?.addPolyline(
            PolylineOptions()
                .addAll(points)
                .width(10f)
                .color(android.graphics.Color.parseColor("#2BBFB3"))
                .geodesic(true)
        )

        // place user marker
        routeMap?.addMarker(
            MarkerOptions()
                .position(origin)
                .title("Your location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
        )

        // place facility marker
        routeMap?.addMarker(
            MarkerOptions()
                .position(destination)
                .title("Facility")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN))
        )

        // zoom the camera so both markers are visible on screen
        val bounds = LatLngBounds.Builder()
            .include(origin)
            .include(destination)
            .build()

        routeMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120))
    }

    // decodes Google's encoded polyline format into a list of LatLng points
    private fun decodePolyline(encoded: String): List<LatLng> {
        val points = mutableListOf<LatLng>()
        var index = 0
        var lat = 0
        var lng = 0

        while (index < encoded.length) {
            var shift = 0
            var result = 0
            var b: Int

            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)

            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0

            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)

            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            points.add(LatLng(lat / 1E5, lng / 1E5))
        }

        return points
    }

    private fun getSportIcon(sport: String?): String {
        return when (sport?.trim()?.lowercase()) {
            "basketball" -> "🏀"
            "volleyball" -> "🏐"
            "badminton" -> "🏸"
            "football"-> "⚽"
            "tennis" -> "🎾"
            "pickleball" -> "🏓"
            "billiards" -> "🎱"
            "bowling" -> "🎳"
            else -> "🏆"
        }
    }

    // gets all available lobbies within the facility
    private fun loadFacilityLobbies(facilityId: String) {
        binding.lobbiesProgressBar.visibility = View.VISIBLE
        binding.lobbiesContainer.removeAllViews()
        binding.cardLobbiesEmpty.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getAllLobbies()
                Log.d("FITFIND", "Facility lobbies response: " + response.code())

                if (response.isSuccessful && response.body() != null) {
                    val allLobbies = response.body()!!.lobbies

                    // only keep lobbies that belong to this facility
                    val facilityLobbies = allLobbies.filter { lobby ->
                        lobby.facilityId == facilityId
                    }

                    if (facilityLobbies.isEmpty()) {
                        binding.cardLobbiesEmpty.visibility = View.VISIBLE
                    } else {
                        for (lobby in facilityLobbies) {
                            addLobbyCard(lobby)
                        }
                    }
                } else {
                    binding.cardLobbiesEmpty.visibility = View.VISIBLE
                }

            } catch (e: Exception) {
                Log.d("FITFIND", "Error loading facility lobbies: " + e.message)
                binding.cardLobbiesEmpty.visibility = View.VISIBLE
            } finally {
                binding.lobbiesProgressBar.visibility = View.GONE
            }
        }
    }

    // lobby card
    private fun addLobbyCard(lobby: Lobby) {
        val container = binding.lobbiesContainer
        val itemView = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_lobby_card, container, false)

        itemView.findViewById<TextView>(R.id.tvSportIcon).text =
            getSportIcon(lobby.sportType)

        itemView.findViewById<TextView>(R.id.tvLobbyHostName).text = lobby.lobbyName
        itemView.findViewById<TextView>(R.id.tvLobbyFacility).text = lobby.location + ": " + lobby.sportType
        itemView.findViewById<TextView>(R.id.tvLobbyDetails).text = lobby.gameMode + " | " + lobby.gameType + " | " + lobby.time
        itemView.findViewById<TextView>(R.id.tvLobbyPlayers).text = TextUtils.getPlayersText(lobby)

        itemView.setOnClickListener {
            val bundle = Bundle()
            bundle.putString("lobby_id", lobby.id)
            findNavController().navigate(R.id.action_facilityDetailFragment_to_lobbyDetailFragment, bundle)
        }

        container.addView(itemView)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}