package com.jainaadi098.solorush

import com.jainaadi098.solorush.game.PlayerState
import com.jainaadi098.solorush.game.TargetManager
import com.jainaadi098.solorush.game.WeaponConfig
import com.jainaadi098.solorush.game.WeaponType
import com.jainaadi098.solorush.core.PlayerProfileSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaponComboTest {

    @Test
    fun assaultRifleIsIncludedAndAutomatic() {
        assertTrue(WeaponConfig.allWeapons.contains(WeaponType.ASSAULT_RIFLE))
        val ar = WeaponType.ASSAULT_RIFLE
        assertTrue(ar.isFullAuto)
        assertEquals(24, ar.magSize)
        assertTrue(ar.damage in 16..30)
        assertTrue(ar.fireIntervalMs in 100L..180L)
        assertEquals("AR", ar.shortName)
    }

    @Test
    fun weaponCycleLoopsCleanlyThroughAllFourWeapons() {
        var current = WeaponType.PISTOL
        val visited = mutableListOf(current)
        repeat(WeaponType.entries.size) {
            current = WeaponConfig.nextWeapon(current)
            visited.add(current)
        }
        assertEquals(WeaponType.PISTOL, visited.last())
        assertEquals(WeaponType.entries.size, visited.dropLast(1).toSet().size)
    }

    @Test
    fun comboMultiplierScalesFairlyWithStreak() {
        assertEquals(1.0f, PlayerState.multiplierForCombo(0), 1e-4f)
        assertEquals(1.0f, PlayerState.multiplierForCombo(1), 1e-4f)
        assertEquals(1.5f, PlayerState.multiplierForCombo(2), 1e-4f)
        assertEquals(2.0f, PlayerState.multiplierForCombo(4), 1e-4f)
        assertEquals(2.5f, PlayerState.multiplierForCombo(6), 1e-4f)
        assertEquals(3.0f, PlayerState.multiplierForCombo(8), 1e-4f)
        assertEquals(3.0f, PlayerState.multiplierForCombo(15), 1e-4f)
    }

    @Test
    fun waveBonusAndCompositionScaleProperly() {
        assertEquals(0, PlayerState.waveComboBonus(0))
        assertEquals(0, PlayerState.waveComboBonus(1))
        assertEquals(150, PlayerState.waveComboBonus(3))
        assertEquals(250, PlayerState.waveComboBonus(5))

        val (w1Scouts, w1Heavies) = TargetManager.waveComposition(1)
        assertEquals(3, w1Scouts)
        assertEquals(0, w1Heavies)

        val (w2Scouts, w2Heavies) = TargetManager.waveComposition(2)
        assertEquals(4, w2Scouts)
        assertEquals(1, w2Heavies)
    }

    @Test
    fun profileLifetimeAccuracyComputesSafely() {
        val empty = PlayerProfileSnapshot()
        assertEquals(0, empty.lifetimeAccuracyPercent)

        val active = PlayerProfileSnapshot(totalKills = 12, totalShotsFired = 40, totalShotsHit = 30)
        assertEquals(75, active.lifetimeAccuracyPercent)
    }

    @Test
    fun healthKitIsUnlimitedWithFiveSecondCooldown() {
        assertEquals(5.0f, PlayerState.MEDKIT_COOLDOWN_SEC, 1e-4f)
        val ready = PlayerState(hp = 60, medkitCooldownSec = 0f)
        assertTrue(ready.isMedkitReady)
        val cooling = PlayerState(hp = 60, medkitCooldownSec = 3.2f)
        assertEquals(false, cooling.isMedkitReady)
        val fullHp = PlayerState(hp = 100, medkitCooldownSec = 0f)
        assertEquals(false, fullHp.isMedkitReady)
    }
}
