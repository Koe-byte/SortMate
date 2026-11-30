package com.example.sortmate.location

import com.example.sortmate.domain.GeofenceArea.CAMPUS
import com.example.sortmate.domain.GeofenceArea.HOME
import com.example.sortmate.domain.GeofenceCircle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LocalGeofencesTest {
    private val home = GeofenceCircle(1.0, 2.0, 100f)
    private val campus = GeofenceCircle(3.0, 4.0, 300f)

    @Test
    fun `removing then refreshing the same circle re-registers each area independently`() = runBlocking {
        val saved = mapOf(HOME to home, CAMPUS to campus)
        val device = mutableMapOf(HOME to home, CAMPUS to campus)
        val fences = LocalGeofences { area, circle ->
            if (circle == null) device.remove(area) else device[area] = circle
            Result.success(Unit)
        }
        for ((area, circle) in saved) {
            fences.apply(area, circle).getOrThrow()
            fences.remove(area).getOrThrow()
            fences.apply(area, circle).getOrThrow()
            assertEquals(saved - area, device)
            fences.refresh(area, circle).getOrThrow()
            assertEquals(saved, device)
        }
    }

    @Test
    fun `boot restore respects a previous local removal until the user sets it up again`() = runBlocking {
        val installed = mutableMapOf(CAMPUS to campus)
        val fences = LocalGeofences(setOf(CAMPUS)) { area, circle ->
            if (circle == null) installed.remove(area) else installed[area] = circle
            Result.success(Unit)
        }
        fences.apply(CAMPUS, campus, force = true).getOrThrow()
        fences.apply(HOME, home, force = true).getOrThrow()
        assertEquals(mapOf(HOME to home), installed)
        assertFalse(fences.acceptsTransitions(CAMPUS))

        val newCampus = campus.copy(latitude = 3.01)
        fences.refresh(CAMPUS, newCampus).getOrThrow()
        assertEquals(mapOf(HOME to home, CAMPUS to newCampus), installed)
    }

    @Test
    fun `a center arriving after startup is installed and a shared clear removes it`() = runBlocking {
        val operations = mutableListOf<GeofenceCircle?>()
        val fences = LocalGeofences { _, circle ->
            operations.add(circle)
            Result.success(Unit)
        }
        for (circle in listOf(null, campus, campus, null)) {
            fences.apply(CAMPUS, circle).getOrThrow()
        }
        assertEquals(listOf(null, campus, null), operations)
    }

    @Test
    fun `registration failure does not mark a circle as installed`() = runBlocking {
        var attempts = 0
        val fences = LocalGeofences { _, _ ->
            attempts++
            if (attempts == 1) Result.failure(IllegalStateException()) else Result.success(Unit)
        }
        assertFalse(fences.apply(CAMPUS, campus).isSuccess)
        fences.apply(CAMPUS, campus).getOrThrow()
        assertEquals(2, attempts)
    }
}
