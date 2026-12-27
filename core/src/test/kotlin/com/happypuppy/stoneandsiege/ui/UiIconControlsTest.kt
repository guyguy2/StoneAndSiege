package com.happypuppy.stoneandsiege.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class UiIconControlsTest {

    private fun assertControlsValid(controls: List<UiControlSpec>) {
        val seenIds = mutableSetOf<String>()
        for (c in controls) {
            assertTrue("Duplicate control id ${c.id}", seenIds.add(c.id))
            assertTrue("Control ${c.id} must have non-blank contentDescription", c.contentDescription.isNotBlank())
            assertTrue("Control ${c.id} width ${c.bounds.w} < 48", c.bounds.w >= StoneSiegeUiControls.MIN_TOUCH_SIZE)
            assertTrue("Control ${c.id} height ${c.bounds.h} < 48", c.bounds.h >= StoneSiegeUiControls.MIN_TOUCH_SIZE)
        }
        for (i in controls.indices) {
            for (j in i + 1 until controls.size) {
                val a = controls[i].bounds
                val b = controls[j].bounds
                val sepX = maxOf(b.x - (a.x + a.w), a.x - (b.x + b.w))
                val sepY = maxOf(b.y - (a.y + a.h), a.y - (b.y + b.h))
                val separated = sepX >= StoneSiegeUiControls.MIN_GAP - 0.01f || sepY >= StoneSiegeUiControls.MIN_GAP - 0.01f
                assertTrue(
                    "Controls ${controls[i].id} and ${controls[j].id} overlap or violate 8u gap (sepX=$sepX, sepY=$sepY)",
                    separated,
                )
            }
        }
    }

    @Test
    fun allControlGroupsMeetTouchTargetAndSpacingStandards() {
        assertControlsValid(StoneSiegeUiControls.topHudControls(960f, 540f))
        assertControlsValid(StoneSiegeUiControls.bottomBuildRailControls(960f))
        assertControlsValid(StoneSiegeUiControls.siegeCommandControls(960f))
        assertControlsValid(listOf(StoneSiegeUiControls.modalCloseControl(270f, 80f, 420f, 380f)))
    }
}
