package com.guajunyanm.commutecheckin.domain.model

data class CommuteNodeUi(
    val title: String,
    val planTime: String,
    val description: String,
    val status: NodeStatus,
)

enum class NodeStatus {
    DONE,
    CURRENT,
    PENDING,
}

enum class CommuteType(
    val apiValue: String,
    val label: String,
) {
    SUBWAY(apiValue = "transit", label = "地铁"),
    WALK(apiValue = "walking", label = "步行"),
    BIKE(apiValue = "bicycling", label = "骑行"),
    MIXED(apiValue = "mixed", label = "混合");

    companion object {
        fun fromApiValue(value: String?): CommuteType {
            return when (value?.lowercase()) {
                SUBWAY.apiValue -> SUBWAY
                WALK.apiValue -> WALK
                BIKE.apiValue -> BIKE
                MIXED.apiValue -> MIXED
                else -> SUBWAY
            }
        }
    }
}

data class RouteUiModel(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val commuteType: CommuteType,
    val isDefault: Boolean,
    val locationLabel: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class RouteProfileUiModel(
    val id: String,
    val name: String,
    val isActive: Boolean,
    val waypointCount: Int,
    val totalDurationMinutes: Int,
)

data class ExceptionUiModel(
    val type: String,
    val note: String,
    val reportedAt: String,
)

data class TodayCommuteUiModel(
    val dateLabel: String,
    val isWorkday: Boolean,
    val onDutyTime: String,
    val selectedRouteName: String,
    val suggestedDepartTime: String,
    val countdownMinutes: Int,
    val state: CommuteState,
    val weekExceptionCount: Int,
    val exceptionPendingCount: Int,
    val activeException: ExceptionUiModel?,
    val nodes: List<CommuteNodeUi>,
    val routes: List<RouteUiModel>,
    val routeProfiles: List<RouteProfileUiModel> = emptyList(),
    val activeRouteProfileId: String? = null,
)
