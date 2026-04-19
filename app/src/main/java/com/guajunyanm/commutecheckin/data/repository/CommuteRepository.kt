package com.guajunyanm.commutecheckin.data.repository

import android.content.Context
import android.util.Log
import com.guajunyanm.commutecheckin.data.network.ApiClient
import com.guajunyanm.commutecheckin.data.network.ApiEnvelope
import com.guajunyanm.commutecheckin.data.network.AuthLoginRequest
import com.guajunyanm.commutecheckin.data.network.AuthRegisterRequest
import com.guajunyanm.commutecheckin.data.network.CommuteAbnormalRequest
import com.guajunyanm.commutecheckin.data.network.CommuteDetailDto
import com.guajunyanm.commutecheckin.data.network.CommuteNodeCompletionRequest
import com.guajunyanm.commutecheckin.data.network.CommuteStartRequest
import com.guajunyanm.commutecheckin.data.network.DailyCommuteNodeDto
import com.guajunyanm.commutecheckin.data.network.RouteNodeCreateRequest
import com.guajunyanm.commutecheckin.data.network.RouteNodeDto
import com.guajunyanm.commutecheckin.data.network.RouteNodeUpdateRequest
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.domain.model.CommuteType
import com.guajunyanm.commutecheckin.domain.model.CommuteNodeUi
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.domain.model.CommuteStateMachine
import com.guajunyanm.commutecheckin.domain.model.ExceptionUiModel
import com.guajunyanm.commutecheckin.domain.model.NodeStatus
import com.guajunyanm.commutecheckin.domain.model.RouteProfileUiModel
import com.guajunyanm.commutecheckin.domain.model.RouteUiModel
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel
import java.util.Collections
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException

class CommuteRepository(context: Context) {
    private val appContext = context.applicationContext
    private val snapshotStore = CommuteSnapshotStore(appContext)
    private val apiService = ApiClient.service
    private val authPreferences = appContext.getSharedPreferences(PREF_API_AUTH, Context.MODE_PRIVATE)

    private var lastNormalState: CommuteState = CommuteState.PENDING
    private var accessToken: String? = authPreferences.getString(KEY_ACCESS_TOKEN, null)
    private var selectedRouteId: String? = authPreferences.getString(KEY_SELECTED_ROUTE_ID, null)
    private var activeRouteProfileId: String? = authPreferences.getString(KEY_ACTIVE_ROUTE_PROFILE_ID, null)
    private var routeProfiles: MutableList<RouteProfileLocal> = mutableListOf()
    private var authJustCompleted: Boolean = false

    private val _uiState = MutableStateFlow(defaultUiModel())
    val uiState: StateFlow<TodayCommuteUiModel> = _uiState.asStateFlow()

    private data class RouteProfileLocal(
        val id: String,
        val name: String,
        val waypoints: List<RouteUiModel>,
    )

    fun hasSession(): Boolean {
        val username = authPreferences.getString(KEY_USERNAME, null)
        val password = authPreferences.getString(KEY_PASSWORD, null)
        return !username.isNullOrBlank() && !password.isNullOrBlank()
    }

    suspend fun authenticate(
        username: String,
        password: String,
        registerIfMissing: Boolean,
    ): Boolean {
        if (username.isBlank() || password.isBlank()) {
            return false
        }
        return runCatching {
            val loginRequest = AuthLoginRequest(
                username = username.trim(),
                password = password,
            )
            val loginResponse = runCatching {
                apiService.login(loginRequest)
            }.recoverCatching {
                if (!registerIfMissing) {
                    throw it
                }
                apiService.register(
                    AuthRegisterRequest(
                        username = username.trim(),
                        password = password,
                    ),
                )
                apiService.login(loginRequest)
            }.getOrThrow()

            ensureEnvelopeSuccess(loginResponse)
            val token = loginResponse.data?.accessToken
                ?: throw IllegalStateException("missing access token in login response")

            accessToken = token
            authPreferences.edit()
                .putString(KEY_ACCESS_TOKEN, token)
                .putString(KEY_USERNAME, username.trim())
                .putString(KEY_PASSWORD, password)
                .apply()
            authJustCompleted = true
            true
        }.onFailure { error ->
            Log.e(TAG, "authenticate failed", error)
        }.getOrDefault(false)
    }

    fun logout() {
        selectedRouteId = null
        activeRouteProfileId = null
        routeProfiles.clear()
        clearAccessToken()
        authPreferences.edit()
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_SELECTED_ROUTE_ID)
            .remove(KEY_ACTIVE_ROUTE_PROFILE_ID)
            .remove(KEY_ROUTE_PROFILES_JSON)
            .apply()
    }

    init {
        routeProfiles = loadRouteProfiles().toMutableList()
        ensureRouteProfileInitialized()

        val saved = snapshotStore.read()
        val onDutyOverride = snapshotStore.readOnDutyTimeOverride()
        lastNormalState = saved.lastNormalState
        val activeException = if (
            saved.exceptionType != null &&
            saved.exceptionNote != null &&
            saved.exceptionReportedAt != null &&
            saved.exceptionPendingCount > 0
        ) {
            ExceptionUiModel(
                type = saved.exceptionType,
                note = saved.exceptionNote,
                reportedAt = saved.exceptionReportedAt,
            )
        } else {
            null
        }
        val activeProfile = activeProfile()
        _uiState.value = _uiState.value.copy(
            selectedRouteName = activeProfile?.name ?: saved.routeName,
            onDutyTime = normalizeOnDutyTime(onDutyOverride) ?: _uiState.value.onDutyTime,
            suggestedDepartTime = suggestDepartTime(
                onDutyTime = normalizeOnDutyTime(onDutyOverride) ?: _uiState.value.onDutyTime,
                countdownMinutes = saved.countdownMinutes,
            ),
            countdownMinutes = saved.countdownMinutes,
            state = saved.state,
            weekExceptionCount = saved.weekExceptionCount,
            exceptionPendingCount = saved.exceptionPendingCount,
            activeException = activeException,
            nodes = nodesForState(saved.state, activeProfile?.waypoints ?: _uiState.value.routes),
            routes = activeProfile?.waypoints ?: emptyList(),
            routeProfiles = routeProfilesUi(),
            activeRouteProfileId = activeRouteProfileId,
        )
    }

    suspend fun refreshFromRemote(): Boolean {
        return runCatching {
            val routes = callWithAuth { authorization ->
                apiService.listRouteNodes(authorization = authorization, enabled = true)
            }.data.orEmpty()
            val settings = runCatching {
                callWithAuth { authorization -> apiService.getSettings(authorization) }.data
            }.getOrNull()
            val today = callWithAuth { authorization -> apiService.getTodayCommute(authorization) }.data
            applyRemoteState(
                routes = routes,
                today = today,
                onDutyTime = settings?.checkInTime,
                suppressProcessState = authJustCompleted,
            )
            authJustCompleted = false
            true
        }.onFailure { error ->
            Log.e(TAG, "refreshFromRemote failed", error)
        }.getOrDefault(false)
    }

    fun selectRoute(routeId: String): Boolean {
        val routes = _uiState.value.routes
        if (routes.none { it.id == routeId }) {
            return false
        }
        val updatedRoutes = routes.map { route ->
            route.copy(isDefault = route.id == routeId)
        }
        selectedRouteId = routeId
        authPreferences.edit().putString(KEY_SELECTED_ROUTE_ID, routeId).apply()

        val selectedRoute = updatedRoutes.first { it.isDefault }
        val newState = _uiState.value.copy(
            selectedRouteName = selectedRoute.name,
            routes = updatedRoutes,
        )
        _uiState.value = newState
        persist(newState)
        return true
    }

    fun createRouteProfile(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            return false
        }
        val newId = "profile_${System.currentTimeMillis()}"
        routeProfiles.add(
            RouteProfileLocal(
                id = newId,
                name = trimmed,
                waypoints = emptyList(),
            ),
        )
        activeRouteProfileId = newId
        persistRouteProfiles()
        pushRouteProfilesToUi()
        return true
    }

    fun renameRouteProfile(profileId: String, name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            return false
        }
        val index = routeProfiles.indexOfFirst { profile -> profile.id == profileId }
        if (index < 0) {
            return false
        }
        routeProfiles[index] = routeProfiles[index].copy(name = trimmed)
        persistRouteProfiles()
        pushRouteProfilesToUi()
        return true
    }

    fun deleteRouteProfile(profileId: String): Boolean {
        if (routeProfiles.size <= 1) {
            return false
        }
        val removed = routeProfiles.removeAll { profile -> profile.id == profileId }
        if (!removed) {
            return false
        }
        if (activeRouteProfileId == profileId) {
            activeRouteProfileId = routeProfiles.firstOrNull()?.id
        }
        persistRouteProfiles()
        pushRouteProfilesToUi()
        return true
    }

    suspend fun switchRouteProfile(profileId: String): Boolean {
        val profile = routeProfiles.firstOrNull { item -> item.id == profileId } ?: return false
        activeRouteProfileId = profileId
        persistRouteProfiles()
        return runCatching {
            syncBackendToProfile(profile)
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "switchRouteProfile failed", error)
        }.getOrDefault(false)
    }

    suspend fun addRoute(name: String, durationMinutes: Int, commuteType: CommuteType): Boolean {
        require(name.isNotBlank()) { "route name must not be blank" }
        require(durationMinutes in 1..300) { "route duration must be between 1 and 300" }
        return runCatching {
            val nextOrder = (_uiState.value.routes.size + 1).coerceAtLeast(1)
            callWithAuth { authorization ->
                apiService.createRouteNode(
                    authorization = authorization,
                    body = RouteNodeCreateRequest(
                        nodeName = name.trim(),
                        nodeType = commuteType.apiValue,
                        nodeOrder = nextOrder,
                        estimatedMinutes = durationMinutes,
                    ),
                )
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "addRoute failed", error)
        }.getOrDefault(false)
    }

    suspend fun updateRoute(
        routeId: String,
        name: String,
        durationMinutes: Int,
        commuteType: CommuteType,
    ): Boolean {
        require(name.isNotBlank()) { "route name must not be blank" }
        require(durationMinutes in 1..300) { "route duration must be between 1 and 300" }

        val nodeId = routeId.toIntOrNull() ?: return false
        return runCatching {
            callWithAuth { authorization ->
                apiService.updateRouteNode(
                    authorization = authorization,
                    nodeId = nodeId,
                    body = RouteNodeUpdateRequest(
                        nodeName = name.trim(),
                        nodeType = commuteType.apiValue,
                        estimatedMinutes = durationMinutes,
                        nodeOrder = null,
                    ),
                )
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "updateRoute failed", error)
        }.getOrDefault(false)
    }

    suspend fun deleteRoute(routeId: String): Boolean {
        val nodeId = routeId.toIntOrNull() ?: return false
        return runCatching {
            callWithAuth { authorization ->
                apiService.deleteRouteNode(
                    authorization = authorization,
                    nodeId = nodeId,
                )
            }
            if (selectedRouteId == routeId) {
                selectedRouteId = null
                authPreferences.edit().remove(KEY_SELECTED_ROUTE_ID).apply()
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "deleteRoute failed", error)
        }.getOrDefault(false)
    }

    fun updateOnDutyTime(time: String): Boolean {
        val normalized = normalizeOnDutyTime(time) ?: return false
        val updated = _uiState.value.copy(
            onDutyTime = normalized,
            suggestedDepartTime = suggestDepartTime(
                onDutyTime = normalized,
                countdownMinutes = _uiState.value.countdownMinutes,
            ),
        )
        _uiState.value = updated
        snapshotStore.saveOnDutyTimeOverride(normalized)
        persist(updated)
        return true
    }

    fun updateRouteLocation(routeId: String, locationLabel: String, latitude: Double?, longitude: Double?): Boolean {
        val trimmedLabel = locationLabel.trim()
        val routes = _uiState.value.routes
        if (routes.none { route -> route.id == routeId }) {
            return false
        }

        snapshotStore.saveRouteGeo(
            routeId = routeId,
            locationLabel = trimmedLabel,
            latitude = latitude,
            longitude = longitude,
        )

        val updated = _uiState.value.copy(
            routes = routes.map { route ->
                if (route.id == routeId) {
                    route.copy(
                        locationLabel = trimmedLabel,
                        latitude = latitude,
                        longitude = longitude,
                    )
                } else {
                    route
                }
            },
        )
        _uiState.value = updated
        val active = activeProfile()
        if (active != null) {
            replaceActiveProfile(
                active.copy(
                    waypoints = updated.routes,
                ),
            )
        }
        persistRouteProfiles()
        persist(updated)
        return true
    }

    suspend fun moveRouteNodeUp(routeId: String): Boolean {
        return moveRouteNode(routeId = routeId, direction = -1)
    }

    suspend fun moveRouteNodeDown(routeId: String): Boolean {
        return moveRouteNode(routeId = routeId, direction = 1)
    }

    private suspend fun moveRouteNode(routeId: String, direction: Int): Boolean {
        val current = _uiState.value.routes
        val fromIndex = current.indexOfFirst { route -> route.id == routeId }
        if (fromIndex < 0) {
            return false
        }
        val targetIndex = fromIndex + direction
        if (targetIndex !in current.indices) {
            return false
        }

        return runCatching {
            val reordered = current.toMutableList()
            Collections.swap(reordered, fromIndex, targetIndex)

            reordered.forEachIndexed { index, route ->
                val nodeId = route.id.toIntOrNull() ?: return false
                callWithAuth { authorization ->
                    apiService.updateRouteNode(
                        authorization = authorization,
                        nodeId = nodeId,
                        body = RouteNodeUpdateRequest(
                            nodeName = route.name,
                            nodeType = route.commuteType.apiValue,
                            estimatedMinutes = route.durationMinutes,
                            nodeOrder = index + 1,
                        ),
                    )
                }
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "moveRouteNode failed", error)
        }.getOrDefault(false)
    }

    suspend fun startCommute(): Boolean {
        return runCatching {
            callWithAuth { authorization ->
                apiService.startCommute(
                    authorization = authorization,
                    body = CommuteStartRequest(startSource = "mobile_app"),
                )
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "startCommute failed", error)
        }.getOrDefault(false)
    }

    suspend fun markNodeCompleted(): Boolean {
        return runCatching {
            val today = callWithAuth { authorization -> apiService.getTodayCommute(authorization) }.data
                ?: return false
            val routeNodeId = today.currentNode?.routeNodeId
                ?: today.nextNode?.routeNodeId
                ?: today.nodes.firstOrNull { it.completedTime == null }?.routeNodeId
                ?: return false

            callWithAuth { authorization ->
                apiService.completeCurrentNode(
                    authorization = authorization,
                    commuteId = today.id,
                    body = CommuteNodeCompletionRequest(
                        routeNodeId = routeNodeId,
                        completedAt = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        completedBy = "manual",
                    ),
                )
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "markNodeCompleted failed", error)
        }.getOrDefault(false)
    }

    fun setReminderState() {
        updateState(
            state = CommuteState.REMINDING,
            countdownMinutes = _uiState.value.countdownMinutes,
        )
    }

    suspend fun reportException(type: String, note: String, reportedAt: String): Boolean {
        require(type.isNotBlank()) { "exception type must not be blank" }
        require(note.isNotBlank()) { "exception note must not be blank" }

        return runCatching {
            val today = callWithAuth { authorization -> apiService.getTodayCommute(authorization) }.data
                ?: callWithAuth { authorization ->
                    apiService.startCommute(
                        authorization = authorization,
                        body = CommuteStartRequest(startSource = "manual_exception"),
                    )
                }.data
                ?: return false

            if (_uiState.value.state != CommuteState.EXCEPTION) {
                lastNormalState = _uiState.value.state
            }

            callWithAuth { authorization ->
                apiService.markAbnormal(
                    authorization = authorization,
                    commuteId = today.id,
                    body = CommuteAbnormalRequest(
                        isAbnormalSample = true,
                        reason = "$type $note",
                        excludeFromLearning = false,
                    ),
                )
            }
            val refreshed = refreshFromRemote()
            if (refreshed && _uiState.value.activeException == null) {
                val manualExceptionState = _uiState.value.copy(
                    state = CommuteState.EXCEPTION,
                    weekExceptionCount = _uiState.value.weekExceptionCount + 1,
                    exceptionPendingCount = 1,
                    activeException = ExceptionUiModel(type = type, note = note, reportedAt = reportedAt),
                )
                _uiState.value = manualExceptionState
                persist(manualExceptionState)
            }
            refreshed
        }.onFailure { error ->
            Log.e(TAG, "reportException failed", error)
        }.getOrDefault(false)
    }

    suspend fun resolveException(): Boolean {
        return runCatching {
            val today = callWithAuth { authorization -> apiService.getTodayCommute(authorization) }.data
                ?: return false
            callWithAuth { authorization ->
                apiService.markAbnormal(
                    authorization = authorization,
                    commuteId = today.id,
                    body = CommuteAbnormalRequest(
                        isAbnormalSample = false,
                        reason = null,
                        excludeFromLearning = false,
                    ),
                )
            }
            val refreshed = refreshFromRemote()
            if (refreshed && _uiState.value.state == CommuteState.EXCEPTION) {
                updateState(
                    state = CommuteStateMachine.resolveException(lastNormalState),
                    countdownMinutes = _uiState.value.countdownMinutes,
                    clearException = true,
                )
            }
            refreshed
        }.onFailure { error ->
            Log.e(TAG, "resolveException failed", error)
        }.getOrDefault(false)
    }

    suspend fun endCommute(): Boolean {
        return runCatching {
            var today = callWithAuth { authorization -> apiService.getTodayCommute(authorization) }.data
                ?: return false

            var guard = 0
            while (today.status == "active" && guard < MAX_COMPLETE_NODE_LOOP) {
                guard += 1
                val nextRouteNodeId = today.currentNode?.routeNodeId
                    ?: today.nextNode?.routeNodeId
                    ?: today.nodes.firstOrNull { it.completedTime == null }?.routeNodeId
                    ?: break

                today = callWithAuth { authorization ->
                    apiService.completeCurrentNode(
                        authorization = authorization,
                        commuteId = today.id,
                        body = CommuteNodeCompletionRequest(
                            routeNodeId = nextRouteNodeId,
                            completedAt = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                            completedBy = "manual",
                        ),
                    )
                }.data ?: break
            }
            refreshFromRemote()
        }.onFailure { error ->
            Log.e(TAG, "endCommute failed", error)
        }.getOrDefault(false)
    }

    private suspend fun <T> callWithAuth(
        request: suspend (authorization: String) -> ApiEnvelope<T>,
    ): ApiEnvelope<T> {
        val token = ensureAccessToken(forceRefresh = false)
        return try {
            request("Bearer $token").also(::ensureEnvelopeSuccess)
        } catch (httpException: HttpException) {
            if (httpException.code() != 401) {
                throw httpException
            }
            clearAccessToken()
            val refreshedToken = ensureAccessToken(forceRefresh = true)
            request("Bearer $refreshedToken").also(::ensureEnvelopeSuccess)
        }
    }

    private fun <T> ensureEnvelopeSuccess(response: ApiEnvelope<T>) {
        if (response.code != 0) {
            throw IllegalStateException("backend business error: ${response.message}")
        }
    }

    private suspend fun ensureAccessToken(forceRefresh: Boolean): String {
        if (!forceRefresh) {
            accessToken?.let { return it }
        }

        val username = authPreferences.getString(KEY_USERNAME, null)
            ?: throw IllegalStateException("not authenticated")
        val password = authPreferences.getString(KEY_PASSWORD, null)
            ?: throw IllegalStateException("not authenticated")

        val loginResponse = apiService.login(AuthLoginRequest(username = username, password = password))

        ensureEnvelopeSuccess(loginResponse)
        val token = loginResponse.data?.accessToken
            ?: throw IllegalStateException("missing access token in login response")

        accessToken = token
        authPreferences.edit().putString(KEY_ACCESS_TOKEN, token).apply()
        return token
    }

    private fun clearAccessToken() {
        accessToken = null
        authPreferences.edit().remove(KEY_ACCESS_TOKEN).apply()
    }

    private fun applyRemoteState(
        routes: List<RouteNodeDto>,
        today: CommuteDetailDto?,
        onDutyTime: String?,
        suppressProcessState: Boolean,
    ) {
        val routeGeoMap = snapshotStore.readRouteGeoMap()
        val normalizedRoutes = routes
            .filter { it.isEnabled }
            .sortedBy { it.nodeOrder }
            .map { node ->
                val geo = routeGeoMap[node.id.toString()]
                RouteUiModel(
                    id = node.id.toString(),
                    name = node.nodeName,
                    durationMinutes = node.estimatedMinutes.coerceAtLeast(1),
                    commuteType = CommuteType.fromApiValue(node.nodeType),
                    isDefault = false,
                    locationLabel = geo?.locationLabel.orEmpty(),
                    latitude = geo?.latitude,
                    longitude = geo?.longitude,
                )
            }

        val defaultRouteId = selectedRouteId
            ?.takeIf { routeId -> normalizedRoutes.any { route -> route.id == routeId } }
            ?: normalizedRoutes.firstOrNull()?.id

        selectedRouteId = defaultRouteId
        if (defaultRouteId != null) {
            authPreferences.edit().putString(KEY_SELECTED_ROUTE_ID, defaultRouteId).apply()
        }

        val routedUiModels = normalizedRoutes.map { route ->
            route.copy(isDefault = route.id == defaultRouteId)
        }
        val activeProfile = mergeActiveProfileFromRemote(routedUiModels)
        val activeWaypoints = activeProfile.waypoints

        val serverState = mapState(today)
        val remoteState = if (suppressProcessState && isProcessState(serverState)) {
            CommuteState.PENDING
        } else {
            serverState
        }

        if (remoteState != CommuteState.EXCEPTION) {
            lastNormalState = remoteState
        }

        val activeException = today
            ?.takeIf { detail -> detail.isAbnormalSample || detail.status == "abnormal" }
            ?.let { detail ->
                ExceptionUiModel(
                    type = "通勤异常",
                    note = detail.abnormalReason ?: "后端标记为异常样本",
                    reportedAt = extractClock(detail.finishedAt ?: detail.startedAt) ?: "--:--",
                )
            }

        val weekExceptionCount = if (activeException != null && _uiState.value.activeException == null) {
            _uiState.value.weekExceptionCount + 1
        } else {
            _uiState.value.weekExceptionCount
        }

        val selectedRouteName = activeProfile.name.ifBlank { "未配置路线" }

        val countdownMinutes = today?.etaMinutes ?: _uiState.value.countdownMinutes
        val normalizedOnDutyTime = normalizeOnDutyTime(snapshotStore.readOnDutyTimeOverride())
            ?: normalizeOnDutyTime(onDutyTime)
            ?: _uiState.value.onDutyTime

        val updated = _uiState.value.copy(
            dateLabel = formatDateLabel(today?.commuteDate),
            isWorkday = true,
            onDutyTime = normalizedOnDutyTime,
            selectedRouteName = selectedRouteName,
            suggestedDepartTime = suggestDepartTime(normalizedOnDutyTime, countdownMinutes),
            countdownMinutes = countdownMinutes,
            state = remoteState,
            weekExceptionCount = weekExceptionCount,
            exceptionPendingCount = if (activeException == null) 0 else 1,
            activeException = activeException,
            nodes = when {
                today != null && today.nodes.isNotEmpty() && !suppressProcessState -> mapNodes(today)
                else -> nodesForState(remoteState, activeWaypoints)
            },
            routes = activeWaypoints,
            routeProfiles = routeProfilesUi(),
            activeRouteProfileId = activeRouteProfileId,
        )

        _uiState.value = updated
        persist(updated)
    }

    private fun mapState(today: CommuteDetailDto?): CommuteState {
        if (today == null) {
            return CommuteState.PENDING
        }
        if (today.isAbnormalSample || today.status == "abnormal") {
            return CommuteState.EXCEPTION
        }

        return when (today.status) {
            "pending" -> CommuteState.PENDING
            "completed" -> CommuteState.DONE
            "cancelled" -> CommuteState.EXCEPTION
            "active" -> {
                val total = today.nodes.size
                val done = today.nodes.count { node -> node.completedTime != null }
                when {
                    total == 0 -> CommuteState.COMMUTING
                    done >= total -> CommuteState.DONE
                    total - done <= 1 -> CommuteState.CHECKIN_READY
                    total - done <= 2 -> CommuteState.ARRIVING
                    else -> CommuteState.COMMUTING
                }
            }

            else -> CommuteState.PENDING
        }
    }

    private fun isProcessState(state: CommuteState): Boolean {
        return state == CommuteState.COMMUTING ||
            state == CommuteState.ARRIVING ||
            state == CommuteState.CHECKIN_READY ||
            state == CommuteState.EXCEPTION
    }

    private fun mapNodes(today: CommuteDetailDto): List<CommuteNodeUi> {
        val sortedNodes = today.nodes.sortedBy { node -> node.nodeOrder }
        val currentNodeId = today.currentNode?.id
        val mapped = sortedNodes.map { node ->
            val status = when {
                node.completedTime != null -> NodeStatus.DONE
                currentNodeId != null && node.id == currentNodeId -> NodeStatus.CURRENT
                else -> NodeStatus.PENDING
            }
            CommuteNodeUi(
                title = node.nodeName,
                planTime = extractClock(node.plannedTime) ?: "--:--",
                description = node.nodeType ?: "通勤节点",
                status = status,
            )
        }.toMutableList()

        if (today.status == "active" && mapped.none { item -> item.status == NodeStatus.CURRENT }) {
            val firstPending = mapped.indexOfFirst { item -> item.status == NodeStatus.PENDING }
            if (firstPending >= 0) {
                mapped[firstPending] = mapped[firstPending].copy(status = NodeStatus.CURRENT)
            }
        }
        return mapped
    }

    private fun updateState(
        state: CommuteState,
        countdownMinutes: Int,
        clearException: Boolean = false,
    ) {
        if (state != CommuteState.EXCEPTION) {
            lastNormalState = state
        }
        val routes = _uiState.value.routes
        val newState = _uiState.value.copy(
            state = state,
            countdownMinutes = countdownMinutes,
            exceptionPendingCount = if (clearException) 0 else _uiState.value.exceptionPendingCount,
            activeException = if (clearException) null else _uiState.value.activeException,
            nodes = nodesForState(state, routes),
        )
        _uiState.value = newState
        persist(newState)
    }

    private fun persist(model: TodayCommuteUiModel) {
        snapshotStore.save(
            state = model.state,
            lastNormalState = lastNormalState,
            routeName = model.selectedRouteName,
            countdownMinutes = model.countdownMinutes,
            weekExceptionCount = model.weekExceptionCount,
            exceptionPendingCount = model.exceptionPendingCount,
            exceptionType = model.activeException?.type,
            exceptionNote = model.activeException?.note,
            exceptionReportedAt = model.activeException?.reportedAt,
        )
    }

    private fun defaultUiModel(): TodayCommuteUiModel {
        val initialState = CommuteState.PENDING
        return TodayCommuteUiModel(
            dateLabel = formatDateLabel(null),
            isWorkday = true,
            onDutyTime = "09:00",
            selectedRouteName = "未配置路线",
            suggestedDepartTime = "08:15",
            countdownMinutes = 25,
            state = initialState,
            weekExceptionCount = 0,
            exceptionPendingCount = 0,
            activeException = null,
            nodes = emptyList(),
            routes = emptyList(),
        )
    }

    private fun nodesForState(
        state: CommuteState,
        routes: List<RouteUiModel>,
    ): List<CommuteNodeUi> {
        if (routes.isEmpty()) {
            return emptyList()
        }

        val currentIndex = when (state) {
            CommuteState.PENDING -> 0
            CommuteState.REMINDING -> 0
            CommuteState.COMMUTING -> 1
            CommuteState.ARRIVING -> (routes.size - 2).coerceAtLeast(0)
            CommuteState.CHECKIN_READY -> (routes.size - 1).coerceAtLeast(0)
            CommuteState.DONE -> routes.size
            CommuteState.EXCEPTION -> 0
        }

        return routes.mapIndexed { index, route ->
            val status = when {
                index < currentIndex -> NodeStatus.DONE
                index == currentIndex && currentIndex < routes.size -> NodeStatus.CURRENT
                else -> NodeStatus.PENDING
            }
            CommuteNodeUi(
                title = route.name,
                planTime = "--:--",
                description = "${route.commuteType.label} · 预计 ${route.durationMinutes} 分钟",
                status = status,
            )
        }
    }

    private fun formatDateLabel(commuteDate: String?): String {
        val date = if (commuteDate.isNullOrBlank()) {
            LocalDate.now()
        } else {
            runCatching { LocalDate.parse(commuteDate) }.getOrDefault(LocalDate.now())
        }
        val formatter = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
        return formatter.format(date)
    }

    private fun normalizeOnDutyTime(raw: String?): String? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return if (raw.length >= 5) {
            raw.substring(0, 5)
        } else {
            raw
        }
    }

    private fun suggestDepartTime(onDutyTime: String, countdownMinutes: Int): String {
        val normalized = if (onDutyTime.length == 5) "$onDutyTime:00" else onDutyTime
        return runCatching {
            val duty = LocalTime.parse(normalized)
            duty.minusMinutes(countdownMinutes.toLong()).format(TIME_HH_MM)
        }.getOrElse {
            _uiState.value.suggestedDepartTime
        }
    }

    private fun extractClock(raw: String?): String? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return runCatching {
            OffsetDateTime.parse(raw).toLocalTime().format(TIME_HH_MM)
        }.recoverCatching {
            LocalDateTime.parse(raw).toLocalTime().format(TIME_HH_MM)
        }.recoverCatching {
            LocalTime.parse(raw).format(TIME_HH_MM)
        }.getOrNull()
    }

    private fun ensureRouteProfileInitialized() {
        if (routeProfiles.isEmpty()) {
            routeProfiles = mutableListOf(
                RouteProfileLocal(
                    id = "profile_default",
                    name = "默认路线",
                    waypoints = emptyList(),
                ),
            )
        }
        if (activeRouteProfileId == null || routeProfiles.none { profile -> profile.id == activeRouteProfileId }) {
            activeRouteProfileId = routeProfiles.firstOrNull()?.id
        }
        persistRouteProfiles()
    }

    private fun activeProfile(): RouteProfileLocal? {
        return routeProfiles.firstOrNull { profile -> profile.id == activeRouteProfileId }
            ?: routeProfiles.firstOrNull()
    }

    private fun replaceActiveProfile(profile: RouteProfileLocal) {
        val activeId = activeRouteProfileId ?: return
        val index = routeProfiles.indexOfFirst { item -> item.id == activeId }
        if (index >= 0) {
            routeProfiles[index] = profile
        }
    }

    private fun routeProfilesUi(): List<RouteProfileUiModel> {
        return routeProfiles.map { profile ->
            RouteProfileUiModel(
                id = profile.id,
                name = profile.name,
                isActive = profile.id == activeRouteProfileId,
                waypointCount = profile.waypoints.size,
                totalDurationMinutes = profile.waypoints.sumOf { waypoint -> waypoint.durationMinutes },
            )
        }
    }

    private fun pushRouteProfilesToUi() {
        val active = activeProfile()
        val updated = _uiState.value.copy(
            selectedRouteName = active?.name ?: _uiState.value.selectedRouteName,
            routes = active?.waypoints ?: emptyList(),
            routeProfiles = routeProfilesUi(),
            activeRouteProfileId = activeRouteProfileId,
        )
        _uiState.value = updated
        persist(updated)
    }

    private fun mergeActiveProfileFromRemote(remoteRoutes: List<RouteUiModel>): RouteProfileLocal {
        ensureRouteProfileInitialized()
        val active = activeProfile() ?: RouteProfileLocal(
            id = "profile_default",
            name = "默认路线",
            waypoints = emptyList(),
        )

        val mergedWaypoints = remoteRoutes.mapIndexed { index, route ->
            val previous = active.waypoints.getOrNull(index)
            val locationLabel = route.locationLabel.ifBlank { previous?.locationLabel.orEmpty() }
            val latitude = route.latitude ?: previous?.latitude
            val longitude = route.longitude ?: previous?.longitude
            route.copy(
                locationLabel = locationLabel,
                latitude = latitude,
                longitude = longitude,
            )
        }

        val updatedActive = active.copy(waypoints = mergedWaypoints)
        replaceActiveProfile(updatedActive)
        mergedWaypoints.forEach { waypoint ->
            snapshotStore.saveRouteGeo(
                routeId = waypoint.id,
                locationLabel = waypoint.locationLabel,
                latitude = waypoint.latitude,
                longitude = waypoint.longitude,
            )
        }
        persistRouteProfiles()
        return updatedActive
    }

    private suspend fun syncBackendToProfile(profile: RouteProfileLocal) {
        val currentNodes = callWithAuth { authorization ->
            apiService.listRouteNodes(authorization = authorization, enabled = true)
        }.data.orEmpty()

        currentNodes.forEach { node ->
            callWithAuth { authorization ->
                apiService.deleteRouteNode(
                    authorization = authorization,
                    nodeId = node.id,
                )
            }
        }

        profile.waypoints.forEachIndexed { index, waypoint ->
            callWithAuth { authorization ->
                apiService.createRouteNode(
                    authorization = authorization,
                    body = RouteNodeCreateRequest(
                        nodeName = waypoint.name,
                        nodeType = waypoint.commuteType.apiValue,
                        nodeOrder = index + 1,
                        estimatedMinutes = waypoint.durationMinutes,
                    ),
                )
            }
        }

        selectedRouteId = null
        authPreferences.edit().remove(KEY_SELECTED_ROUTE_ID).apply()
    }

    private fun persistRouteProfiles() {
        val array = JSONArray()
        routeProfiles.forEach { profile ->
            val profileJson = JSONObject()
            profileJson.put("id", profile.id)
            profileJson.put("name", profile.name)
            val waypointsJson = JSONArray()
            profile.waypoints.forEach { waypoint ->
                val waypointJson = JSONObject()
                waypointJson.put("id", waypoint.id)
                waypointJson.put("name", waypoint.name)
                waypointJson.put("duration", waypoint.durationMinutes)
                waypointJson.put("type", waypoint.commuteType.apiValue)
                waypointJson.put("locationLabel", waypoint.locationLabel)
                if (waypoint.latitude != null) {
                    waypointJson.put("latitude", waypoint.latitude)
                }
                if (waypoint.longitude != null) {
                    waypointJson.put("longitude", waypoint.longitude)
                }
                waypointsJson.put(waypointJson)
            }
            profileJson.put("waypoints", waypointsJson)
            array.put(profileJson)
        }

        authPreferences.edit()
            .putString(KEY_ROUTE_PROFILES_JSON, array.toString())
            .putString(KEY_ACTIVE_ROUTE_PROFILE_ID, activeRouteProfileId)
            .apply()
    }

    private fun loadRouteProfiles(): List<RouteProfileLocal> {
        val raw = authPreferences.getString(KEY_ROUTE_PROFILES_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val profileJson = array.optJSONObject(i) ?: continue
                    val id = profileJson.optString("id").ifBlank { "profile_${i + 1}" }
                    val name = profileJson.optString("name").ifBlank { "路线 ${i + 1}" }
                    val waypointsArray = profileJson.optJSONArray("waypoints") ?: JSONArray()
                    val waypoints = buildList {
                        for (j in 0 until waypointsArray.length()) {
                            val waypointJson = waypointsArray.optJSONObject(j) ?: continue
                            add(
                                RouteUiModel(
                                    id = waypointJson.optString("id").ifBlank { "local_${j + 1}" },
                                    name = waypointJson.optString("name", "途经点 ${j + 1}"),
                                    durationMinutes = waypointJson.optInt("duration", 10).coerceAtLeast(1),
                                    commuteType = CommuteType.fromApiValue(waypointJson.optString("type")),
                                    isDefault = j == 0,
                                    locationLabel = waypointJson.optString("locationLabel", ""),
                                    latitude = if (waypointJson.has("latitude")) waypointJson.optDouble("latitude") else null,
                                    longitude = if (waypointJson.has("longitude")) waypointJson.optDouble("longitude") else null,
                                ),
                            )
                        }
                    }
                    add(RouteProfileLocal(id = id, name = name, waypoints = waypoints))
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        private const val TAG = "CommuteRepository"
        private const val PREF_API_AUTH = "commute_api_auth"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_SELECTED_ROUTE_ID = "selected_route_id"
        private const val KEY_ACTIVE_ROUTE_PROFILE_ID = "active_route_profile_id"
        private const val KEY_ROUTE_PROFILES_JSON = "route_profiles_json"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val MAX_COMPLETE_NODE_LOOP = 20
        private val TIME_HH_MM = DateTimeFormatter.ofPattern("HH:mm")
    }
}
