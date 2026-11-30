package com.example.sortmate.location

import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.domain.GeofenceCircle

/** Per-process registration state. The coordinator serializes these operations. */
internal class LocalGeofences(
    removedAreas: Set<GeofenceArea> = emptySet(),
    private val install: suspend (GeofenceArea, GeofenceCircle?) -> Result<Unit>,
) {
    private val applied = mutableMapOf<GeofenceArea, GeofenceCircle?>()
    private val removed = removedAreas.toMutableSet()

    suspend fun apply(area: GeofenceArea, circle: GeofenceCircle?, force: Boolean = false): Result<Unit> {
        val desired = circle.takeUnless { area in removed }
        if (!force && area in applied && applied[area] == desired) {
            return Result.success(Unit)
        }
        return install(area, desired)
            .onSuccess { applied[area] = desired }
            .onFailure { applied.remove(area) }
    }

    suspend fun remove(area: GeofenceArea): Result<Unit> {
        removed.add(area)
        return apply(area, null, force = true)
    }

    suspend fun refresh(area: GeofenceArea, circle: GeofenceCircle): Result<Unit> {
        removed.remove(area)
        return apply(area, circle, force = true)
    }

    fun activeCircles(): Map<GeofenceArea, GeofenceCircle> =
        applied.mapNotNull { (area, circle) -> circle?.let { area to it } }.toMap()

    fun acceptsTransitions(area: GeofenceArea): Boolean = area !in removed
}
