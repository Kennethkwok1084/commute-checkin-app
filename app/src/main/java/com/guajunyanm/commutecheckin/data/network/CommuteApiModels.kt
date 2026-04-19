package com.guajunyanm.commutecheckin.data.network

import com.google.gson.annotations.SerializedName

data class ApiEnvelope<T>(
    val code: Int,
    val message: String,
    val data: T?,
)

data class AuthRegisterRequest(
    val username: String,
    val password: String,
)

data class AuthLoginRequest(
    val username: String,
    val password: String,
)

data class UserSummaryDto(
    val id: Int,
    val username: String,
)

data class AuthLoginDataDto(
    @SerializedName("access_token")
    val accessToken: String,
    val user: UserSummaryDto,
)

data class CommuteSettingsDto(
    @SerializedName("check_in_time")
    val checkInTime: String,
)

data class RouteNodeDto(
    val id: Int,
    @SerializedName("node_name")
    val nodeName: String,
    @SerializedName("node_type")
    val nodeType: String?,
    @SerializedName("node_order")
    val nodeOrder: Int,
    @SerializedName("estimated_minutes")
    val estimatedMinutes: Int,
    @SerializedName("is_enabled")
    val isEnabled: Boolean,
)

data class RouteNodeCreateRequest(
    @SerializedName("node_name")
    val nodeName: String,
    @SerializedName("node_type")
    val nodeType: String,
    @SerializedName("node_order")
    val nodeOrder: Int,
    @SerializedName("estimated_minutes")
    val estimatedMinutes: Int,
)

data class RouteNodeUpdateRequest(
    @SerializedName("node_name")
    val nodeName: String,
    @SerializedName("node_type")
    val nodeType: String,
    @SerializedName("estimated_minutes")
    val estimatedMinutes: Int,
    @SerializedName("node_order")
    val nodeOrder: Int? = null,
)

data class DailyCommuteNodeDto(
    val id: Int,
    @SerializedName("route_node_id")
    val routeNodeId: Int?,
    @SerializedName("node_name")
    val nodeName: String,
    @SerializedName("node_type")
    val nodeType: String?,
    @SerializedName("node_order")
    val nodeOrder: Int,
    @SerializedName("planned_time")
    val plannedTime: String?,
    @SerializedName("completed_time")
    val completedTime: String?,
)

data class CommuteDetailDto(
    val id: Int,
    @SerializedName("commute_date")
    val commuteDate: String,
    val status: String,
    @SerializedName("is_abnormal_sample")
    val isAbnormalSample: Boolean,
    @SerializedName("abnormal_reason")
    val abnormalReason: String?,
    @SerializedName("eta_minutes")
    val etaMinutes: Int?,
    @SerializedName("current_node")
    val currentNode: DailyCommuteNodeDto?,
    @SerializedName("next_node")
    val nextNode: DailyCommuteNodeDto?,
    @SerializedName("started_at")
    val startedAt: String?,
    @SerializedName("finished_at")
    val finishedAt: String?,
    val nodes: List<DailyCommuteNodeDto>,
)

data class CommuteStartRequest(
    @SerializedName("start_source")
    val startSource: String,
)

data class CommuteNodeCompletionRequest(
    @SerializedName("route_node_id")
    val routeNodeId: Int,
    @SerializedName("completed_at")
    val completedAt: String,
    @SerializedName("completed_by")
    val completedBy: String,
)

data class CommuteAbnormalRequest(
    @SerializedName("is_abnormal_sample")
    val isAbnormalSample: Boolean,
    val reason: String?,
    @SerializedName("exclude_from_learning")
    val excludeFromLearning: Boolean?,
)
