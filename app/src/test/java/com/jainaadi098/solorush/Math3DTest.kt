package com.jainaadi098.solorush

import com.jainaadi098.solorush.core.DroneBasis
import com.jainaadi098.solorush.core.DroneBounds
import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.core.Quat
import com.jainaadi098.solorush.core.RayObbIntersection
import com.jainaadi098.solorush.core.Vec3
import com.jainaadi098.solorush.game.DroneBehavior
import com.jainaadi098.solorush.game.TargetManager
import com.jainaadi098.solorush.game.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Math3DTest {

    private val width = 1920f
    private val height = 1080f

    @Test
    fun forwardTargetProjectsToExactCenterAtIdentity() {
        val forward = Vec3.fromRoomSpawn(distanceM = 5f, yawDeg = 0f, heightM = 0f)
        val p = Projection3D.projectPosition(forward, Quat.IDENTITY, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.isOnScreen)
        assertEquals(width * 0.5f, p.screenX, 0.5f)
        assertEquals(height * 0.5f, p.screenY, 0.5f)
    }

    @Test
    fun panningRightShiftsTargetLeftOnScreen() {
        val forward = Vec3.fromRoomSpawn(distanceM = 5f, yawDeg = 0f, heightM = 0f)
        val qRel = Quat.fromAxisAngleDeg(0f, 1f, 0f, -20f)
        val p = Projection3D.projectPosition(forward, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.screenX < width * 0.5f)
    }

    @Test
    fun tiltingUpShiftsTargetDownOnScreen() {
        val forward = Vec3.fromRoomSpawn(distanceM = 5f, yawDeg = 0f, heightM = 0f)
        val qRel = Quat.fromAxisAngleDeg(1f, 0f, 0f, 15f)
        val p = Projection3D.projectPosition(forward, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.screenY > height * 0.5f)
    }

    @Test
    fun behindCameraTargetIsStrictlyCulled() {
        val behind = Vec3(0f, 0f, 5f)
        val p = Projection3D.projectPosition(behind, Quat.IDENTITY, width, height)
        assertFalse(p.isInFront)
        assertFalse(p.isOnScreen)
    }

    @Test
    fun lyingDownOriginRecenterStillProjectsTargetAtCenter() {
        val origin = Quat.fromAxisAngleDeg(1f, 0f, 0f, 90f)
        val current = Quat.fromAxisAngleDeg(1f, 0f, 0f, 90f)
        val qRel = (origin.inverse() * current).normalized()
        val drone = Vec3.fromRoomSpawn(distanceM = 4f, yawDeg = 0f, heightM = 0f)

        val p = Projection3D.projectPosition(drone, qRel, width, height)
        assertTrue(p.isInFront)
        assertTrue(p.isOnScreen)
        assertEquals(width * 0.5f, p.screenX, 0.5f)
        assertEquals(height * 0.5f, p.screenY, 0.5f)
    }

    @Test
    fun targetBehindToTheRightRoutesIndicatorRight() {
        val drone = Vec3.fromRoomSpawn(distanceM = 7f, yawDeg = 120f, heightM = 0f)
        val p = Projection3D.projectPosition(drone, Quat.IDENTITY, width, height)
        assertFalse(p.isInFront)
        assertFalse(p.isOnScreen)
        assertTrue(kotlin.math.abs(p.offscreenAngleRad) < 0.2f)
    }

    @Test
    fun roomSpawnClampsVerticalHeightToTwoMeterRange() {
        val high = Vec3.fromRoomSpawn(distanceM = 8f, yawDeg = 0f, heightM = 3.5f)
        val low = Vec3.fromRoomSpawn(distanceM = 4f, yawDeg = 0f, heightM = -2.8f)
        assertEquals(DroneBounds.VERTICAL_MAX_M, high.y, 1e-4f)
        assertEquals(DroneBounds.VERTICAL_MIN_M, low.y, 1e-4f)
        assertEquals(-8f, high.z, 1e-4f)
        assertEquals(-4f, low.z, 1e-4f)
    }

    @Test
    fun distanceScalingHalvesApparentWidthFromFourToEightMeters() {
        val near = Projection3D.projectPosition(Vec3(0f, 0f, -4f), Quat.IDENTITY, width, height)
        val far = Projection3D.projectPosition(Vec3(0f, 0f, -8f), Quat.IDENTITY, width, height)
        assertEquals(near.projectedHalfWidthPx * 0.5f, far.projectedHalfWidthPx, 0.5f)
    }

    @Test
    fun droneBasisPointsPlusZNoseTowardPlayer() {
        val pos = Vec3(3f, 0.5f, -4f)
        val basis = DroneBasis.buildFacingPlayer(pos, Vec3.UP)
        val expectedDirToPlayer = (-pos).normalized()
        assertEquals(expectedDirToPlayer.x, basis.forward.x, 1e-4f)
        assertEquals(expectedDirToPlayer.y, basis.forward.y, 1e-4f)
        assertEquals(expectedDirToPlayer.z, basis.forward.z, 1e-4f)
        assertEquals(0f, basis.right.dot(basis.up), 1e-4f)
        assertEquals(0f, basis.right.dot(basis.forward), 1e-4f)
        assertEquals(0f, basis.up.dot(basis.forward), 1e-4f)
    }

    @Test
    fun obbHitboxMatchesExactDroneDimensions() {
        val centerDrone = DroneBasis.buildFacingPlayer(Vec3(0f, 0f, -5f), Vec3.UP)
        val hitCenter = RayObbIntersection.intersectCenterRay(centerDrone)
        assertNotNull(hitCenter)
        assertTrue(hitCenter!!.isCrit)
        assertEquals(5f - DroneBounds.HALF_Z, hitCenter.distanceM, 1e-3f)

        // Just inside ±0.500m wingspan -> hit (non-crit wing shot)
        val wingEdgeHit = DroneBasis.buildFacingPlayer(Vec3(0.48f, 0f, -5f), Vec3.UP)
        val hitWing = RayObbIntersection.intersectCenterRay(wingEdgeHit)
        assertNotNull(hitWing)
        assertFalse(hitWing!!.isCrit)

        // Just outside ±0.500m wingspan -> miss
        val wingMiss = DroneBasis.buildFacingPlayer(Vec3(0.55f, 0f, -5f), Vec3.UP)
        assertNull(RayObbIntersection.intersectCenterRay(wingMiss))

        // Just inside ±0.103m vertical height -> hit
        val heightHit = DroneBasis.buildFacingPlayer(Vec3(0f, 0.09f, -5f), Vec3.UP)
        assertNotNull(RayObbIntersection.intersectCenterRay(heightHit))

        // Just outside ±0.103m vertical height -> miss
        val heightMiss = DroneBasis.buildFacingPlayer(Vec3(0f, 0.14f, -5f), Vec3.UP)
        assertNull(RayObbIntersection.intersectCenterRay(heightMiss))

        // Behind camera -> never hit
        val behind = DroneBasis.buildFacingPlayer(Vec3(0f, 0f, 5f), Vec3.UP)
        assertNull(RayObbIntersection.intersectCenterRay(behind))
    }

    @Test
    fun bankedDroneBasisStillPointsPlusZNoseTowardPlayer() {
        val pos = Vec3(2.5f, 0.3f, -5.0f)
        val basis = DroneBasis.buildFacingPlayer(pos, Vec3.UP, bankDeg = 12f)
        val expectedDir = (-pos).normalized()
        assertEquals(expectedDir.x, basis.forward.x, 1e-4f)
        assertEquals(expectedDir.y, basis.forward.y, 1e-4f)
        assertEquals(expectedDir.z, basis.forward.z, 1e-4f)
        assertEquals(0f, basis.right.dot(basis.up), 1e-4f)
        assertEquals(0f, basis.right.dot(basis.forward), 1e-4f)
        assertEquals(0f, basis.up.dot(basis.forward), 1e-4f)
    }

    @Test
    fun targetManagerMovesDronesSmoothlyInsideRoomBounds() {
        val tm = TargetManager()
        tm.spawnWave(1)
        assertTrue(tm.activeCount >= 3)

        // Simulate 4 seconds of movement & combat ticks at 60 FPS
        repeat(240) {
            tm.tick(1f / 60f, wave = 1)
            val projected = tm.projectAll(Quat.IDENTITY, width, height, 2.5f, WeaponType.PISTOL)
            for (item in projected) {
                val y = item.enemy.originPos.y
                assertTrue("Drone Y out of 2m vertical bounds: $y", y in DroneBounds.VERTICAL_MIN_M..DroneBounds.VERTICAL_MAX_M)
                val r = item.enemy.currentRadiusM
                assertTrue("Drone radius out of room bounds: $r", r in TargetManager.MIN_SWOOP_RADIUS_M..TargetManager.MAX_ROOM_RADIUS_M)
                assertTrue("Drone yaw out of bounds: ${item.enemy.yawDeg}", kotlin.math.abs(item.enemy.yawDeg) <= TargetManager.MAX_ROOM_YAW_DEG + 0.1f)
            }
        }
    }

    @Test
    fun waveOneSpawnsAllThreeDroneBehaviors() {
        val tm = TargetManager()
        tm.spawnWave(1)
        val behaviors = tm.projectAll(Quat.IDENTITY, width, height, 2.5f, WeaponType.PISTOL)
            .map { it.enemy.behavior }
            .toSet()
        assertTrue(behaviors.contains(DroneBehavior.HOVER_BURST))
        assertTrue(behaviors.contains(DroneBehavior.STRAFE))
        assertTrue(behaviors.contains(DroneBehavior.CLOSE_IN_SWOOP))
    }
}
