package com.fitfind.app.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import com.google.gson.annotations.SerializedName

// ── AUTH ──────────────────────────────────────────────────────────────────────

data class RegisterRequest(
    val username: String,
    val password: String,
    val name: String,
    val age: Int,
    val gender: String,
    val skill_level: String,
    val sport_type: String
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class UserProfile(
    val name: String,
    val age: Int,
    val gender: String,
    val skill_level: String,
    val sport_type: String
)

data class RegisterResponse(
    val success: Boolean,
    val user_id: String,
    val message: String,
    val profile: UserProfile
)

data class LoginResponse(
    val success: Boolean,
    val user_id: String,
    val is_admin: Boolean,
    val message: String,
    val profile: UserProfile
)

data class ProfileResponse(
    val success: Boolean,
    val profile: Map<String, Any>
)

// ── LOBBY ─────────────────────────────────────────────────────────────────────

data class CreateLobbyRequest(
    val user_id:          String,
    val facility_id:      String,
    val sport_type:       String,
    val game_mode:        String,
    val game_format:      String,
    val time:             String,
    val location:         String,
    val players_required: Int,
    val lobby_name:       String? = null
)

data class FindLobbyRequest(
    val user_id: String,
    val sport_type: String,
    val game_mode: String?,
    val game_type: String,
    val time: String,
    val location: String
)

data class LobbyMatch(
    val lobby_id: String,
    val lobby_name: String,
    val name: String,
    val sport: String,
    val game_mode: String,
    val game_type: String,
    val skill: String,
    val time: String,
    val location: String,
    val score: Int,
    val percentage: String,
    val notes: List<String>
)

data class FindLobbiesResponse(
    val success: Boolean,
    val total_matches: Int,
    val expired_removed: Int,
    val best_match: LobbyMatch?,
    val all_matches: List<LobbyMatch>
)

data class CreateLobbyResponse(
    val success: Boolean,
    val lobby_id: String,
    val lobby_name: String,
    val expires_at: String,
    val message: String
)

data class Lobby(
    @SerializedName("_id")          val id: String = "",
    @SerializedName("lobby_name")   val lobbyName: String = "",
    @SerializedName("facility_id") val facilityId: String = "",
    @SerializedName("name")         val name: String = "",
    @SerializedName("sport_type")   val sportType: String = "",
    @SerializedName("game_mode")    val gameMode: String = "",
    @SerializedName("game_format")  val gameType: String = "",
    @SerializedName("skill_level")  val skillLevel: String = "",
    @SerializedName("time")         val time: String = "",
    @SerializedName("location")     val location: String = "",
    @SerializedName("gender")       val gender: String = "",
    @SerializedName("age")          val age: Any = "",
    @SerializedName("created_by")   val createdBy: String = "",
    @SerializedName("players_required") val playersRequired: Int = 0,
    @SerializedName("facility_name")    val facilityName: String = "",
    @SerializedName("status")           val status: String = "",
    @SerializedName("users_joined") val usersJoined: List<String>? = null
)

data class GetLobbiesResponse(
    val success: Boolean,
    val total: Int,
    val lobbies: List<Lobby>
)

data class DeleteExpiredResponse(
    val success: Boolean,
    val deleted: Int,
    val message: String
)

data class LobbyDetailResponse(
    val success: Boolean,
    val lobby: Lobby
)

data class JoinLobbyRequest(
    val user_id:  String,
    val lobby_id: String
)

data class LeaveLobbyRequest(
    val user_id:  String,
    val lobby_id: String
)

data class CloseLobbyRequest(
    val user_id:  String,
    val lobby_id: String
)


// ── FACILITY ──────────────────────────────────────────────────────────────────

// for searching facility
data class FacilityRequest(
    val admin_id: String,
    val name: String,
    val barangay: String,
    val sport_type: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val operating_hours: String,
    val contact: String = "",
    val amenities: List<String> = emptyList(),
    val notes: String = ""
)

@Parcelize
data class OperatingHours(
    val open: String = "",
    val close: String = ""
) : Parcelable

@Parcelize
data class Facility(
    val id: String = "",
    val name: String = "",
    val barangay: String = "",
    val sport_type: List<String> = emptyList(),
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val operating_hours: OperatingHours = OperatingHours(),
    val operating_hours_by_day: Map<String, List<OperatingHours>>? = null,
    val contact: String = "",
    val is_active: Boolean = false,
    val images: List<String>? = null
) : Parcelable

data class FacilitiesResponse(
    val success: Boolean,
    val facilities: List<Facility>,
    val total: Int
)

data class GenericResponse(
    val success: Boolean,
    val message: String
)
// for fetching user inputs for the recommender
data class FacilityRecommenderRequest(
    @SerializedName("preferred_sport") val preferredSport: String,
    @SerializedName("preferred_time")  val preferredTime: String,
    @SerializedName("user_lat")        val userLat: Double,
    @SerializedName("user_lng")        val userLng: Double,
    @SerializedName("max_distance")    val maxDistance: Double
)

data class RecommendFacilitiesResponse(
    val success: Boolean,
    val total_matched: Int,
    val recommendations: List<FacilityRecommendation>  // a list of knn output
)

@Parcelize
data class FacilityRecommendation(
    val rank: Int = 0,
    val facility: Facility = Facility(),
    val weighted_score: Double = 0.0,
    val distance: Double = 0.0,
    val sport_score: Double = 0.0,
    val hours_score: Double = 0.0
) : Parcelable

// ── FIND MATCH ────────────────────────────────────────────────────────────────

data class FindMatchRequest(
    val user_id:        String,
    val sport_type:     String,
    val game_mode:      String,
    val game_format:    String,
    val scheduled_time: String,
    val user_lat:       Double,
    val user_lng:       Double,
    val skill_level:    String
)

@Parcelize
data class MatchedLobby(
    val lobby_id:         String = "",
    val lobby_name:       String = "",
    val sport_type:       String = "",
    val game_mode:        String = "",
    val game_format:      String = "",
    val scheduled_time:   String = "",
    val facility_id:      String = "",
    val facility_name:    String = "",
    val players_required: Int    = 0,
    val distance_km:      Double = 0.0,
    val jaccard_score:    Double = 0.0
) : Parcelable

data class FindMatchResponse(
    val success:       Boolean,
    val total_matched: Int,
    val top_lobbies:   List<MatchedLobby>
)

data class AddFacilityRequest(
    val name: String,
    val address: String,
    val contact: String,
    val barangay: String,
    val open_time: String,
    val close_time: String,
    val latitude: Double,
    val longitude: Double,
    val sport_type: List<String>,
    val is_active: Boolean
)

data class EditFacilityRequest(
    val name: String,
    val address: String,
    val contact: String,
    val barangay: String,
    val open_time: String,
    val close_time: String,
    val latitude: Double,
    val longitude: Double,
    val sport_type: List<String>,
    val is_active: Boolean
)