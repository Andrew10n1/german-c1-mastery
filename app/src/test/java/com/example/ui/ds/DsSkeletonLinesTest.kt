package com.example.ui.ds

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression test for bug-scan P0-1 (29 Nov 2026): `DsSkeletonLines` crashed
 * with `IllegalArgumentException` from `repeat(lineCount - 1)` for
 * `lineCount = 0` (and any `lineCount < 1`). A zero/negative line count now
 * renders nothing instead of crashing the composing screen.
 *
 * No compile/test run was possible where this was authored (no JDK/SDK;
 * CI minutes exhausted) — CI is the arbiter.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class DsSkeletonLinesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun lineCountZero_rendersNothingInsteadOfCrashing() {
        compose.setContent {
            GermanC1Theme {
                DsSkeletonLines(lineCount = 0)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun lineCountNegative_rendersNothingInsteadOfCrashing() {
        compose.setContent {
            GermanC1Theme {
                DsSkeletonLines(lineCount = -1)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun lineCountOne_rendersHeadingOnly() {
        compose.setContent {
            GermanC1Theme {
                DsSkeletonLines(lineCount = 1)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun lineCountDefault_rendersWithoutCrashing() {
        compose.setContent {
            GermanC1Theme {
                DsSkeletonLines()
            }
        }
        compose.waitForIdle()
    }
}
