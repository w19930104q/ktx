package ktx.tiled

import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTile
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.maps.tiled.TiledMapTileSet

class ReloadResult(
  val mergedTileSets: List<TiledMapTileSet>,
  val orphanedTileSets: List<TiledMapTileSet>,
)

fun TiledMap.reloadLayers(
  source: TiledMap,
  layerNames: Iterable<String>,
): ReloadResult {
  val tileSetMapping = linkedMapOf<TiledMapTileSet, TiledMapTileSet>()
  val newTileSetsAdded = mutableListOf<TiledMapTileSet>()

  for (newTileSet in source.tileSets) {
    val oldTileSet = findTileSetByName(newTileSet.name)
    if (oldTileSet != null) {
      tileSetMapping[oldTileSet] = newTileSet
    } else {
      newTileSetsAdded.add(newTileSet)
    }
  }

  val tileMapping = mutableMapOf<TiledMapTile, TiledMapTile>()
  for ((oldTileSet, newTileSet) in tileSetMapping) {
    for (oldTile in oldTileSet) {
      val newTile = newTileSet.getTile(oldTile.id)
      if (newTile != null) {
        tileMapping[oldTile] = newTile
      }
    }
  }

  for ((oldTileSet, _) in tileSetMapping) {
    tileSets.removeValue(oldTileSet)
  }
  for ((_, newTileSet) in tileSetMapping) {
    tileSets.addTileSet(newTileSet)
  }
  for (newTileSet in newTileSetsAdded) {
    tileSets.addTileSet(newTileSet)
  }

  val mergedList = tileSetMapping.values.toList() + newTileSetsAdded

  for (layerName in layerNames) {
    val layer = layers[layerName] as? TiledMapTileLayer
      ?: throw MissingLayerException("Tile layer '$layerName' not found in target map")
    val sourceLayer = source.layers[layerName] as? TiledMapTileLayer
      ?: throw MissingLayerException("Tile layer '$layerName' not found in source map")
    layer.remapTiles(tileMapping)
    layer.syncCellProperties(sourceLayer)
  }

  val orphaned = tileSetMapping.keys.filter { oldTileSet ->
    !isTileSetReferencedByAnyLayer(oldTileSet)
  }

  return ReloadResult(mergedList, orphaned)
}

fun TiledMap.reloadLayers(
  source: TiledMap,
  vararg layerNames: String,
): ReloadResult = reloadLayers(source, layerNames.asIterable())

fun TiledMapTileSet.disposeTileSet() {
  for (tile in this) {
    try {
      tile.textureRegion?.texture?.dispose()
    } catch (_: Exception) {
    }
  }
}

fun TiledMap.isTileSetReferenced(tileSet: TiledMapTileSet): Boolean =
  isTileSetReferencedByAnyLayer(tileSet)

private fun TiledMapTileLayer.remapTiles(mapping: Map<TiledMapTile, TiledMapTile>) {
  if (mapping.isEmpty()) return
  for (x in 0 until width) {
    for (y in 0 until height) {
      val cell = getCell(x, y) ?: continue
      val oldTile = cell.tile ?: continue
      mapping[oldTile]?.let { cell.tile = it }
    }
  }
}

private fun TiledMapTileLayer.syncCellProperties(source: TiledMapTileLayer) {
  val maxX = minOf(width, source.width)
  val maxY = minOf(height, source.height)
  for (x in 0 until maxX) {
    for (y in 0 until maxY) {
      val targetCell = getCell(x, y) ?: continue
      val sourceCell = source.getCell(x, y) ?: continue
      targetCell.flipHorizontally = sourceCell.flipHorizontally
      targetCell.flipVertically = sourceCell.flipVertically
      targetCell.rotation = sourceCell.rotation
    }
  }
}

private fun TiledMap.isTileSetReferencedByAnyLayer(tileSet: TiledMapTileSet): Boolean {
  for (layer in layers) {
    if (layer is TiledMapTileLayer && layer.referencesTileSet(tileSet)) {
      return true
    }
  }
  return false
}

private fun TiledMapTileLayer.referencesTileSet(tileSet: TiledMapTileSet): Boolean {
  for (x in 0 until width) {
    for (y in 0 until height) {
      val cell = getCell(x, y) ?: continue
      val tile = cell.tile ?: continue
      if (tileSet.containsTile(tile)) {
        return true
      }
    }
  }
  return false
}

private fun TiledMapTileSet.containsTile(tile: TiledMapTile): Boolean =
  getTile(tile.id) === tile

private fun TiledMap.findTileSetByName(name: String): TiledMapTileSet? {
  for (tileSet in tileSets) {
    if (tileSet.name == name) return tileSet
  }
  return null
}
