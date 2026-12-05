package com.fitfind.app.ui.admin

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.ActivityAdminBinding
import com.fitfind.app.models.Facility
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding
    private lateinit var session: SessionManager
    private var facilityList: List<Facility> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)

        // if somehow a non-admin gets here, kick them out
        if (!session.isAdmin()) {
            startActivity(Intent(this, com.fitfind.app.ui.MainActivity::class.java))
            finish()
            return
        }

        binding.tvAdminName.text = "Welcome, " + session.getName()

        binding.btnAddFacility.setOnClickListener {
            startActivity(Intent(this, AddEditFacilityActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            session.clearSession()
            startActivity(Intent(this, com.fitfind.app.ui.auth.LoginActivity::class.java))
            finish()
        }

        loadFacilities()
    }

    override fun onResume() {
        super.onResume()
        // reload facilities when coming back from add/edit screen
        loadFacilities()
    }

    private fun loadFacilities() {
        binding.progressBar.visibility = View.VISIBLE
        binding.facilitiesContainer.removeAllViews()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getFacilities()

                if (response.isSuccessful && response.body() != null) {
                    facilityList = response.body()!!.facilities
                    binding.tvFacilityCount.text = facilityList.size.toString() + " facilities total"

                    for (facility in facilityList) {
                        addFacilityCard(facility)
                    }
                } else {
                    Toast.makeText(this@AdminActivity, "Failed to load facilities", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.d("FITFIND", "Admin load error: " + e.message)
                Toast.makeText(this@AdminActivity, "Network error: " + e.message, Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun addFacilityCard(facility: Facility) {
        val container = binding.facilitiesContainer
        val itemView = LayoutInflater.from(this)
            .inflate(R.layout.item_admin_facility_card, container, false)

        // fill in facility details
        itemView.findViewById<TextView>(R.id.tvFacilityName).text = facility.name ?: ""
        itemView.findViewById<TextView>(R.id.tvFacilityAddress).text = facility.address ?: ""
        itemView.findViewById<TextView>(R.id.tvFacilitySports).text = facility.sport_type.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
        itemView.findViewById<TextView>(R.id.tvFacilityHours).text = facility.operating_hours.open + " - " + facility.operating_hours.close
        itemView.findViewById<TextView>(R.id.tvFacilityStatus).text = if (facility.is_active) "Active" else "Inactive"
        itemView.findViewById<TextView>(R.id.tvFacilityStatus).setTextColor(
            if (facility.is_active) android.graphics.Color.parseColor("#2BBFB3")
            else android.graphics.Color.parseColor("#FF5252")
        )

        // edit button — passes facility id to the edit screen
        itemView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnEditFacility).setOnClickListener {
            val intent = Intent(this, AddEditFacilityActivity::class.java)
            intent.putExtra("facility_id", facility.id)
            intent.putExtra("facility_name", facility.name)
            intent.putExtra("facility_address", facility.address)
            intent.putExtra("facility_contact", facility.contact)
            intent.putExtra("facility_barangay", facility.barangay)
            intent.putExtra("facility_open", facility.operating_hours.open)
            intent.putExtra("facility_close", facility.operating_hours.close)
            intent.putExtra("facility_is_active", facility.is_active)
            intent.putExtra("facility_lat", facility.latitude)
            intent.putExtra("facility_lng", facility.longitude)
            intent.putStringArrayListExtra("facility_sports", ArrayList(facility.sport_type))
            startActivity(intent)
        }

        // delete button — shows confirmation dialog
        itemView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnDeleteFacility).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Facility")
                .setMessage("Are you sure you want to delete " + facility.name + "?")
                .setPositiveButton("Delete") { _, _ ->
                    deleteFacility(facility.id ?: "")
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        container.addView(itemView)
    }

    private fun deleteFacility(facilityId: String) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteFacility(facilityId)

                if (response.isSuccessful) {
                    Toast.makeText(this@AdminActivity, "Facility deleted", Toast.LENGTH_SHORT).show()
                    loadFacilities()
                } else {
                    Toast.makeText(this@AdminActivity, "Failed to delete facility", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Toast.makeText(this@AdminActivity, "Network error: " + e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}