package ktx.actors

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Group
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests general [Actor] utilities.
 */
class ActorsTest {
  private val floatTolerance = 0.00001f

  @Test
  fun `should report if actor on stage is shown`() {
    val stage = getMockStage()
    val actor = Actor()

    stage.addActor(actor)

    assertNotNull(actor.stage)
    assertTrue(actor.isShown())
  }

  @Test
  fun `should report if actor without stage is shown`() {
    val actor = Actor()

    assertFalse(actor.isShown())
  }

  @Test
  fun `should report if null actor is shown`() {
    val actor: Actor? = null

    assertFalse(actor.isShown())
  }

  @Test
  fun `should set position with ints`() {
    val actor = Actor()

    actor.setPosition(10, 20)

    assertEquals(10f, actor.x, floatTolerance)
    assertEquals(20f, actor.y, floatTolerance)
  }

  @Test
  fun `should center actor with normalization`() {
    val actor = Actor()
    actor.setSize(100f, 100f)
    val newSize = 201f

    actor.centerPosition(width = newSize, height = newSize, normalize = true)

    assertEquals(50f, actor.x, floatTolerance)
    assertEquals(50f, actor.y, floatTolerance)
  }

  @Test
  fun `should center actor without normalization`() {
    val actor = Actor()
    actor.setSize(100f, 100f)
    val newSize = 201f

    actor.centerPosition(width = newSize, height = newSize, normalize = false)

    assertEquals(50.5f, actor.x, floatTolerance)
    assertEquals(50.5f, actor.y, floatTolerance)
  }

  @Test
  fun `should check if actor is in group with in operator`() {
    val actor = Actor()
    val group = Group()

    assertFalse(actor in group)
    group.addActor(actor)
    assertTrue(actor in group)
    group.removeActor(actor)
    assertFalse(actor in group)
  }

  @Test
  fun `should add actors to group with +=`() {
    val actor = Actor()
    val group = Group()

    group += actor

    assertNotNull(actor.parent)
    assertTrue(actor in group)
    assertTrue(actor in group.children)
  }

  @Test
  fun `should remove actors from group with -=`() {
    val actor = Actor()
    val group = Group()
    group.addActor(actor)

    group -= actor

    assertNull(actor.parent)
    assertFalse(actor in group)
    assertFalse(actor in group.children)
  }

  @Test
  fun `should check if actor is on stage with in operator`() {
    val actor = Actor()
    val stage = getMockStage()

    assertFalse(actor in stage)
    stage.addActor(actor)
    assertTrue(actor in stage)
    actor.remove()
    assertFalse(actor in stage)
  }

  @Test
  fun `should add actors to stage with +=`() {
    val actor = Actor()
    val stage = getMockStage()

    stage += actor

    assertNotNull(actor.parent)
    assertTrue(actor in stage)
    assertTrue(actor in stage.root)
    assertTrue(stage.root.hasChildren())
    assertSame(stage.root, actor.parent)
  }

  @Test
  fun `should remove actors from stage with -=`() {
    val actor = Actor()
    val stage = getMockStage()
    stage.addActor(actor)

    stage -= actor

    assertNull(actor.parent)
    assertFalse(actor in stage)
    assertFalse(actor in stage.root)
    assertFalse(stage.root.hasChildren())
  }

  @Test
  fun `should modify actor's color alpha value`() {
    val actor = Actor()
    actor.color = Color(1f, 1f, 1f, 1f)
    val color = actor.color

    actor.alpha = 0.5f

    assertEquals(0.5f, color.a, floatTolerance)
    assertEquals(0.5f, actor.alpha, floatTolerance)
  }

  @Test
  fun `should modify stage root actor's color alpha value`() {
    val stage = getMockStage()
    stage.root.color = Color(1f, 1f, 1f, 1f)
    val color = stage.root.color

    stage.alpha = 0.5f

    assertEquals(0.5f, color.a, floatTolerance)
    assertEquals(0.5f, stage.alpha, floatTolerance)
  }

  @Test
  fun `should report valid alpha constants`() {
    assertEquals(0f, MIN_ALPHA)
    assertEquals(1f, MAX_ALPHA)
  }

  @Test
  fun `should change keyboard focus`() {
    val stage = getMockStage()
    val actor = Actor()
    stage.addActor(actor)

    actor.setKeyboardFocus()
    assertSame(stage.keyboardFocus, actor)

    actor.setKeyboardFocus(false)
    assertNotEquals(stage.keyboardFocus, actor)
    assertNull(stage.keyboardFocus)

    val newFocus = Actor()
    stage.keyboardFocus = newFocus
    actor.setKeyboardFocus(false) // Should not clear or change stage's focused actor if not currently focused.
    assertNotNull(stage.keyboardFocus)
    assertSame(newFocus, stage.keyboardFocus)
  }

  @Test
  fun `should change scroll focus`() {
    val stage = getMockStage()
    val actor = Actor()
    stage.addActor(actor)

    actor.setScrollFocus()
    assertEquals(stage.scrollFocus, actor)

    actor.setScrollFocus(false)
    assertNotEquals(stage.scrollFocus, actor)
    assertNull(stage.scrollFocus)

    val newFocus = Actor()
    stage.scrollFocus = newFocus
    actor.setScrollFocus(false) // Should not clear or change stage's focused actor if not currently focused.
    assertNotNull(stage.scrollFocus)
    assertEquals(newFocus, stage.scrollFocus)
  }

  @Test
  fun `should keep actor within parent's bounds`() {
    val parent = Group()
    val actor = Actor()
    actor.setSize(100f, 100f)
    actor.setPosition(4000f, 4000f)
    parent.setSize(800f, 600f)

    parent.addActor(actor)
    assertTrue(actor.x + actor.width > parent.width)
    assertTrue(actor.y + actor.height > parent.height)

    actor.keepWithinParent()
    assertFalse(actor.x + actor.width > parent.width)
    assertFalse(actor.y + actor.height > parent.height)
    assertFalse(actor.x < 0f)
    assertFalse(actor.y < 0f)
    assertEquals(parent.width, actor.x + actor.width, floatTolerance)
    assertEquals(parent.height, actor.y + actor.height, floatTolerance)

    actor.setPosition(-4000f, -4000f)
    actor.keepWithinParent()
    assertFalse(actor.x + actor.width > parent.width)
    assertFalse(actor.y + actor.height > parent.height)
    assertFalse(actor.x < 0f)
    assertFalse(actor.y < 0f)
    assertEquals(0f, actor.x, floatTolerance)
    assertEquals(0f, actor.y, floatTolerance)
  }

  @Test
  fun `should keep actor within stage bounds`() {
    val stage = getMockStage()
    val actor = Actor()
    actor.setSize(100f, 100f)
    actor.setPosition(4000f, 4000f)

    stage.addActor(actor)
    assertTrue(actor.x + actor.width > stage.width)
    assertTrue(actor.y + actor.height > stage.height)

    actor.keepWithinParent()
    assertFalse(actor.x + actor.width > stage.width)
    assertFalse(actor.y + actor.height > stage.height)
    assertFalse(actor.x < 0f)
    assertFalse(actor.y < 0f)
    assertEquals(stage.width, actor.x + actor.width, floatTolerance)
    assertEquals(stage.height, actor.y + actor.height, floatTolerance)

    actor.setPosition(-4000f, -4000f)
    actor.keepWithinParent()
    assertFalse(actor.x + actor.width > stage.width)
    assertFalse(actor.y + actor.height > stage.height)
    assertFalse(actor.x < 0f)
    assertFalse(actor.y < 0f)
    assertEquals(0f, actor.x, floatTolerance)
    assertEquals(0f, actor.y, floatTolerance)
  }

  @Test
  fun `should replace actor preserving local position in group`() {
    val stage = getMockStage()
    val group = Group()
    group.setPosition(100f, 200f)
    stage.addActor(group)

    val heroA = Actor()
    heroA.setPosition(10f, 20f)
    group.addActor(heroA)

    val heroB = Actor()

    val result = heroA.replaceWith(heroB)

    assertSame(heroB, result)
    // Old actor removed from scene graph
    assertNull(heroA.parent)
    assertNull(heroA.stage)
    // New actor inherits local position
    assertEquals(10f, heroB.x, floatTolerance)
    assertEquals(20f, heroB.y, floatTolerance)
    // New actor is in same parent
    assertSame(group, heroB.parent)
    // New actor inherits stage
    assertSame(stage, heroB.stage)
    // New actor is in group's children
    assertTrue(heroB in group)
    assertFalse(heroA in group)
  }

  @Test
  fun `should replace actor preserving z-index`() {
    val group = Group()
    val heroA = Actor()
    heroA.zIndex = 5
    group.addActor(heroA)

    val heroB = Actor()
    heroA.replaceWith(heroB)

    assertEquals(5, heroB.zIndex)
  }

  @Test
  fun `should replace actor on stage root preserving local position`() {
    val stage = getMockStage()
    val heroA = Actor()
    heroA.setPosition(50f, 60f)
    stage.addActor(heroA)

    val heroB = Actor()
    heroA.replaceWith(heroB)

    // Local position preserved (stage root is at 0,0, so local == world)
    assertEquals(50f, heroB.x, floatTolerance)
    assertEquals(60f, heroB.y, floatTolerance)
    assertSame(stage.root, heroB.parent)
    assertSame(stage, heroB.stage)
    assertNull(heroA.parent)
    assertNull(heroA.stage)
  }

  @Test
  fun `should preserve stage identity across two swaps`() {
    val stage = getMockStage()
    val group = Group()
    group.setPosition(100f, 100f)
    stage.addActor(group)

    val heroA = Actor()
    heroA.setPosition(30f, 40f)
    group.addActor(heroA)

    // First swap: heroA -> heroB
    val heroB = Actor()
    heroA.replaceWith(heroB)
    assertSame(stage, heroB.stage)
    assertSame(group, heroB.parent)
    assertEquals(30f, heroB.x, floatTolerance)
    assertEquals(40f, heroB.y, floatTolerance)

    // Move the group after first swap
    group.setPosition(300f, 400f)
    // heroB local coords unchanged
    assertEquals(30f, heroB.x, floatTolerance)
    assertEquals(40f, heroB.y, floatTolerance)

    // Second swap: heroB -> heroC
    val heroC = Actor()
    heroB.replaceWith(heroC)
    // Stage identity preserved across both swaps
    assertSame(stage, heroC.stage)
    assertSame(group, heroC.parent)
    // Local position preserved (not affected by group movement)
    assertEquals(30f, heroC.x, floatTolerance)
    assertEquals(40f, heroC.y, floatTolerance)
    // heroB is now detached
    assertNull(heroB.parent)
    assertNull(heroB.stage)
  }

  @Test
  fun `should end world coordinate lifecycle only when parent group is deleted`() {
    val stage = getMockStage()
    val group = Group()
    group.setPosition(100f, 100f)
    stage.addActor(group)

    val heroA = Actor()
    heroA.setPosition(10f, 20f)
    group.addActor(heroA)

    // Swap: heroA replaced but heroA stage ends, heroB lives on
    val heroB = Actor()
    heroA.replaceWith(heroB)

    // heroA's world coordinate lifecycle is ended (no stage, no parent)
    assertNull(heroA.stage)
    assertNull(heroA.parent)

    // heroB still has valid world coordinates via group and stage
    assertNotNull(heroB.stage)
    assertEquals(stage, heroB.stage)
    assertNotNull(heroB.parent)
    assertEquals(group, heroB.parent)

    // Now delete parent group - this ends heroB's world coordinate lifecycle
    group.remove()
    assertNull(heroB.stage)
    assertNull(heroB.parent)
    // heroB local coords still intact but no longer in scene graph
    assertEquals(10f, heroB.x, floatTolerance)
    assertEquals(20f, heroB.y, floatTolerance)
  }

  @Test
  fun `should transfer actor between groups preserving world position`() {
    val stage = getMockStage()
    val group1 = Group()
    group1.setPosition(100f, 200f)
    stage.addActor(group1)

    val group2 = Group()
    group2.setPosition(500f, 600f)
    stage.addActor(group2)

    val actor = Actor()
    actor.setPosition(10f, 20f)
    group1.addActor(actor)

    // World position: (100+10, 200+20) = (110, 220)
    actor.transferTo(group2)

    // Actor is now in group2
    assertSame(group2, actor.parent)
    // Local position recalculated for group2: (110-500, 220-600) = (-390, -380)
    assertEquals(-390f, actor.x, floatTolerance)
    assertEquals(-380f, actor.y, floatTolerance)
  }

  @Test
  fun `should transfer actor between groups when groups share same stage`() {
    val stage = getMockStage()
    val group1 = Group()
    group1.setPosition(0f, 0f)
    stage.addActor(group1)

    val group2 = Group()
    group2.setPosition(200f, 300f)
    stage.addActor(group2)

    val actor = Actor()
    actor.setPosition(50f, 50f)
    group1.addActor(actor)

    // World position: (50, 50) from group1
    actor.transferTo(group2)

    // World position preserved: local = (50-200, 50-300) = (-150, -250)
    assertEquals(-150f, actor.x, floatTolerance)
    assertEquals(-250f, actor.y, floatTolerance)
    assertSame(group2, actor.parent)
    assertSame(stage, actor.stage)
  }

  @Test
  fun `should transfer actor with no current parent`() {
    val group = Group()
    val actor = Actor()
    actor.setPosition(42f, 84f)
    // No parent, not on stage

    actor.transferTo(group)

    assertSame(group, actor.parent)
    assertEquals(42f, actor.x, floatTolerance)
    assertEquals(84f, actor.y, floatTolerance)
  }

  @Test
  fun `should not change anything when transferring to same parent`() {
    val group = Group()
    val actor = Actor()
    actor.setPosition(10f, 20f)
    group.addActor(actor)

    actor.transferTo(group)

    assertSame(group, actor.parent)
    assertEquals(10f, actor.x, floatTolerance)
    assertEquals(20f, actor.y, floatTolerance)
  }

}
