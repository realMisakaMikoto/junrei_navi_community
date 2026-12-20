package cn.anitabi.navigator.core.routing

import cn.anitabi.navigator.core.model.CoordinateSystem
import cn.anitabi.navigator.core.model.GeoPoint
import cn.anitabi.navigator.core.model.MapProvider
import cn.anitabi.navigator.core.model.RouteObjective
import cn.anitabi.navigator.core.model.TransitRoutingPreference
import cn.anitabi.navigator.core.model.TransitTravelMode
import cn.anitabi.navigator.core.model.TravelMode
import cn.anitabi.navigator.data.network.backend.BackendMatrixElement
import cn.anitabi.navigator.data.network.backend.BackendMatrixResponse
import cn.anitabi.navigator.data.network.backend.BackendRouteLeg
import cn.anitabi.navigator.data.network.backend.BackendRouteResponse
import cn.anitabi.navigator.data.network.backend.BackendRouteStep
import cn.anitabi.navigator.data.network.backend.BackendTransitDetails
import cn.anitabi.navigator.data.network.backend.RoutesApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Gives out prepared answers in order. They are written as the official server's JSON, to share its tests. */
internal class ScriptedRoutesApi : RoutesApi {
    data class AskedRoute(
        val departureTime: String?,
        val arrivalTime: String?,
        val routingPreference: TransitRoutingPreference,
        val travelModes: Set<TransitTravelMode>,
        val provider: MapProvider,
        val walkFallbackProvider: MapProvider?,
    )

    private val answers = ArrayDeque<JsonObject>()
    val routes = mutableListOf<AskedRoute>()

    fun enqueue(json: String) {
        answers += Json.parseToJsonElement(json).jsonObject
    }

    override suspend fun matrix(
        mode: TravelMode,
        coordinates: List<GeoPoint>,
        objective: RouteObjective,
        departureTime: String?,
        expectedProvider: MapProvider,
        expectedCoordinateSystem: CoordinateSystem,
    ): BackendMatrixResponse {
        val answer = answers.removeFirst()
        return BackendMatrixResponse(
            elements = answer.objects("elements").map { element ->
                BackendMatrixElement(
                    originIndex = element.getValue("originIndex").jsonPrimitive.int,
                    destinationIndex = element.getValue("destinationIndex").jsonPrimitive.int,
                    status = requireNotNull(element.text("status")),
                    distanceMeters = element["distanceMeters"]?.jsonPrimitive?.doubleOrNull,
                    durationSeconds = element["durationSeconds"]?.jsonPrimitive?.doubleOrNull,
                )
            },
            provider = answer.provider(),
            coordinateSystem = CoordinateSystem.WGS84,
            regionDataVersion = requireNotNull(answer.text("regionDataVersion")),
        )
    }

    override suspend fun route(
        mode: TravelMode,
        locations: List<GeoPoint>,
        departureTime: String?,
        arrivalTime: String?,
        transitRoutingPreference: TransitRoutingPreference,
        transitTravelModes: Set<TransitTravelMode>,
        expectedProvider: MapProvider,
        expectedCoordinateSystem: CoordinateSystem,
        walkFallbackProvider: MapProvider?,
    ): BackendRouteResponse {
        routes += AskedRoute(
            departureTime, arrivalTime, transitRoutingPreference, transitTravelModes, expectedProvider, walkFallbackProvider,
        )
        val answer = answers.removeFirst()
        return BackendRouteResponse(
            distanceMeters = answer.number("distanceMeters"),
            durationSeconds = answer.number("durationSeconds"),
            encodedPolyline = answer.text("encodedPolyline"),
            legs = answer.objects("legs").map { it.leg() },
            provider = answer.provider(),
            coordinateSystem = CoordinateSystem.WGS84,
            regionDataVersion = requireNotNull(answer.text("regionDataVersion")),
            walkFallback = answer.text("servedMode") == "WALK",
        )
    }

    private fun JsonObject.leg() = BackendRouteLeg(
        distanceMeters = number("distanceMeters"),
        durationSeconds = number("durationSeconds"),
        encodedPolyline = text("encodedPolyline"),
        steps = objects("steps").map { it.step() },
    )

    private fun JsonObject.step() = BackendRouteStep(
        travelMode = requireNotNull(text("travelMode")),
        distanceMeters = number("distanceMeters"),
        durationSeconds = number("durationSeconds"),
        encodedPolyline = text("encodedPolyline"),
        instruction = text("instruction"),
        maneuver = text("maneuver"),
        transit = get("transit")?.jsonObject?.let { transit ->
            BackendTransitDetails(
                departureStop = transit.text("departureStop"),
                arrivalStop = transit.text("arrivalStop"),
                departureTime = transit.text("departureTime"),
                arrivalTime = transit.text("arrivalTime"),
                departureTimeZone = transit.text("departureTimeZone"),
                arrivalTimeZone = transit.text("arrivalTimeZone"),
                lineName = transit.text("lineName"),
                lineShortName = transit.text("lineShortName"),
                headsign = transit.text("headsign"),
                vehicleName = transit.text("vehicleName"),
                vehicleType = transit.text("vehicleType"),
                stopCount = transit["stopCount"]?.jsonPrimitive?.intOrNull,
            )
        },
    )

    private fun JsonObject.text(name: String): String? = get(name)?.jsonPrimitive?.contentOrNull
    private fun JsonObject.number(name: String): Double = getValue(name).jsonPrimitive.double
    private fun JsonObject.objects(name: String): List<JsonObject> = get(name)?.jsonArray.orEmpty().map { it.jsonObject }
    private fun JsonObject.provider(): MapProvider = MapProvider.valueOf(requireNotNull(text("provider")))
}
