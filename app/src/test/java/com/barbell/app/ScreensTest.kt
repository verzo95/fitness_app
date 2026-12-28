package com.barbell.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Uses the real app on a simulated Pixel 7 sized screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class ScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** What a freshly started app would load. */
    private fun saved(): AppState = StateStore(File(rule.activity.filesDir, "state.json")).load()

    private fun click(text: String) = rule.onNodeWithText(text).performClick()

    private fun clickSet(description: String) =
        rule.onNodeWithContentDescription(description).performScrollTo().performClick()

    private fun screenshot(name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun settingsAreSavedAndUsedInTheTraining() {
        screenshot("home")
        click("Settings")
        rule.onAllNodesWithText("Weight, including the bar")[0].performTextReplacement("62,5")
        rule.onNodeWithContentDescription("Decrease Squat sets").performClick()
        rule.onNodeWithContentDescription("Increase Squat reps").performClick()
        rule.onNodeWithContentDescription("Decrease Deadlift sets").performScrollTo().assertIsNotEnabled()
        screenshot("settings")
        assertEquals(ExerciseSettings(62.5, 4, 6), saved().settingsFor(Exercise.SQUAT))

        click("Done")
        rule.onNodeWithText("62.5 kg").assertIsDisplayed()
        click("Start training")
        rule.onNodeWithText("4 × 6").assertIsDisplayed()
        rule.onNodeWithContentDescription("Squat set 4, not marked").assertIsDisplayed()
        rule.onNodeWithContentDescription("Squat set 5, not marked").assertDoesNotExist()
    }

    @Test
    fun invalidWeightIsNotSaved() {
        click("Settings")
        rule.onAllNodesWithText("Weight, including the bar")[0].performTextReplacement("")
        rule.onNodeWithText("Not saved.", substring = true).assertIsDisplayed()
        assertEquals(20.0, saved().settingsFor(Exercise.SQUAT).weightKg, 0.0)
    }

    @Test
    fun trainingCanBePausedAndFinished() {
        click("Start training")
        clickSet("Squat set 1, not marked")
        clickSet("Squat set 2, not marked")
        clickSet("Squat set 2, done")
        screenshot("workout")

        // Leaving with the back gesture keeps the training.
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("In progress").assertIsDisplayed()
        assertEquals(
            listOf(SetResult.DONE, SetResult.FAILED, SetResult.PENDING),
            saved().active!!.exercises[0].sets.take(3),
        )

        click("Continue training")
        rule.onNodeWithContentDescription("Squat set 2, failed").assertIsDisplayed()

        // Unmarked sets ask for confirmation first.
        rule.onNodeWithText("Finish training").performScrollTo().performClick()
        rule.onNodeWithText("Sets you haven't marked: 13. They count as failed.").assertIsDisplayed()
        click("Keep training")
        assertEquals(0, saved().history.size)

        rule.onNodeWithText("Finish training").performScrollTo().performClick()
        click("Finish")
        rule.onAllNodesWithText("Failed 1 of 3").assertCountEquals(3)
        rule.onAllNodesWithText("20 kg").assertCountEquals(3)
        click("Done")
        rule.onNodeWithText("Training B").assertIsDisplayed()
        screenshot("home-after")
        assertEquals(Training.A, saved().history.single().training)
        assertNull(saved().active)

        click("History")
        rule.onNodeWithText("Training A").assertIsDisplayed()
        rule.onNodeWithText(formatDate(saved().history.single().finishedAt!!)).assertIsDisplayed()
        rule.onNodeWithContentDescription("Squat: 1 of 5 sets done").assertIsDisplayed()
        rule.onNodeWithText("✓  ✕  –  –  –").assertIsDisplayed()
        screenshot("history")
        click("Home")
        rule.onNodeWithText("Start training").assertIsDisplayed()
    }

    @Test
    fun fullyMarkedTrainingFinishesWithoutAsking() {
        click("Start training")
        Training.A.exercises.forEach { exercise ->
            for (set in 1..5) clickSet("${exercise.label} set $set, not marked")
        }
        rule.onNodeWithText("Finish training").performScrollTo().performClick()
        rule.onAllNodesWithText("20 → 22.5 kg").assertCountEquals(3)
        rule.onAllNodesWithText("All sets done").assertCountEquals(3)
        screenshot("summary")
        click("Done")
        rule.onNodeWithText("Training B").assertIsDisplayed()
        assertEquals(0, saved().history.single().pendingSets)

        // Squat is also in Training B, and went up. Deadlift and shoulder press were not trained.
        rule.onNodeWithText("22.5 kg").assertIsDisplayed()
        rule.onAllNodesWithText("20 kg").assertCountEquals(2)
        assertEquals(22.5, saved().settingsFor(Exercise.ROW).weightKg, 0.0)
        click("Settings")
        rule.onAllNodesWithText("22.5").assertCountEquals(3)
    }

    @Test
    fun historyStartsEmptyAndShowsTheNewestTrainingFirst() {
        click("History")
        rule.onNodeWithText("No trainings yet.", substring = true).assertIsDisplayed()
        click("Home")
        repeat(2) {
            click("Start training")
            rule.onNodeWithText("Finish training").performScrollTo().performClick()
            click("Finish")
            click("Done")
        }
        click("History")
        val newest = rule.onNodeWithText("Training B").getUnclippedBoundsInRoot().top
        val oldest = rule.onNodeWithText("Training A").getUnclippedBoundsInRoot().top
        assertTrue(newest < oldest)
    }

    @Test
    fun restTimerSetsAnAlarmThatNotifies() {
        val alarms = shadowOf(rule.activity.getSystemService(AlarmManager::class.java))
        val notificationManager = rule.activity.getSystemService(NotificationManager::class.java)
        val notifications = shadowOf(notificationManager)

        click("Start training")
        clickSet("Squat set 1, not marked")
        rule.onNodeWithText("Rest ", substring = true).assertIsDisplayed()
        screenshot("rest")
        assertEquals(saved().restEndsAt, alarms.scheduledAlarms.single().triggerAtMs)

        RestOverReceiver().onReceive(rule.activity, Intent())
        val notification = notifications.allNotifications.single()
        assertEquals("Rest is over", shadowOf(notification).contentTitle)
        assertEquals(
            NotificationManager.IMPORTANCE_HIGH,
            notificationManager.getNotificationChannel(notification.channelId).importance,
        )

        click("Skip")
        rule.onNodeWithText("Skip").assertDoesNotExist()
        assertEquals(0, alarms.scheduledAlarms.size)
        assertEquals(0, notifications.allNotifications.size)
    }

    @Test
    fun restTimeCanBeChangedAndTurnedOff() {
        click("Settings")
        rule.onNodeWithText("3:00").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Decrease rest time").performScrollTo().performClick()
        rule.onNodeWithText("2:30").assertIsDisplayed()
        repeat(5) { rule.onNodeWithContentDescription("Decrease rest time").performClick() }
        rule.onNodeWithText("Off").assertIsDisplayed()
        rule.onNodeWithContentDescription("Decrease rest time").assertIsNotEnabled()

        click("Done")
        click("Start training")
        clickSet("Squat set 1, not marked")
        rule.onNodeWithText("Skip").assertDoesNotExist()
    }

    @Test
    fun platesFollowTheSettings() {
        click("Settings")
        rule.onAllNodesWithText("Weight, including the bar")[0].performTextReplacement("62.5")
        rule.onNodeWithText("Weight of the bar").performScrollTo().performTextReplacement("15")
        rule.onNodeWithText("1.25").performScrollTo().performClick()
        screenshot("settings-end")
        assertEquals(15.0, saved().barKg, 0.0)
        assertEquals(PLATE_SIZES_KG - 1.25, saved().plates.toList())

        click("Done")
        click("Start training")
        rule.onNodeWithText("Per side: 20 + 2.5 (makes 60 kg)").assertIsDisplayed()
    }

    @Test
    fun plyoTrainingCanBeMadeAndDone() {
        fun add(name: String) {
            rule.onNodeWithTag("library").performScrollToNode(hasContentDescription("Add $name"))
            rule.onNodeWithContentDescription("Add $name").performClick()
        }
        rule.onNodeWithText("Choose exercises").performScrollTo().performClick()
        click("Add exercises")
        screenshot("plyo-library")
        rule.onNodeWithContentDescription("Play Pogo jumps animation").performClick()
        rule.onNodeWithContentDescription("Pause Pogo jumps animation").performClick()
        rule.onNodeWithContentDescription("Play Pogo jumps animation").assertIsDisplayed()
        add("Pogo jumps")
        add("A-skip")
        rule.onNodeWithText("Plyo A (2)").assertIsDisplayed()
        rule.onNodeWithText("Total about 9.5 min", substring = true).assertIsDisplayed()
        screenshot("plyo-library-chosen")
        click("Hard")
        rule.onNodeWithContentDescription("Add Tuck jumps").assertIsDisplayed()
        rule.onNodeWithText("Pogo jumps").assertDoesNotExist()

        // Back goes to the plan, not all the way home.
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        click("Plyo B (0)")
        click("Add exercises")
        add("Depth jumps")
        click("Done")
        click("Plyo A (2)")
        rule.onNodeWithContentDescription("Increase A-skip metres").performScrollTo().performClick()
        screenshot("plyo-plan")
        click("Done")

        rule.onNodeWithText("3 × 25 m").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Start Plyo A").performScrollTo()
        screenshot("plyo-home")
        click("Start Plyo A")
        clickSet("Pogo jumps set 1, not marked")
        rule.onNodeWithText("Skip").assertIsDisplayed()
        screenshot("plyo-workout")
        rule.onNodeWithText("Finish training").performScrollTo().performClick()
        click("Finish")
        rule.onNodeWithText("Plyo A").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pogo jumps: 1 of 3 sets done").assertIsDisplayed()
        screenshot("plyo-history")
        click("Home")
        rule.onNodeWithText("Start Plyo B").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Training A").performScrollTo().assertIsDisplayed()
        assertEquals(0, saved().history.size)
        assertEquals(PlyoDay.A, saved().plyo.history.single().day)
    }

    @Test
    fun plyoFiguresPlayDuringTheTraining() {
        fun add(name: String) {
            rule.onNodeWithTag("library").performScrollToNode(hasContentDescription("Add $name"))
            rule.onNodeWithContentDescription("Add $name").performClick()
        }
        rule.onNodeWithText("Choose exercises").performScrollTo().performClick()
        click("Add exercises")
        listOf("Box jumps", "Skater jumps", "Power bounds").forEach(::add)
        click("Done")
        click("Done")
        rule.onNodeWithText("Start Plyo A").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Pause Skater jumps animation").assertIsDisplayed()
        screenshot("plyo-figures")
    }

    @Test
    fun trainingCanBeDiscarded() {
        click("Start training")
        clickSet("Squat set 1, not marked")
        rule.onNodeWithText("Discard training").performScrollTo().performClick()
        click("Discard")
        rule.onNodeWithText("Start training").assertIsDisplayed()
        assertEquals(AppState(), saved())
    }
}
