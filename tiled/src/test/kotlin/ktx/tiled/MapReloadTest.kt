package ktx.tiled

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.maps.tiled.TiledMapTileSet
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MapReloadTest {

  private fun createTile(id: Int): StaticTiledMapTile =
    StaticTiledMapTile(TextureRegion()).apply { this.id = id }

  private fun createTileSet(name: String, tileCount: Int): TiledMapTileSet {
    val tileSet = TiledMapTileSet()
    tileSet.name = name
    for (i in 0 until tileCount) {
      tileSet.putTile(i, createTile(i))
    }
    return tileSet
  }

  private fun createTileLayer(
    name: String,
    width: Int,
    height: Int,
    tileSet: TiledMapTileSet,
    tileId: Int = 0,
  ): TiledMapTileLayer {
    val layer = TiledMapTileLayer(width, height, 16, 16)
    layer.name = name
    val tile = tileSet.getTile(tileId)
    for (x in 0 until width) {
      for (y in 0 until height) {
        val cell = TiledMapTileLayer.Cell()
        cell.tile = tile
        layer.setCell(x, y, cell)
      }
    }
    return layer
  }

  @Test
  fun `should reload layers and remap tiles to new tilesets`() {
    val oldTileSet = createTileSet("terrain", 4)
    val newTileSet = createTileSet("terrain", 4)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 3, 3, oldTileSet, 0))
    targetMap.layers.add(createTileLayer("collision", 3, 3, oldTileSet, 1))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.layers.add(createTileLayer("ground", 3, 3, newTileSet, 0))
    sourceMap.layers.add(createTileLayer("collision", 3, 3, newTileSet, 1))

    val result = targetMap.reloadLayers(sourceMap, "ground", "collision")

    assertEquals(1, result.mergedTileSets.size)
    assertSame(newTileSet, result.mergedTileSets[0])
    assertEquals(1, result.orphanedTileSets.size)
    assertSame(oldTileSet, result.orphanedTileSets[0])

    val newTile0 = newTileSet.getTile(0)
    val newTile1 = newTileSet.getTile(1)

    val reloadedGround = targetMap.layers["ground"] as TiledMapTileLayer
    assertSame(newTile0, reloadedGround.getCell(0, 0)!!.tile)
    assertSame(newTile0, reloadedGround.getCell(2, 2)!!.tile)

    val reloadedCollision = targetMap.layers["collision"] as TiledMapTileLayer
    assertSame(newTile1, reloadedCollision.getCell(0, 0)!!.tile)
    assertSame(newTile1, reloadedCollision.getCell(2, 2)!!.tile)
  }

  @Test
  fun `should reload single layer and keep other layers unchanged`() {
    val oldTileSet = createTileSet("terrain", 4)
    val newTileSet = createTileSet("terrain", 4)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 3, 3, oldTileSet, 0))
    targetMap.layers.add(createTileLayer("collision", 3, 3, oldTileSet, 1))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.layers.add(createTileLayer("ground", 3, 3, newTileSet, 0))

    val oldTile1 = oldTileSet.getTile(1)

    val result = targetMap.reloadLayers(sourceMap, "ground")

    val reloadedCollision = targetMap.layers["collision"] as TiledMapTileLayer
    assertSame(oldTile1, reloadedCollision.getCell(0, 0)!!.tile)

    assertTrue(result.orphanedTileSets.isEmpty())

    val newTile0 = newTileSet.getTile(0)
    val reloadedGround = targetMap.layers["ground"] as TiledMapTileLayer
    assertSame(newTile0, reloadedGround.getCell(0, 0)!!.tile)
  }

  @Test
  fun `should sync cell flip and rotation properties from source`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    val targetLayer = TiledMapTileLayer(2, 2, 16, 16)
    targetLayer.name = "ground"
    val targetCell = TiledMapTileLayer.Cell().apply { tile = oldTileSet.getTile(0) }
    targetLayer.setCell(0, 0, targetCell)
    targetMap.layers.add(targetLayer)

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    val sourceLayer = TiledMapTileLayer(2, 2, 16, 16)
    sourceLayer.name = "ground"
    val sourceCell = TiledMapTileLayer.Cell().apply {
      tile = newTileSet.getTile(0)
      flipHorizontally = true
      flipVertically = true
      rotation = 2
    }
    sourceLayer.setCell(0, 0, sourceCell)
    sourceMap.layers.add(sourceLayer)

    targetMap.reloadLayers(sourceMap, "ground")

    val reloadedCell = (targetMap.layers["ground"] as TiledMapTileLayer).getCell(0, 0)!!
    assertTrue(reloadedCell.flipHorizontally)
    assertTrue(reloadedCell.flipVertically)
    assertEquals(2, reloadedCell.rotation)
  }

  @Test
  fun `should add new tilesets from source that did not exist in target`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)
    val extraTileSet = createTileSet("objects", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 2, 2, oldTileSet, 0))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.tileSets.addTileSet(extraTileSet)
    sourceMap.layers.add(createTileLayer("ground", 2, 2, newTileSet, 0))

    val result = targetMap.reloadLayers(sourceMap, "ground")

    assertEquals(2, result.mergedTileSets.size)
    assertTrue(result.mergedTileSets.contains(newTileSet))
    assertTrue(result.mergedTileSets.contains(extraTileSet))

    assertNotNull(targetMap.tileSets.firstOrNull { it.name == "objects" })
  }

  @Test
  fun `should identify tileset as referenced when layer uses it`() {
    val tileSet = createTileSet("terrain", 4)

    val map = TiledMap()
    map.tileSets.addTileSet(tileSet)
    map.layers.add(createTileLayer("ground", 2, 2, tileSet, 2))

    assertTrue(map.isTileSetReferenced(tileSet))

    val otherTileSet = createTileSet("other", 2)
    assertFalse(map.isTileSetReferenced(otherTileSet))
  }

  @Test
  fun `should report tileset not referenced when no layer uses it`() {
    val tileSet = createTileSet("terrain", 2)

    val map = TiledMap()
    map.tileSets.addTileSet(tileSet)

    assertFalse(map.isTileSetReferenced(tileSet))
  }

  @Test
  fun `should handle vararg overload`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 2, 2, oldTileSet, 0))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.layers.add(createTileLayer("ground", 2, 2, newTileSet, 0))

    val result = targetMap.reloadLayers(sourceMap, "ground")

    assertEquals(1, result.mergedTileSets.size)
    assertEquals(1, result.orphanedTileSets.size)
  }

  @Test(expected = MissingLayerException::class)
  fun `should throw MissingLayerException when layer not in target map`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.layers.add(createTileLayer("ground", 2, 2, newTileSet, 0))

    targetMap.reloadLayers(sourceMap, "ground")
  }

  @Test(expected = MissingLayerException::class)
  fun `should throw MissingLayerException when layer not in source map`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 2, 2, oldTileSet, 0))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)

    targetMap.reloadLayers(sourceMap, "ground")
  }

  @Test
  fun `should handle disposeTileSet without throwing`() {
    val tileSet = createTileSet("terrain", 2)
    tileSet.disposeTileSet()
  }

  @Test
  fun `should reload all layers when consecutive reloads are performed`() {
    val baseTileSet = createTileSet("terrain", 4)
    val nightTileSet = createTileSet("terrain", 4)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(baseTileSet)
    targetMap.layers.add(createTileLayer("ground", 3, 3, baseTileSet, 0))
    targetMap.layers.add(createTileLayer("collision", 3, 3, baseTileSet, 1))

    val nightMap = TiledMap()
    nightMap.tileSets.addTileSet(nightTileSet)
    nightMap.layers.add(createTileLayer("ground", 3, 3, nightTileSet, 0))
    nightMap.layers.add(createTileLayer("collision", 3, 3, nightTileSet, 1))

    val result1 = targetMap.reloadLayers(nightMap, "ground", "collision")

    assertEquals(1, result1.orphanedTileSets.size)
    assertSame(baseTileSet, result1.orphanedTileSets[0])

    val nightTile0 = nightTileSet.getTile(0)
    val nightTile1 = nightTileSet.getTile(1)

    assertSame(nightTile0, (targetMap.layers["ground"] as TiledMapTileLayer).getCell(0, 0)!!.tile)
    assertSame(nightTile1, (targetMap.layers["collision"] as TiledMapTileLayer).getCell(0, 0)!!.tile)

    val nightMap2 = TiledMap()
    nightMap2.tileSets.addTileSet(nightTileSet)
    nightMap2.layers.add(createTileLayer("ground", 3, 3, nightTileSet, 0))
    nightMap2.layers.add(createTileLayer("collision", 3, 3, nightTileSet, 1))

    targetMap.reloadLayers(nightMap2, "ground", "collision")

    assertSame(nightTile0, (targetMap.layers["ground"] as TiledMapTileLayer).getCell(0, 0)!!.tile)
    assertSame(nightTile1, (targetMap.layers["collision"] as TiledMapTileLayer).getCell(0, 0)!!.tile)
  }

  @Test
  fun `should handle reload with empty layer list`() {
    val oldTileSet = createTileSet("terrain", 2)
    val newTileSet = createTileSet("terrain", 2)

    val targetMap = TiledMap()
    targetMap.tileSets.addTileSet(oldTileSet)
    targetMap.layers.add(createTileLayer("ground", 2, 2, oldTileSet, 0))

    val sourceMap = TiledMap()
    sourceMap.tileSets.addTileSet(newTileSet)
    sourceMap.layers.add(createTileLayer("ground", 2, 2, newTileSet, 0))

    val result = targetMap.reloadLayers(sourceMap, emptyList())

    assertEquals(1, result.mergedTileSets.size)
    val oldTile0 = oldTileSet.getTile(0)
    assertSame(oldTile0, (targetMap.layers["ground"] as TiledMapTileLayer).getCell(0, 0)!!.tile)
  }
}
