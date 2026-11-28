package ktx.actors

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Actor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests [ActionTrace] — sequential playback, pause/resume, cancel, and
 * replaceCurrent semantics. All operations must consume the same stage timebase;
 * only [ActionTrace.replaceCurrent] ends an old sequence.
 */
class ActionTraceTest {
  @Test
  fun `should process actions sequentially`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run"))
      .add(recorder.action("attack"))

    assertFalse(trace.act(0.1f))
    assertEquals("run", recorder.lastActed)

    assertFalse(trace.act(0.5f))
    assertEquals("run", recorder.lastActed)

    assertFalse(trace.act(0.3f))
    assertEquals("attack", recorder.lastActed)

    assertTrue(trace.act(0.5f))
    assertEquals("attack", recorder.lastActed)

    assertTrue(trace.act(0.1f))
  }

  @Test
  fun `should not advance time while paused`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.3f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.3f, recorder.lastDelta, 0.001f)

    trace.pause()
    assertTrue(trace.isPaused)
    assertFalse(trace.isRunning)

    trace.act(10f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.3f, recorder.lastDelta, 0.001f)
  }

  @Test
  fun `should resume from paused state without replaying`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.4f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.4f, recorder.lastDelta, 0.001f)

    trace.pause()
    trace.act(999f)

    trace.resume()
    assertFalse(trace.isPaused)
    assertTrue(trace.isRunning)

    trace.act(0.1f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.1f, recorder.lastDelta, 0.001f)

    trace.act(0.6f)

    trace.act(0.2f)
    assertEquals("attack", recorder.lastActed)
  }

  @Test
  fun `cancel should discard current and remaining actions`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.2f)
    assertEquals("run", recorder.lastActed)

    trace.cancel()
    assertTrue(trace.act(0.1f))
    assertFalse(recorder.actedNames.contains("attack"))
  }

  @Test
  fun `replaceCurrent should end old action and start new one`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.3f)
    assertEquals("run", recorder.lastActed)

    trace.replaceCurrent(recorder.action("idle", duration = 1f))

    assertEquals("idle", trace.currentAction?.let { recorder.nameOf(it) })
    assertFalse(trace.isPaused)
    assertTrue(trace.isRunning)

    trace.act(0.2f)
    assertEquals("idle", recorder.lastActed)
  }

  @Test
  fun `replaceCurrent should act old action to completion first`() {
    val recorder = ActionRecorder()
    val oldAction = recorder.action("run", duration = 1f)
    val trace = ActionTrace().add(oldAction)

    trace.act(0.5f)
    assertEquals(0.5f, oldAction.time, 0.001f)

    trace.replaceCurrent(recorder.action("idle", duration = 1f))

    assertTrue(oldAction.time >= oldAction.duration)
  }

  @Test
  fun `pause resume should NOT end or restart the current action`() {
    val recorder = ActionRecorder()
    val runAction = recorder.action("run", duration = 1f)
    val trace = ActionTrace()
      .add(runAction)
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.4f)
    trace.pause()
    trace.resume()

    assertEquals("run", recorder.lastActed)
    assertSameAction(runAction, trace.currentAction)
  }

  @Test
  fun `without pause sequential playback matches SequenceAction behavior`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("first", duration = 0.5f))
      .add(recorder.action("second", duration = 0.5f))
      .add(recorder.action("third", duration = 0.5f))

    // Frame 1: first gets 0.3
    trace.act(0.3f)
    assertEquals("first", recorder.lastActed)

    // Frame 2: first gets 0.3 more (0.6 > 0.5), first completes.
    // second is restarted but not acted yet; lastActed stays "first".
    trace.act(0.3f)
    assertEquals("first", recorder.lastActed)

    // Frame 3: second gets 0.3
    trace.act(0.3f)
    assertEquals("second", recorder.lastActed)

    // Frame 4: second gets 0.3 more, completes. third restarted, not acted.
    trace.act(0.3f)
    assertEquals("second", recorder.lastActed)

    // Frame 5: third gets 0.3
    trace.act(0.3f)
    assertEquals("third", recorder.lastActed)

    // Frame 6: third gets 0.3 more, completes. Trace exhausted.
    trace.act(0.3f)
    assertTrue(trace.act(0f))

    // Each action was acted at least once and in order.
    val distinct = recorder.actedNames.distinct()
    assertEquals(listOf("first", "second", "third"), distinct)
  }

  @Test
  fun `should integrate with Actor addAction act cycle`() {
    val recorder = ActionRecorder()
    val actor = Actor()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 0.5f))
      .add(recorder.action("attack", duration = 0.5f))

    actor.addAction(trace)

    actor.act(0.3f)
    assertEquals("run", recorder.lastActed)

    actor.act(0.3f)
    assertEquals("run", recorder.lastActed)

    actor.act(0.3f)
    assertEquals("attack", recorder.lastActed)

    actor.act(0.3f)
    assertFalse(actor.actions.contains(trace))
  }

  @Test
  fun `should integrate with actor pause resume via trace`() {
    val recorder = ActionRecorder()
    val actor = Actor()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    actor.addAction(trace)
    actor.act(0.4f)

    trace.pause()
    actor.act(999f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.4f, recorder.lastDelta, 0.001f)

    trace.resume()
    actor.act(0.1f)
    assertEquals("run", recorder.lastActed)
    assertEquals(0.1f, recorder.lastDelta, 0.001f)
  }

  @Test
  fun `restart should reset trace to beginning`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 0.5f))
      .add(recorder.action("attack", duration = 0.5f))

    trace.act(0.3f)
    trace.pause()

    trace.restart()
    assertFalse(trace.isPaused)

    trace.act(0.3f)
    assertEquals("run", recorder.lastActed)
  }

  @Test
  fun `reset should clear all actions`() {
    val recorder = ActionRecorder()
    val trace = ActionTrace()
      .add(recorder.action("run", duration = 1f))
      .add(recorder.action("attack", duration = 1f))

    trace.act(0.3f)
    trace.reset()

    assertTrue(trace.act(0.1f))
    assertNull(trace.currentAction)
    assertFalse(trace.isRunning)
  }

  @Test
  fun `isRunning should be false when trace empty from start`() {
    val trace = ActionTrace()
    assertFalse(trace.isRunning)
    assertTrue(trace.act(0.1f))
  }

  @Test
  fun `multiple pause resume cycles should accumulate no phantom time`() {
    val recorder = ActionRecorder()
    val action = recorder.action("run", duration = 3f)
    val trace = ActionTrace().add(action)

    trace.act(0.5f)

    trace.pause()
    trace.act(100f)
    trace.resume()
    trace.act(0.3f)

    trace.pause()
    trace.act(100f)
    trace.resume()
    trace.act(0.2f)

    assertEquals(1.0f, action.time, 0.01f)
  }

  @Test
  fun `setActor should propagate to all sub-actions`() {
    val recorder = ActionRecorder()
    val sub1 = recorder.action("one")
    val sub2 = recorder.action("two")
    val trace = ActionTrace().add(sub1).add(sub2)
    val actor = Actor()

    actor.addAction(trace)

    assertSame(actor, sub1.actor)
    assertSame(actor, sub2.actor)
    assertSame(actor, trace.actor)
  }

  private class ActionRecorder {
    private val nameMap = mutableMapOf<Action, String>()
    var lastActed: String = ""
    var lastDelta: Float = 0f
    val actedNames = mutableListOf<String>()

    fun action(
      name: String,
      duration: Float = 0.5f,
    ): Action {
      val a =
        object : Action() {
          init {
            this.duration = duration
          }

          override fun act(delta: Float): Boolean {
            time += delta
            lastActed = name
            lastDelta = delta
            actedNames.add(name)
            return time >= this.duration
          }
        }
      nameMap[a] = name
      return a
    }

    fun nameOf(action: Action): String = nameMap[action] ?: "unknown"
  }

  companion object {
    private fun assertSameAction(
      expected: Action?,
      actual: Action?,
    ) {
      if (expected == null) {
        assertNull(actual)
      } else {
        assertNotNull(actual)
        assertTrue(expected === actual)
      }
    }
  }
}
