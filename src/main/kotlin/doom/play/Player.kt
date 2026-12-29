// Ported from linuxdoom-1.10/d_player.h, p_user.c, p_mobj.c (P_SpawnPlayer) and p_spec.c (P_PlayerInSpecialSector)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import java.util.EnumSet

/** VIEWHEIGHT: from the floor to the eyes. */
private val EYE_HEIGHT = 41.toFixed()

/** Where the eyes of a dead player end. */
private val FALLEN_EYE_HEIGHT = 6.toFixed()

/** The eyes do not get closer than this to the ceiling. */
private val CEILING_GAP = 4.toFixed()

/** What the legs recover in each tic after a jump or a step. */
private val STRETCH = Fixed(Fixed.ONE.bits / 4)

/** MAXBOB: the most that the view moves up and down. */
private val MAX_BOB = 16.toFixed()

/** What the angle of the bob advances in each tic: a whole step takes 20. */
private const val BOB_STEP = 8192 / 20

/** What a push of 1 is worth. */
private const val PUSH_UNIT = 2048

/** ANG5: what a dead player turns in each tic towards the one that killed it. */
private val DEATH_TURN = Angle(Angle.DEG_90.bits / 18u)

/** What the chainsaw pulls the player to its victim. */
private const val SAW_PULL = 100

/** The tics that it cannot walk after a teleport. */
private const val DIZZY_TICS = 18

/** With this health, the floor where the first episode ends has done its work. */
private const val LAST_HEALTH = 10

/** The most that damagecount can be. */
private const val MAX_PAIN = 100

/** playerstate_t. */
enum class Life {
    ALIVE,

    /** On the floor, looking at the one that killed it. */
    DEAD,

    /** It wants to start again. */
    REBORN,
}

/** What the player is told, and the [time] of the level when it happened. */
class Message(val text: String, val time: Int, val isAlwaysSeen: Boolean = false)

/** player_t: the one who plays, that moves a [thing] of the level with its commands. */
class Player(val thing: Thing, kit: Kit = Kit()) {
    /** What it has to do in the next tic. */
    var command = Command()

    var life = Life.ALIVE
        private set

    /** The direction in which it looks is that of its thing. */
    var angle: Angle by thing::angle

    /** What is left of it. That of its thing can be below 0, but not this one. */
    val health: Int
        get() = maxOf(thing.health, 0)

    /** viewz: the height from which it sees the level. */
    var eyes = thing.z + EYE_HEIGHT
        private set

    /** viewheight: from its feet to its eyes. It is less for a moment after a step or a fall. */
    private var eyeHeight = EYE_HEIGHT

    /** deltaviewheight: what [eyeHeight] changes in each tic. */
    private var eyeSpeed = Fixed.ZERO

    /** How much the view and the weapon move with the steps. */
    var bob = Fixed.ZERO
        private set

    private var isOnFloor = true

    /** usedown: it uses something only once each time that the key is pressed. */
    internal var wasUsing = kit.wasUsing
        private set

    /** damagecount: how red the screen is. */
    var pain: Int by Clamped(0, 0..MAX_PAIN)
        private set

    /** Who hurt it the last time, or null if it was the level. */
    var attacker: Thing? = null
        private set

    /** bonuscount: how golden the screen is. */
    var bonus = 0
        internal set

    val armor = Armor(kit.armor, kit.armorKind)
    val powers = Powers()

    /** The cheats that are on. They go with it to the next level. */
    val cheats: MutableSet<Cheat> = EnumSet.noneOf(Cheat::class.java).apply { addAll(kit.cheats) }

    internal val isInvulnerable: Boolean
        get() = Power.INVULNERABILITY in powers || Cheat.GOD_MODE in cheats

    /** cards. */
    val keys: MutableSet<DoorKey> = EnumSet.noneOf(DoorKey::class.java)

    /** itemcount: those that count for the end of the level. */
    var items = 0
        internal set

    /** secretcount: the secret places where it has been. */
    var secrets = 0
        private set

    /** killcount: the monsters that died, whoever killed them. */
    var kills = 0

    /** The last thing that it was told. */
    var message: Message? = null
        private set

    /** didsecret: if it has been in the hidden map of the episode. */
    var knowsHidden = kit.knowsHidden
        internal set

    /** The last one, because it uses what is above. */
    val arsenal = Arsenal(this, kit)

    internal fun tell(text: String, isAlwaysSeen: Boolean = false) {
        message = Message(text, thing.world.time, isAlwaysSeen)
    }

    /** P_PlayerThink. */
    fun think() {
        thing.isGhost = Cheat.NO_CLIP in cheats
        if (ThingFlag.JUST_ATTACKED in thing.flags) {
            command = command.copy(forward = SAW_PULL, side = 0, turn = 0)
            thing.flags -= ThingFlag.JUST_ATTACKED
        }
        if (life == Life.DEAD) return lieDown()

        // After a teleport it does not move for a moment
        if (thing.reactionTime > 0) thing.reactionTime-- else walk()
        moveEyes()
        feelFloor()
        command.weapon?.let { arsenal.choose(it) }
        if (command.isUsing && !wasUsing) thing.useLineAhead()
        wasUsing = command.isUsing
        arsenal.tick()

        powers.tick()
        if (Power.INVISIBILITY !in powers) thing.flags -= ThingFlag.SHADOW
        pain--
        if (bonus > 0) bonus--
    }

    /** WI_checkForAccelerate: tells if it has just pressed one of its two keys. Between two levels it does no more. */
    internal fun pressesAgain(): Boolean {
        val isNew = (command.isShooting && !arsenal.isTriggerHeld) || (command.isUsing && !wasUsing)
        arsenal.isTriggerHeld = command.isShooting
        wasUsing = command.isUsing
        return isNew
    }

    /** P_MovePlayer. */
    private fun walk() {
        angle += Angle((command.turn shl 16).toUInt())

        // In the air there is nothing to push against
        isOnFloor = thing.z <= thing.floorZ
        if (isOnFloor) {
            thing.push(angle, Fixed(command.forward * PUSH_UNIT))
            thing.push(angle - Angle.DEG_90, Fixed(command.side * PUSH_UNIT))
        }
        if (command.isWalking && thing.state == State.PLAY) thing.enter(State.PLAY_RUN1)
    }

    /** P_PlayerInSpecialSector: some floors hurt, and others are a secret. */
    private fun feelFloor() {
        val sector = thing.sector
        if (thing.z != sector.floorHeight) return

        val hasSuit = Power.RADIATION_SUIT in powers
        when (sector.special) {
            5 -> if (!hasSuit) burn(10)
            7 -> if (!hasSuit) burn(5)
            // Here the suit leaks
            4, 16 -> if (!hasSuit || thing.world.random.next() < 5) burn(20)
            // The end of the first episode, where there are no gods
            11 -> {
                cheats -= Cheat.GOD_MODE
                burn(20)
                if (thing.health <= LAST_HEALTH) thing.world.complete()
            }

            9 -> {
                secrets++
                sector.special = 0
            }
        }
    }

    /** About once a second. */
    private fun burn(damage: Int) {
        if (thing.world.time % 32 == 0) thing.hurt(damage, inflictor = null)
    }

    /** P_CalcHeight: the view goes up and down with the steps, and more the faster it goes. */
    private fun moveEyes() {
        bob = minOf((thing.momentumX * thing.momentumX + thing.momentumY * thing.momentumY) shr 2, MAX_BOB)

        if (!isOnFloor) {
            eyes = thing.z + eyeHeight
            return
        }
        if (life == Life.ALIVE) stretch()

        val step = Angle.ofFineIndex(BOB_STEP * thing.world.time)
        eyes = minOf(thing.z + eyeHeight + (bob shr 1) * step.sin, thing.ceilingZ - CEILING_GAP)
    }

    /** The part of P_CalcHeight for the legs, that bend and then recover. */
    private fun stretch() {
        eyeHeight += eyeSpeed

        if (eyeHeight > EYE_HEIGHT) {
            eyeHeight = EYE_HEIGHT
            eyeSpeed = Fixed.ZERO
        }
        if (eyeHeight < EYE_HEIGHT shr 1) {
            eyeHeight = EYE_HEIGHT shr 1
            eyeSpeed = maxOf(eyeSpeed, Fixed(1))
        }
        if (eyeSpeed != Fixed.ZERO) {
            eyeSpeed += STRETCH
            // Zero would mean that it has already recovered
            if (eyeSpeed == Fixed.ZERO) eyeSpeed = Fixed(1)
        }
    }

    /** The part of P_ZMovement for a step: the thing goes up at once, but the eyes do it little by little. */
    internal fun climb(step: Fixed) {
        eyeHeight -= step
        eyeSpeed = (EYE_HEIGHT - eyeHeight) shr 3
    }

    /** The part of P_ZMovement for a fall: the faster it lands, the more the legs bend. */
    internal fun land(speed: Fixed) {
        eyeSpeed = speed shr 3
    }

    /** The part of EV_Teleport for the players: the eyes do not go there little by little. */
    internal fun arrive() {
        eyes = thing.z + eyeHeight
        thing.reactionTime = DIZZY_TICS
    }

    /** The part of P_DamageMobj for the players: returns the damage that the armor lets through. */
    internal fun suffer(damage: Int, source: Thing?): Int {
        val wound = damage - armor.absorb(damage)
        attacker = source
        pain += wound
        return wound
    }

    /** The part of P_KillMobj for the players. */
    internal fun die() {
        life = Life.DEAD
        arsenal.drop()
    }

    /** P_DeathThink. */
    private fun lieDown() {
        arsenal.tick()
        eyeHeight = maxOf(eyeHeight - Fixed.ONE, FALLEN_EYE_HEIGHT)
        eyeSpeed = Fixed.ZERO
        isOnFloor = thing.z <= thing.floorZ
        moveEyes()

        // The red goes away when it sees who did it
        val killer = attacker?.takeIf { it !== thing }
        if (killer == null || turnTowards(killer)) pain--

        if (command.isUsing) life = Life.REBORN
    }

    /** Turns a bit, and tells if it is already looking at the [other]. */
    private fun turnTowards(other: Thing): Boolean {
        val direction = Angle.towards(other.x - thing.x, other.y - thing.y)
        val turn = direction - angle
        val isAlmostThere = turn < DEATH_TURN || turn > -DEATH_TURN

        angle =
            when {
                isAlmostThere -> direction
                turn < Angle.DEG_180 -> angle + DEATH_TURN
                else -> angle - DEATH_TURN
            }
        return isAlmostThere
    }
}
