package com.fitfind.app.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.ActivityAddEditFacilityBinding
import com.fitfind.app.models.AddFacilityRequest
import com.fitfind.app.models.EditFacilityRequest
import kotlinx.coroutines.launch

class AddEditFacilityActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditFacilityBinding

    // if facilityId is not null, we are editing. if null, we are adding
    private var facilityId: String? = null
    private var isEditMode: Boolean = false

    // list of sports the admin has checked
    private val selectedSports = mutableListOf<String>()

    private val allSports = listOf(
        "Basketball", "Tennis", "Badminton",
        "Volleyball", "Football", "Pickleball",
        "Billiards", "Bowling"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditFacilityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        facilityId = intent.getStringExtra("facility_id")
        isEditMode = facilityId != null

        // change title depending on mode
        binding.tvTitle.text = if (isEditMode) "Edit Facility" else "Add Facility"
        binding.btnSave.text = if (isEditMode) "Save Changes" else "Add Facility"

        binding.btnBack.setOnClickListener { finish() }

        setupSportCheckboxes()

        // if editing, fill in the existing values
        if (isEditMode) {
            prefillFields()
        }

        binding.btnSave.setOnClickListener {
            saveFacility()
        }
    }

    // creates a checkbox for each sport dynamically
    private fun setupSportCheckboxes() {
        binding.sportCheckboxContainer.removeAllViews()

        for (sport in allSports) {
            val checkbox = android.widget.CheckBox(this)
            checkbox.text = sport
            checkbox.setTextColor(android.graphics.Color.parseColor("#1A3A5C"))
            checkbox.textSize = 14f
            checkbox.tag = sport

            checkbox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    if (!selectedSports.contains(sport)) {
                        selectedSports.add(sport)
                    }
                } else {
                    selectedSports.remove(sport)
                }
            }

            binding.sportCheckboxContainer.addView(checkbox)
        }
    }

    // fills in all the fields with existing facility data when editing
    private fun prefillFields() {
        binding.etFacilityName.setText(intent.getStringExtra("facility_name") ?: "")
        binding.etFacilityAddress.setText(intent.getStringExtra("facility_address") ?: "")
        binding.etFacilityContact.setText(intent.getStringExtra("facility_contact") ?: "")
        binding.etFacilityBarangay.setText(intent.getStringExtra("facility_barangay") ?: "")
        binding.etOpenTime.setText(intent.getStringExtra("facility_open") ?: "")
        binding.etCloseTime.setText(intent.getStringExtra("facility_close") ?: "")
        binding.etLatitude.setText(intent.getDoubleExtra("facility_lat", 0.0).toString())
        binding.etLongitude.setText(intent.getDoubleExtra("facility_lng", 0.0).toString())
        binding.switchIsActive.isChecked = intent.getBooleanExtra("facility_is_active", true)

        // check the sports that the facility already has
        val existingSports = intent.getStringArrayListExtra("facility_sports") ?: arrayListOf()
        selectedSports.addAll(existingSports)

        // tick the checkboxes for existing sports
        for (i in 0 until binding.sportCheckboxContainer.childCount) {
            val checkbox = binding.sportCheckboxContainer.getChildAt(i) as? android.widget.CheckBox
            if (checkbox != null && existingSports.contains(checkbox.tag as String)) {
                checkbox.isChecked = true
            }
        }
    }

    private fun saveFacility() {
        val name      = binding.etFacilityName.text.toString().trim()
        val address   = binding.etFacilityAddress.text.toString().trim()
        val contact   = binding.etFacilityContact.text.toString().trim()
        val barangay  = binding.etFacilityBarangay.text.toString().trim()
        val openTime  = binding.etOpenTime.text.toString().trim()
        val closeTime = binding.etCloseTime.text.toString().trim()
        val latStr    = binding.etLatitude.text.toString().trim()
        val lngStr    = binding.etLongitude.text.toString().trim()
        val isActive  = binding.switchIsActive.isChecked

        // validation
        if (name.isEmpty() || address.isEmpty() || contact.isEmpty() ||
            barangay.isEmpty() || openTime.isEmpty() || closeTime.isEmpty() ||
            latStr.isEmpty() || lngStr.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedSports.isEmpty()) {
            Toast.makeText(this, "Please select at least one sport", Toast.LENGTH_SHORT).show()
            return
        }

        val lat = latStr.toDoubleOrNull()
        val lng = lngStr.toDoubleOrNull()

        if (lat == null || lng == null) {
            Toast.makeText(this, "Please enter valid coordinates", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSave.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                if (isEditMode) {
                    // edit existing facility
                    val response = RetrofitClient.api.editFacility(
                        facilityId!!,
                        EditFacilityRequest(
                            name             = name,
                            address          = address,
                            contact          = contact,
                            barangay         = barangay,
                            open_time        = openTime,
                            close_time       = closeTime,
                            latitude         = lat,
                            longitude        = lng,
                            sport_type       = selectedSports,
                            is_active        = isActive
                        )
                    )

                    if (response.isSuccessful) {
                        Toast.makeText(this@AddEditFacilityActivity, "Facility updated!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@AddEditFacilityActivity, "Failed to update: " + response.errorBody()?.string(), Toast.LENGTH_LONG).show()
                    }

                } else {
                    // add new facility
                    val response = RetrofitClient.api.addFacility(
                        AddFacilityRequest(
                            name             = name,
                            address          = address,
                            contact          = contact,
                            barangay         = barangay,
                            open_time        = openTime,
                            close_time       = closeTime,
                            latitude         = lat,
                            longitude        = lng,
                            sport_type       = selectedSports,
                            is_active        = isActive
                        )
                    )

                    if (response.isSuccessful) {
                        Toast.makeText(this@AddEditFacilityActivity, "Facility added!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@AddEditFacilityActivity, "Failed to add: " + response.errorBody()?.string(), Toast.LENGTH_LONG).show()
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(this@AddEditFacilityActivity, "Network error: " + e.message, Toast.LENGTH_LONG).show()
            } finally {
                binding.btnSave.isEnabled = true
                binding.progressBar.visibility = View.GONE
            }
        }
    }
}