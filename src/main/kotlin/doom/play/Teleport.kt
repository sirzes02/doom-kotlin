// Ported from linuxdoom-1.10/p_telept.c and p_map.c (P_TeleportMove, PIT_StompThing)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** What is between the place where something appears and the fog. */
private val FOG_DISTANCE = 20.toFixed()

/** The damage that nobody survives. */
private const val STOMP_DAMAGE = 10_000

/** The level of the last boss, where the monsters also appear on top of others. */
private const val LAST_BOSS_MAP = "MAP30"

/** EV_Teleport: goes to the first spot in a sector with the tag of the [line]. Tells if it did. */
internal fun Thing.teleport(line: Line): Boolean {
    // It has already crossed the line. Who comes from behind is getting out of a teleporter
    if (ThingFlag.MISSILE in flags || !line.isBehind(x, y)) return false

    val spots = world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.TELEPORT_SPOT }
    val spot =
        world.level.sectors
            .filter { it.tag == line.tag }
            .firstNotNullOfOrNull { sector -> spots.find { it.sector === sector } }
            ?: return false

    val oldX = x
    val oldY = y
    val oldZ = z
    if (!appearAt(spot.x, spot.y)) return false

    z = floorZ
    player?.arrive()
    world.spawnFog(oldX, oldY, oldZ)
    world.spawnFog(spot.x + FOG_DISTANCE * spot.angle.cos, spot.y + FOG_DISTANCE * spot.angle.sin, z)

    angle = spot.angle
    stop()
    momentumZ = Fixed.ZERO
    return true
}

internal fun World.spawnFog(x: Fixed, y: Fixed, z: Fixed) {
    onSound(Sound.TELEPT, spawn(ThingType.TELEPORT_FOG, x, y, z))
}

/** P_TeleportMove: goes there whatever the way is, and kills what is in the place. Most monsters do not dare. */
internal fun Thing.appearAt(x: Fixed, y: Fixed): Boolean {
    val sector = world.level.bsp.subSectorAt(x, y).sector
    world.lastSpot = Spot(this, x, y, sector)

    val canStomp = player != null || world.level.name == LAST_BOSS_MAP
    for (other in world.level.blockMap.thingsNear(BoundingBox.around(x, y, radius))) {
        if (other === this || ThingFlag.SHOOTABLE !in other.flags || !other.isTouchedFrom(x, y, radius)) continue
        if (!canStomp) return false
        other.hurt(STOMP_DAMAGE, inflictor = this)
    }

    moveTo(x, y, sector.floorHeight, sector.ceilingHeight)
    return true
}
