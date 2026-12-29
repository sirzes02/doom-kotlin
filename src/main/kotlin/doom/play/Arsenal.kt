// Ported from linuxdoom-1.10/p_pspr.h, p_pspr.c and p_inter.c (P_GiveAmmo, P_GiveWeapon)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import java.util.EnumMap
import java.util.EnumSet

/** LOWERSPEED and RAISESPEED: what a weapon moves in each tic when it is changed. */
private val CHANGE_SPEED = 6.toFixed()

/** WEAPONBOTTOM and WEAPONTOP: the rows where a weapon is out of the screen, and ready. */
private val BOTTOM = 128.toFixed()
private val TOP = 32.toFixed()

/** The chainsaw gets a bit farther than a punch, so that its puff is not that of a punch. */
private val SAW_RANGE = MELEE_RANGE + Fixed(1)

/** The most that the chainsaw turns to its victim in each hit, and how far from it the player looks later. */
private val SAW_TURN = Angle(Angle.DEG_90.bits / 20u)
private val SAW_OFFSET = Angle(Angle.DEG_90.bits / 21u)

/** The bullets of each cartridge. */
private const val SHOTGUN_PELLETS = 7
private const val SUPER_SHOTGUN_PELLETS = 20

/** Those that need the key to be pressed again for each shot. */
private val SINGLE_SHOT = setOf(Weapon.ROCKET_LAUNCHER, Weapon.BFG)

/** From best to worst, for when the ammunition is over. */
private val PREFERENCES =
    listOf(
        Weapon.PLASMA_RIFLE,
        Weapon.SUPER_SHOTGUN,
        Weapon.CHAINGUN,
        Weapon.SHOTGUN,
        Weapon.PISTOL,
        Weapon.CHAINSAW,
        Weapon.ROCKET_LAUNCHER,
        Weapon.BFG,
        Weapon.FIST,
    )

/** The weapons of a [player], and what is seen of the one that it has in its hands. At first, those of its [Kit]. */
class Arsenal(private val player: Player, kit: Kit) {
    /** pspdef_t: a picture that is drawn over the level, with its own states. */
    inner class Overlay {
        /** What it is doing, or null if it is not seen. */
        var state: State? = null
            private set

        private var tics = 0

        /** The place in a screen of 320 x 200. */
        var x = Fixed.ZERO
            internal set

        var y = Fixed.ZERO
            internal set

        /** P_SetPsprite. What it does when it enters a state can lead to another one before this ends. */
        internal fun enter(state: State?) {
            var next = state
            do {
                this.state = next
                tics = (next ?: return).tics
                next.action?.let { this@Arsenal.act(it) }
                next = (this.state ?: return).next
            } while (tics == 0)
        }

        /** The part of P_MovePsprites for each one. */
        internal fun tick() {
            val current = state ?: return
            if (tics == FOREVER) return

            tics--
            if (tics == 0) enter(current.next)
        }
    }

    private val thing = player.thing

    private val gun = Overlay()
    private val flash = Overlay()

    /** From back to front. */
    val overlays: List<Overlay> = listOf(gun, flash)

    /** weaponowned. */
    val owned: MutableSet<Weapon> = EnumSet.copyOf(kit.weapons)

    private val amounts = EnumMap<Ammo, Int>(Ammo::class.java).apply { putAll(kit.ammo) }

    /** backpack: with it, twice as much ammunition fits. */
    var hasBackpack = kit.hasBackpack
        private set

    /** readyweapon. */
    var current = kit.weapon
        private set

    /** pendingweapon: the one that will come when this one can be put away. */
    private var pending: Weapon? = null

    /** attackdown: if the key was already pressed. At first it does as if it were, so as not to shoot at once. */
    var isTriggerHeld = kit.wasShooting
        internal set

    /** refire: if this shot comes right after another one. Then it is less accurate. */
    private var isRefiring = false

    /** extralight: how much the shots light up what is around. */
    var extraLight = 0
        private set

    init {
        bringUp()
    }

    /** How much ammunition there is of a type. */
    operator fun get(ammo: Ammo): Int = amounts[ammo] ?: 0

    operator fun set(ammo: Ammo, amount: Int) {
        amounts[ammo] = amount
    }

    /** maxammo: the most that fits of a type. */
    fun limitOf(ammo: Ammo): Int = if (hasBackpack) ammo.limit * 2 else ammo.limit

    /** P_GiveAmmo: returns if there was room for any of it. */
    internal fun load(ammo: Ammo, amount: Int = ammo.clip): Boolean {
        val before = this[ammo]
        if (before == limitOf(ammo)) return false

        this[ammo] = minOf(before + amount * thing.world.rules.skill.ammoFactor, limitOf(ammo))
        if (before == 0) takeOutFor(ammo)
        return true
    }

    /** The part of P_GiveAmmo that changes a bad weapon for one that has something to shoot again. */
    private fun takeOutFor(ammo: Ammo) {
        val weapon =
            when (ammo) {
                Ammo.CLIP -> if (Weapon.CHAINGUN in owned) Weapon.CHAINGUN else Weapon.PISTOL
                Ammo.SHELL -> Weapon.SHOTGUN
                Ammo.CELL -> Weapon.PLASMA_RIFLE
                Ammo.MISSILE -> Weapon.ROCKET_LAUNCHER
            }
        val isBetter =
            when (current) {
                Weapon.FIST -> true
                Weapon.PISTOL -> ammo == Ammo.SHELL || ammo == Ammo.CELL
                else -> false
            }
        if (isBetter && weapon in owned) pending = weapon
    }

    /** P_GiveWeapon: those that a monster drops have less ammunition. */
    internal fun take(weapon: Weapon, isDropped: Boolean = false): Boolean {
        val isLoaded = weapon.ammo?.let { load(it, if (isDropped) it.clip else it.clip * 2) } == true
        val isNew = owned.add(weapon)
        if (isNew) pending = weapon

        return isNew || isLoaded
    }

    /** From now on twice as much fits, and there is a bit of each type inside. */
    internal fun addBackpack() {
        hasBackpack = true
        for (ammo in Ammo.entries) load(ammo)
    }

    /** With the strength of the berserk, nothing is better than the fists. */
    internal fun raiseFists() {
        if (current != Weapon.FIST) pending = Weapon.FIST
    }

    /** P_MovePsprites. */
    internal fun tick() {
        for (overlay in overlays) overlay.tick()
        flash.x = gun.x
        flash.y = gun.y
    }

    /** The part of P_PlayerThink that changes the weapon. The keys of the fist and the shotgun have two each. */
    internal fun choose(weapon: Weapon) {
        // With the strength, the same key changes the chainsaw for the fists
        val wantFists = current == Weapon.CHAINSAW && Power.STRENGTH in player.powers
        val chosen =
            when {
                weapon == Weapon.FIST && Weapon.CHAINSAW in owned && !wantFists -> Weapon.CHAINSAW
                weapon == Weapon.SHOTGUN && Weapon.SUPER_SHOTGUN in owned && current != Weapon.SUPER_SHOTGUN ->
                    Weapon.SUPER_SHOTGUN

                else -> weapon
            }
        if (chosen in owned && chosen != current) pending = chosen
    }

    /** P_DropWeapon: the player died. */
    internal fun drop() = gun.enter(current.downState)

    /** P_BringUpWeapon: the [current] one comes from below. */
    private fun bringUp() {
        pending = null
        if (current == Weapon.CHAINSAW) thing.cry(Sound.SAWUP)
        gun.y = BOTTOM
        gun.enter(current.upState)
    }

    /** P_CheckAmmo: if the weapon can shoot. If not, it is changed for the best of those that can. */
    private fun checkAmmo(): Boolean {
        if (canShoot()) return true

        pending = PREFERENCES.first { it in owned && isWorthChoosing(it) }
        gun.enter(current.downState)
        return false
    }

    private fun canShoot(): Boolean {
        val ammo = current.ammo ?: return true
        return this[ammo] >= current.shotCost
    }

    /** The original asks for one more than a shot for those that use a lot. */
    private fun isWorthChoosing(weapon: Weapon): Boolean =
        weapon.ammo == null || this[weapon.ammo] > if (weapon.shotCost == 1) 0 else weapon.shotCost

    /** P_FireWeapon: the shot also wakes up the monsters. */
    private fun fire() {
        if (!checkAmmo()) return

        thing.enter(State.PLAY_ATK1)
        gun.enter(current.attackState)
        thing.alertMonsters()
    }

    /** What a weapon does when it enters a state. */
    private fun act(action: Action) {
        when (action) {
            Action.WEAPON_READY -> beReady()
            Action.LOWER -> lower()
            Action.RAISE -> raise()
            Action.REFIRE -> refire()
            Action.CHECK_RELOAD -> checkAmmo()
            Action.OPEN_SHOTGUN2 -> thing.cry(Sound.DBOPN)
            Action.LOAD_SHOTGUN2 -> thing.cry(Sound.DBLOAD)
            Action.CLOSE_SHOTGUN2 -> {
                thing.cry(Sound.DBCLS)
                refire()
            }

            Action.GUN_FLASH -> showShot()
            Action.PUNCH -> punch()
            Action.SAW -> saw()
            Action.FIRE_PISTOL -> shootBullets(1, Sound.PISTOL, isAccurate = !isRefiring)
            Action.FIRE_SHOTGUN -> shootBullets(SHOTGUN_PELLETS, Sound.SHOTGN, isAccurate = false)
            Action.FIRE_SHOTGUN2 -> shootTwoBarrels()
            Action.FIRE_CHAINGUN -> shootChaingun()
            Action.FIRE_MISSILE -> launch(ThingType.ROCKET)
            Action.FIRE_PLASMA -> launchPlasma()
            Action.BFG_SOUND -> thing.cry(Sound.BFG)
            Action.FIRE_BFG -> launch(ThingType.BFG)
            Action.LIGHT0 -> extraLight = 0
            Action.LIGHT1 -> extraLight = 1
            Action.LIGHT2 -> extraLight = 2
            else -> {}
        }
    }

    /** A_WeaponReady: waits for an order, and moves with the steps meanwhile. */
    private fun beReady() {
        if (thing.state == State.PLAY_ATK1 || thing.state == State.PLAY_ATK2) thing.enter(State.PLAY)
        // Its motor is heard also when it does nothing
        if (gun.state == State.SAW) thing.cry(Sound.SAWIDL)

        if (pending != null || thing.health <= 0) return gun.enter(current.downState)

        if (!player.command.isShooting) {
            isTriggerHeld = false
        } else if (!isTriggerHeld || current !in SINGLE_SHOT) {
            isTriggerHeld = true
            return fire()
        }

        val step = 128 * thing.world.time
        gun.x = Fixed.ONE + player.bob * Angle.ofFineIndex(step).cos
        // Only half a turn: it goes down and up, but not above its place
        gun.y = TOP + player.bob * Angle.ofFineIndex(step and 4095).sin
    }

    /** A_ReFire. */
    private fun refire() {
        isRefiring = player.command.isShooting && pending == null && thing.health > 0
        if (isRefiring) fire() else checkAmmo()
    }

    /** A_Lower. */
    private fun lower() {
        gun.y += CHANGE_SPEED
        if (gun.y < BOTTOM) return

        // A dead player does not take another one
        if (player.life == Life.DEAD) {
            gun.y = BOTTOM
            return
        }
        current = pending ?: current
        bringUp()
    }

    /** A_Raise. */
    private fun raise() {
        gun.y -= CHANGE_SPEED
        if (gun.y > TOP) return

        gun.y = TOP
        gun.enter(current.readyState)
    }

    /** A_GunFlash, and what all the shots have in common. */
    private fun showShot(flashState: State? = current.flashState) {
        thing.enter(State.PLAY_ATK2)
        flash.enter(flashState)
    }

    private fun useAmmo() {
        current.ammo?.let { this[it] -= current.shotCost }
    }

    /** A_FirePistol and A_FireShotgun: all the bullets of a shot go to the same height. */
    private fun shootBullets(count: Int, sound: Sound, isAccurate: Boolean) {
        thing.cry(sound)
        useAmmo()
        showShot()

        val slope = thing.bulletSlope()
        repeat(count) { thing.shootBullet(isAccurate, slope) }
    }

    /** A_FireCGun: its two pictures have different flashes. The second bullet can be missing, but it is heard. */
    private fun shootChaingun() {
        thing.cry(Sound.PISTOL)
        if (!canShoot()) return

        useAmmo()
        showShot(if (gun.state == State.CHAIN1) State.CHAINFLASH1 else State.CHAINFLASH2)
        thing.shootBullet(isAccurate = !isRefiring)
    }

    /** A_FireShotgun2: the pellets also go up and down. */
    private fun shootTwoBarrels() {
        thing.cry(Sound.DSHTGN)
        useAmmo()
        showShot()

        val slope = thing.bulletSlope()
        val random = thing.world.random
        repeat(SUPER_SHOTGUN_PELLETS) {
            val damage = 5 * (random.next() % 3 + 1)
            val angle = thing.angle + Angle(((random.next() - random.next()) shl 19).toUInt())
            thing.shoot(angle, BULLET_RANGE, slope + Fixed((random.next() - random.next()) shl 5), damage)
        }
    }

    /** A_FireMissile and A_FireBFG. */
    private fun launch(type: ThingType) {
        useAmmo()
        thing.launch(type)
    }

    /** A_FirePlasma: its flash is one of two pictures. */
    private fun launchPlasma() {
        flash.enter(if (thing.world.random.next() % 2 == 0) State.PLASMAFLASH1 else State.PLASMAFLASH2)
        launch(ThingType.PLASMA)
    }

    /** What A_Punch and A_Saw have in common: hits what is near, and returns its direction, or null if it misses. */
    private fun hitNear(range: Fixed, strength: Int = 1): Angle? {
        val random = thing.world.random
        val damage = 2 * (random.next() % 10 + 1) * strength
        val angle = thing.angle + Angle(((random.next() - random.next()) shl 18).toUInt())
        val aim = thing.aim(angle, range)
        thing.shoot(angle, range, aim?.slope ?: Fixed.ZERO, damage)

        return aim?.target?.let { Angle.towards(it.x - thing.x, it.y - thing.y) }
    }

    /** A_Punch. */
    private fun punch() {
        val strength = if (Power.STRENGTH in player.powers) 10 else 1
        val direction = hitNear(MELEE_RANGE, strength) ?: return

        thing.cry(Sound.PUNCH)
        thing.angle = direction
    }

    /** A_Saw: it does not look straight at the victim, but shakes around it. */
    private fun saw() {
        val direction = hitNear(SAW_RANGE)
        thing.cry(if (direction == null) Sound.SAWFUL else Sound.SAWHIT)
        if (direction == null) return

        val turn = direction - thing.angle

        thing.angle =
            when {
                turn > Angle.DEG_180 && turn < -SAW_TURN -> direction + SAW_OFFSET
                turn > Angle.DEG_180 -> thing.angle - SAW_TURN
                turn > SAW_TURN -> direction - SAW_OFFSET
                else -> thing.angle + SAW_TURN
            }
        thing.flags += ThingFlag.JUST_ATTACKED
    }
}
