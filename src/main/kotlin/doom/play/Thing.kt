// Ported from linuxdoom-1.10/p_mobj.h (mobj_t), p_mobj.c and p_maputl.c (P_SetThingPosition)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.wad.MapThing
import java.util.EnumSet

/**
 * Something that is in a level and is not part of the map: a monster, an item, a lamp...
 *
 * Without a [z] it is on the floor, or hanging from the ceiling.
 */
class Thing(
    val world: World,
    val type: ThingType,
    x: Fixed,
    y: Fixed,
    z: Fixed?,
    /** The number of the player that it looked for the last time. */
    var lastLook: Int,
) : Thinker(), Obstacle, SoundSource {
    var x = x
        private set

    var y = y
        private set

    /** The one where its center is. */
    var sector = world.level.bsp.subSectorAt(x, y).sector
        private set

    /** The highest floor and the lowest ceiling of those that it touches. */
    var floorZ = sector.floorHeight
        private set

    var ceilingZ = sector.ceilingHeight
        private set

    /** Those of its type at first, but each thing changes its own. */
    val flags: MutableSet<ThingFlag> = EnumSet.noneOf(ThingFlag::class.java).apply { addAll(type.flags) }

    /** That of its type while it lives. A corpse is lower. */
    var height = type.height

    /** That of its type, until a door crushes its corpse. */
    var radius = type.radius
        internal set

    var z = z ?: if (ThingFlag.SPAWN_CEILING in flags) ceilingZ - height else floorZ

    /** What it moves in each tic. */
    var momentumX = Fixed.ZERO
    var momentumY = Fixed.ZERO
    var momentumZ = Fixed.ZERO

    var angle = Angle.ZERO

    var health = type.health

    /** Whom it attacks, or who is to blame for what it does. It can be dead, or even out of the level. */
    var target: Thing? = null

    /** tracer: whom a missile follows, or the fire of an arch-vile. */
    var tracer: Thing? = null
        internal set

    /** While it is not 0, it does not change its target. */
    var threshold = 0

    /** Who moves it, if it is the thing of a player. */
    var player: Player? = null
        internal set

    /** The tics that it waits before it attacks. */
    var reactionTime = if (world.rules.skill == Skill.NIGHTMARE) 0 else type.reactionTime

    /** spawnpoint: its place in the map. What appears later has none, and it would come back in the (0, 0). */
    internal var origin = NOWHERE

    /** movedir: where it walks to, or null if it cannot go anywhere. */
    var direction: Direction? = Direction.EAST
        internal set

    /** movecount: the steps that it takes before it looks for another way. */
    var stepsLeft = 0
        internal set

    /** The things of its square of the map, if it is in one. */
    private var block: MutableList<Thing>? = null

    /** bnext: the one that came to its square before this. One that is removed still remembers it. */
    internal val nextInBlock: Thing?
        get() = if (isRemoved) nextAtTheEnd else block?.let { it.getOrNull(it.indexOf(this) - 1) }

    private var nextAtTheEnd: Thing? = null

    init {
        link()
    }

    /** What it is doing now, and the tics that are left. */
    var state: State = type.spawnState
        private set

    var tics: Int = state.tics

    /** P_MobjThinker: first it moves, and then it goes on with its states. */
    override fun think() {
        if (momentumX != Fixed.ZERO || momentumY != Fixed.ZERO || ThingFlag.SKULL_FLY in flags) moveAlong()
        // A missile that gets to the sky
        if (isRemoved) return
        if (z != floorZ || momentumZ != Fixed.ZERO) riseOrFall()

        if (tics == FOREVER) return rest()

        tics--
        if (tics == 0) enter(state.next)
    }

    /** P_SetMobjState: goes through the states without tics until one that has them, or disappears if there is none. */
    fun enter(state: State?) {
        var next = state
        do {
            this.state = next ?: return remove()
            tics = world.rules.ticsOf(next)
            next.action?.let { act(it) }
            next = next.next
        } while (tics == 0)
    }

    /** So that those that start together do not change all at once. */
    internal fun varyTics(mask: Int = 3) {
        tics = maxOf(1, tics - (world.random.next() and mask))
    }

    /** P_RemoveMobj. */
    override fun remove() {
        nextAtTheEnd = nextInBlock
        super.remove()
        unlink()
    }

    /** The end of P_TryMove: changes its place without looking at what is there. */
    fun moveTo(x: Fixed, y: Fixed, floorZ: Fixed, ceilingZ: Fixed) {
        unlink()
        this.x = x
        this.y = y
        this.floorZ = floorZ
        this.ceilingZ = ceilingZ
        sector = world.level.bsp.subSectorAt(x, y).sector
        link()
    }

    /** P_ThingHeightClip: the floor or the ceiling moved. If it was on the floor, it goes with it. Tells if it fits. */
    internal fun settle(): Boolean {
        val isOnFloor = z == floorZ
        val spot = spotAt(x, y)
        meet(spot)
        // A flying skull that hit something could have tried another place
        val last = world.lastSpot ?: spot
        floorZ = last.floor
        ceilingZ = last.ceiling

        z = if (isOnFloor) floorZ else minOf(z, ceilingZ - height)
        return ceilingZ - floorZ >= height
    }

    /** The part of P_CheckMissileSpawn that moves the missile. It is still in the lists of where it was. */
    internal fun advanceHalf() {
        x += momentumX shr 1
        y += momentumY shr 1
        z += momentumZ shr 1
    }

    /** Only changes the place, as if it did not move: it is still in the lists of where it was. */
    internal fun putAt(x: Fixed, y: Fixed) {
        this.x = x
        this.y = y
    }

    /** P_SetThingPosition: puts it in the lists of what is in each place. */
    private fun link() {
        // The last one that comes is the first in the list, as in the original
        if (ThingFlag.NO_SECTOR !in flags) sector.things.add(0, this)
        if (ThingFlag.NO_BLOCK_MAP !in flags) block = world.level.blockMap.thingsAt(x, y)?.also { it += this }
    }

    /** P_UnsetThingPosition. */
    private fun unlink() {
        sector.things -= this
        block?.remove(this)
        block = null
    }
}

/** The players that a game can have. */
private const val MAX_PLAYERS = 4

/** P_SpawnMobj: makes a thing appear. */
fun World.spawn(type: ThingType, x: Fixed, y: Fixed, z: Fixed? = null): Thing =
    Thing(this, type, x, y, z, lastLook = random.next() % MAX_PLAYERS).also { thinkers += it }

/** The type of the thing that marks where the first player starts. */
const val PLAYER_1_START = 1

/** The bits of the options of a thing, after those of the skills: if it waits in ambush, or is for more players. */
internal const val AMBUSH = 8
private const val MULTIPLAYER = 16

private val NOWHERE = MapThing(x = 0, y = 0, angle = 0, type = 0, options = 0)

/** P_SpawnMapThing: puts the things of the map in the level, for a single player and with the rules of the world. */
fun World.placeThings(kit: Kit = Kit()) {
    for (place in level.things) {
        val [x, y, angle, number, options] = place
        if (number == PLAYER_1_START) {
            spawnPlayer(x.toFixed(), y.toFixed(), Angle.ofDegrees(angle), kit)
            continue
        }
        // The original stops the game if it does not know the number
        val type = ThingType.find(number) ?: continue
        if (options and rules.skill.bit == 0 || options and MULTIPLAYER != 0) continue
        if (!rules.hasMonsters && type.isMonster) continue

        val thing = spawn(type, x.toFixed(), y.toFixed())
        thing.origin = place
        thing.angle = Angle.ofDegrees(angle)
        if (options and AMBUSH != 0) thing.flags += ThingFlag.AMBUSH
        // So that those of a type do not move all at once
        if (thing.tics > 0) thing.tics = 1 + random.next() % thing.tics
    }
}

/** The flying skulls do not count for the end of the level, but they are monsters too. */
private val ThingType.isMonster: Boolean
    get() = this == ThingType.SKULL || ThingFlag.COUNT_KILL in flags
