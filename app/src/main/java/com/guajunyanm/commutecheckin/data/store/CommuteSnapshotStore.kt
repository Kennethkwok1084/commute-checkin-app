package com.guajunyanm.commutecheckin.data.store

import android.content.Context
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import org.json.JSONObject

class CommuteSnapshotStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    data class RouteGeo(
        val locationLabel: String,
        val latitude: Double?,
        val longitude: Double?,
    )

    fun saveExceptionSnoozeUntil(triggerAtMillis: Long) {
        preferences.edit()
            .putLong(KEY_EXCEPTION_SNOOZE_UNTIL, triggerAtMillis)
            .apply()
    }

    fun readExceptionSnoozeUntil(): Long {
        return preferences.getLong(KEY_EXCEPTION_SNOOZE_UNTIL, 0L)
    }

    fun saveRouteGeo(routeId: String, locationLabel: String, latitude: Double?, longitude: Double?) {
        val all = readRouteGeoMap().toMutableMap()
        all[routeId] = RouteGeo(
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
        )
        persistRouteGeoMap(all)
    }

    fun readRouteGeoMap(): Map<String, RouteGeo> {
        val raw = preferences.getString(KEY_ROUTE_GEO_MAP_JSON, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, RouteGeo>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val routeId = keys.next()
                val item = root.optJSONObject(routeId) ?: continue
                val latitude = if (item.has("latitude")) item.optDouble("latitude") else null
                val longitude = if (item.has("longitude")) item.optDouble("longitude") else null
                result[routeId] = RouteGeo(
                    locationLabel = item.optString("locationLabel", ""),
                    latitude = latitude,
                    longitude = longitude,
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveOnDutyTimeOverride(time: String?) {
        preferences.edit()
            .putString(KEY_ON_DUTY_TIME_OVERRIDE, time)
            .apply()
    }

    fun readOnDutyTimeOverride(): String? {
        return preferences.getString(KEY_ON_DUTY_TIME_OVERRIDE, null)
    }

    fun save(
        state: CommuteState,
        lastNormalState: CommuteState,
        routeName: String,
        countdownMinutes: Int,
        weekExceptionCount: Int,
        exceptionPendingCount: Int,
        exceptionType: String?,
        exceptionNote: String?,
        exceptionReportedAt: String?,
    ) {
        preferences.edit()
            .putString(KEY_STATE, state.name)
            .putString(KEY_LAST_NORMAL_STATE, lastNormalState.name)
            .putString(KEY_ROUTE, routeName)
            .putInt(KEY_COUNTDOWN, countdownMinutes)
            .putInt(KEY_WEEK_EXCEPTION_COUNT, weekExceptionCount)
            .putInt(KEY_EXCEPTION_PENDING_COUNT, exceptionPendingCount)
            .putString(KEY_EXCEPTION_TYPE, exceptionType)
            .putString(KEY_EXCEPTION_NOTE, exceptionNote)
            .putString(KEY_EXCEPTION_REPORTED_AT, exceptionReportedAt)
            .apply()
    }

    fun read(): SnapshotData {
        val stateName = preferences.getString(KEY_STATE, CommuteState.PENDING.name)
        val state = CommuteState.valueOf(stateName ?: CommuteState.PENDING.name)
        val lastNormalStateName = preferences.getString(KEY_LAST_NORMAL_STATE, CommuteState.PENDING.name)
        val lastNormalState = CommuteState.valueOf(lastNormalStateName ?: CommuteState.PENDING.name)
        val routeName = preferences.getString(KEY_ROUTE, "3号线通勤线") ?: "3号线通勤线"
        val countdown = preferences.getInt(KEY_COUNTDOWN, 25)
        val weekExceptionCount = preferences.getInt(KEY_WEEK_EXCEPTION_COUNT, 0)
        val exceptionPendingCount = preferences.getInt(KEY_EXCEPTION_PENDING_COUNT, 0)
        val exceptionType = preferences.getString(KEY_EXCEPTION_TYPE, null)
        val exceptionNote = preferences.getString(KEY_EXCEPTION_NOTE, null)
        val exceptionReportedAt = preferences.getString(KEY_EXCEPTION_REPORTED_AT, null)
        return SnapshotData(
            state = state,
            lastNormalState = lastNormalState,
            routeName = routeName,
            countdownMinutes = countdown,
            weekExceptionCount = weekExceptionCount,
            exceptionPendingCount = exceptionPendingCount,
            exceptionType = exceptionType,
            exceptionNote = exceptionNote,
            exceptionReportedAt = exceptionReportedAt,
        )
    }

    data class SnapshotData(
        val state: CommuteState,
        val lastNormalState: CommuteState,
        val routeName: String,
        val countdownMinutes: Int,
        val weekExceptionCount: Int,
        val exceptionPendingCount: Int,
        val exceptionType: String?,
        val exceptionNote: String?,
        val exceptionReportedAt: String?,
    )

    private companion object {
        private const val PREF_NAME = "commute_snapshot_store"
        private const val KEY_STATE = "state"
        private const val KEY_LAST_NORMAL_STATE = "last_normal_state"
        private const val KEY_ROUTE = "route"
        private const val KEY_COUNTDOWN = "countdown"
        private const val KEY_WEEK_EXCEPTION_COUNT = "week_exception_count"
        private const val KEY_EXCEPTION_PENDING_COUNT = "exception_pending_count"
        private const val KEY_EXCEPTION_TYPE = "exception_type"
        private const val KEY_EXCEPTION_NOTE = "exception_note"
        private const val KEY_EXCEPTION_REPORTED_AT = "exception_reported_at"
        private const val KEY_EXCEPTION_SNOOZE_UNTIL = "exception_snooze_until"
        private const val KEY_ROUTE_GEO_MAP_JSON = "route_geo_map_json"
        private const val KEY_ON_DUTY_TIME_OVERRIDE = "on_duty_time_override"
    }

    private fun persistRouteGeoMap(map: Map<String, RouteGeo>) {
        val root = JSONObject()
        map.forEach { (routeId, geo) ->
            val node = JSONObject()
            node.put("locationLabel", geo.locationLabel)
            if (geo.latitude != null) {
                node.put("latitude", geo.latitude)
            }
            if (geo.longitude != null) {
                node.put("longitude", geo.longitude)
            }
            root.put(routeId, node)
        }
        preferences.edit()
            .putString(KEY_ROUTE_GEO_MAP_JSON, root.toString())
            .apply()
    }
}
