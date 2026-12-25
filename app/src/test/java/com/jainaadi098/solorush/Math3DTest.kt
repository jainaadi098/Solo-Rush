package com.jainaadi098.solorush

import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.core.Quat
import com.jainaadi098.solorush.core.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Math3DTest {

    private val width = 1920f
    private val height = 1080f

    @Test
    fun forwardTargetProjectsToExactCenterAtIdentity() {
        val forward = Vec3.fromYawPitchDeg(0f, 0f)
        val p = Projection3D.project(forward, Quat.IDENTITY, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.isOnScreen)
        assertEquals(width * 0.5f, p.screenX, 0.5f)
        assertEquals(height * 0.5f, p.screenY, 0.5f)
    }

    @Test
    fun panningRightShiftsTargetLeftOnScreen() {
        val forward = Vec3.fromYawPitchDeg(0f, 0f)
        // Turning right around +Y is a negative angle
        val qRel = Quat.fromAxisAngleDeg(0f, 1f, 0f, -20f)
        val p = Projection3D.project(forward, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.screenX < width * 0.5f)
    }

    @Test
    fun tiltingUpShiftsTargetDownOnScreen() {
        val forward = Vec3.fromYawPitchDeg(0f, 0f)
        // Tilting rear camera up around +X is a positive angle
        val qRel = Quat.fromAxisAngleDeg(1f, 0f, 0f, 15f)
        val p = Projection3D.project(forward, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.screenY > height * 0.5f)
    }

    @Test
    fun behindCameraTargetIsStrictlyCulled() {
        val behind = Vec3(0f, 0f, 1f) // +Z is behind camera (-Z is forward)
        val p = Projection3D.project(behind, Quat.IDENTITY, width, height)
        assertFalse(p.isInFront)
        assertFalse(p.isOnScreen)
    }

    @Test
    fun lyingDownOriginRecenterStillProjectsTargetAtCenter() {
        // Player lying on back staring at ceiling (+90° pitch around +X)
        val origin = Quat.fromAxisAngleDeg(1f, 0f, 0f, 90f)
        val current = Quat.fromAxisAngleDeg(1f, 0f, 0f, 90f)
        val qRel = (origin.inverse() * current).normalized()
        val enemy = Vec3.fromYawPitchDeg(0f, 0f)

        val p = Projection3D.project(enemy, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.isOnScreen)
        assertEquals(width * 0.5f, p.screenX, 0.5f)
        assertEquals(height * 0.5f, p.screenY, 0.5f)
    }

    @Test
    fun targetBehindToTheRightRoutesIndicatorRight() {
        val enemy = Vec3.fromYawPitchDeg(120f, 0f)
        val p = Projection3D.project(enemy, Quat.IDENTITY, width, height)
        assertFalse(p.isInFront)
        assertFalse(p.isOnScreen)
        // Angle near 0 radians points straight right
        assertTrue(kotlin.math.abs(p.offscreenAngleRad) < 0.2f)
    }
}
