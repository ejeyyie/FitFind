package com.fitfind.app.utils

import com.fitfind.app.models.Facility
import com.fitfind.app.models.Lobby
import java.util.Calendar

object TextUtils {

    fun getTodayKey(): String {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        var todayKey = ""
        if (dayOfWeek == Calendar.SUNDAY) {
            todayKey = "sunday"
        } else if (dayOfWeek == Calendar.MONDAY) {
            todayKey = "monday"
        } else if (dayOfWeek == Calendar.TUESDAY) {
            todayKey = "tuesday"
        } else if (dayOfWeek == Calendar.WEDNESDAY) {
            todayKey = "wednesday"
        } else if (dayOfWeek == Calendar.THURSDAY) {
            todayKey = "thursday"
        } else if (dayOfWeek == Calendar.FRIDAY) {
            todayKey = "friday"
        } else if (dayOfWeek == Calendar.SATURDAY) {
            todayKey = "saturday"
        }
        return todayKey
    }

    fun getTodayHoursText(facility: Facility): String {
        val todayKey = getTodayKey()
        val byDay = facility.operating_hours_by_day

        var resultText = ""

        if (byDay != null && byDay.containsKey(todayKey)) {
            val blocksList = byDay[todayKey] ?: emptyList()
            for (i in blocksList.indices) {
                val block = blocksList[i]
                if (i > 0) {
                    resultText = resultText + ", "
                }
                resultText = resultText + block.open + " - " + block.close
            }
        } else {
            resultText = facility.operating_hours.open + " - " + facility.operating_hours.close
        }

        return resultText
    }

    fun getPlayersText(lobby: Lobby): String {
        if (lobby.status == "full" || lobby.playersRequired <= 0) {
            return "Lobby is full"
        }
        return "Looking for - ${lobby.playersRequired} Players"
    }
}