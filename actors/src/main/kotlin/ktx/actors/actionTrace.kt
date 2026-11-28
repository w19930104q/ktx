package ktx.actors

import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.Actor

/**
 * Manages a trace (sequence) of actions with a consistent stage timebase.
 *
 * Unlike a plain [com.badlogic.gdx.scenes.scene2d.actions.SequenceAction], ActionTrace
 * ensures that pause, resume, and cancel operations all consume the same shared time
 * counter. Pausing halts time progression without ending the current action; resuming
 * continues from the exact paused state. Only an explicit [replaceCurrent] call ends the
 * old action — pause/resume never terminates a sequence.
 *
 * Designed for combo systems where pause-menu interruption must not cause stale actions
 * to replay on resume. Without pause, sequential playback is identical to a standard
 * SequenceAction.
 *
 * Usage:
 * ```
 * val trace = ActionTrace()
 *   .add(runToTarget)
 *   .add(attackAnimation)
 *
 * actor += trace  // via ktx-actors += operator
 *
 * // Pause menu opens:
 * trace.pause()
 *
 * // Pause menu closes:
 * trace.resume()
 *
 * // New input replaces the combo:
 * trace.replaceCurrent(idleAction)
 * ```
 */
class ActionTrace : Action() {
  private val actions = mutableListOf<Action>()
  private var currentIndex = 0
  private var paused = false

  /** True while the trace is paused. */
  val isPaused: Boolean
    get() = paused

  /** True when the trace has at least one action remaining and is not paused. */
  val isRunning: Boolean
    get() = currentIndex < actions.size && !paused

  /** The action currently being processed, or null if the trace is exhausted. */
  val currentAction: Action?
    get() = if (currentIndex < actions.size) actions[currentIndex] else null

  /** Appends an action to the end of the trace. Returns this for chaining. */
  fun add(action: Action): ActionTrace {
    actions.add(action)
    return this
  }

  /**
   * Pauses the trace. Time stops advancing, but the current action's internal
   * state is preserved. Call [resume] to continue from the same point.
   */
  fun pause() {
    paused = true
  }

  /**
   * Resumes the trace from where it was paused. The current action continues
   * with its pre-pause state intact — nothing is restarted or replayed.
   */
  fun resume() {
    paused = false
  }

  /**
   * Cancels the trace by discarding the current action and all remaining
   * queued actions. The next [act] call returns true, signaling that the
   * trace can be removed from its actor.
   */
  fun cancel() {
    currentIndex = actions.size
  }

  /**
   * Ends the current action (acting it to completion so it reaches its final
   * state) and replaces it with [action]. All remaining queued actions are
   * cleared. This is the *only* operation that ends an old sequence — neither
   * [pause] nor [resume] terminates a running action.
   */
  fun replaceCurrent(action: Action): ActionTrace {
    val current = currentAction
    if (current != null) {
      val remaining = current.duration - current.time
      if (remaining > 0f) {
        current.act(remaining)
      }
    }
    actions.clear()
    currentIndex = 0
    paused = false
    actions.add(action)
    action.restart()
    return this
  }

  override fun act(delta: Float): Boolean {
    if (paused) return false
    if (currentIndex >= actions.size) return true

    val current = actions[currentIndex]
    val done = current.act(delta)

    if (done) {
      currentIndex++
      if (currentIndex < actions.size) {
        actions[currentIndex].restart()
      }
    }

    return currentIndex >= actions.size
  }

  override fun restart() {
    currentIndex = 0
    paused = false
    actions.forEach { it.restart() }
  }

  override fun setActor(actor: Actor?) {
    actions.forEach { it.actor = actor }
    this.actor = actor
  }

  override fun reset() {
    super.reset()
    actions.forEach { it.actor = null }
    actions.clear()
    currentIndex = 0
    paused = false
  }
}
