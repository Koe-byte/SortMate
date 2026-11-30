package com.example.sortmate.domain

import com.example.sortmate.domain.model.PresenceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PresenceResolverTest {

    @Test
    fun `entering home marks home`() {
        assertEquals(
            PresenceStatus.HOME,
            PresenceResolver.resolve(
                current = PresenceStatus.AWAY,
                entered = setOf(GeofenceArea.HOME),
            ),
        )
    }

    @Test
    fun `entering campus marks campus`() {
        assertEquals(
            PresenceStatus.CAMPUS,
            PresenceResolver.resolve(
                current = PresenceStatus.AWAY,
                entered = setOf(GeofenceArea.CAMPUS),
            ),
        )
    }

    @Test
    fun `leaving home while away marks away`() {
        assertEquals(
            PresenceStatus.AWAY,
            PresenceResolver.resolve(
                current = PresenceStatus.HOME,
                exited = setOf(GeofenceArea.HOME),
            ),
        )
    }

    @Test
    fun `leaving campus while on campus marks away`() {
        assertEquals(
            PresenceStatus.AWAY,
            PresenceResolver.resolve(
                current = PresenceStatus.CAMPUS,
                exited = setOf(GeofenceArea.CAMPUS),
            ),
        )
    }

    @Test
    fun `leaving campus keeps home when already home`() {
        assertEquals(
            PresenceStatus.HOME,
            PresenceResolver.resolve(
                current = PresenceStatus.HOME,
                exited = setOf(GeofenceArea.CAMPUS),
            ),
        )
    }

    @Test
    fun `leaving home keeps campus when already on campus`() {
        assertEquals(
            PresenceStatus.CAMPUS,
            PresenceResolver.resolve(
                current = PresenceStatus.CAMPUS,
                exited = setOf(GeofenceArea.HOME),
            ),
        )
    }

    @Test
    fun `entering both areas prefers home`() {
        assertEquals(
            PresenceStatus.HOME,
            PresenceResolver.resolve(
                current = PresenceStatus.AWAY,
                entered = setOf(GeofenceArea.HOME, GeofenceArea.CAMPUS),
            ),
        )
    }

    @Test
    fun `no transitions keeps current status`() {
        assertEquals(
            PresenceStatus.CAMPUS,
            PresenceResolver.resolve(current = PresenceStatus.CAMPUS),
        )
    }

    @Test
    fun `a fix inside home resolves home`() {
        assertEquals(
            PresenceStatus.HOME,
            PresenceResolver.resolveFromLocation(
                home = GeofenceCircle(14.5995, 120.9842, 100f),
                campus = GeofenceCircle(14.6500, 121.0500, 100f),
                latitude = 14.5996,
                longitude = 120.9843,
            ),
        )
    }

    @Test
    fun `a fix inside campus resolves campus`() {
        assertEquals(
            PresenceStatus.CAMPUS,
            PresenceResolver.resolveFromLocation(
                home = GeofenceCircle(14.5995, 120.9842, 100f),
                campus = GeofenceCircle(14.6500, 121.0500, 100f),
                latitude = 14.6500,
                longitude = 121.0500,
            ),
        )
    }

    @Test
    fun `overlapping circles prefer home`() {
        assertEquals(
            PresenceStatus.HOME,
            PresenceResolver.resolveFromLocation(
                home = GeofenceCircle(14.5995, 120.9842, 300f),
                campus = GeofenceCircle(14.6000, 120.9845, 300f),
                latitude = 14.5998,
                longitude = 120.9844,
            ),
        )
    }

    @Test
    fun `a fix outside both circles resolves away`() {
        assertEquals(
            PresenceStatus.AWAY,
            PresenceResolver.resolveFromLocation(
                home = GeofenceCircle(14.5995, 120.9842, 100f),
                campus = GeofenceCircle(14.6500, 121.0500, 100f),
                latitude = 14.7000,
                longitude = 121.1000,
            ),
        )
    }

    @Test
    fun `a fix just outside the radius resolves away`() {
        // One hundredth of a degree of latitude is about 1112 m.
        assertEquals(
            PresenceStatus.AWAY,
            PresenceResolver.resolveFromLocation(
                home = GeofenceCircle(14.5995, 120.9842, 100f),
                campus = null,
                latitude = 14.6100,
                longitude = 120.9842,
            ),
        )
    }

    @Test
    fun `distance between identical points is zero`() {
        assertEquals(0.0, distanceMeters(14.5995, 120.9842, 14.5995, 120.9842), 0.001)
    }

    @Test
    fun `distance uses metres`() {
        // Approximately 111.2 km per degree of latitude at this latitude.
        assertEquals(111_195.0, distanceMeters(14.0, 120.0, 15.0, 120.0), 500.0)
    }
}
