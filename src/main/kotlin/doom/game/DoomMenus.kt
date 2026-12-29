// Ported from linuxdoom-1.10/m_menu.c (the menus of DOOM, and what they do) and dstrings.c (endmsg)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Key
import doom.play.Rules
import doom.play.Skill
import doom.render.Viewport
import doom.sound.Sound
import doom.ui.Menu
import doom.ui.MenuAction
import doom.ui.MenuBuilder
import doom.ui.MenuPanel
import doom.ui.menu
import doom.ui.menuPanel
import doom.video.Palette

private const val PRESS_KEY = "press a key."
private const val PRESS_YES_OR_NO = "press y or n."

private const val NIGHTMARE_QUESTION =
    "are you sure? this skill level\nisn't even remotely fair.\n\n$PRESS_YES_OR_NO"
private const val SHAREWARE_MESSAGE =
    "this is the shareware version of doom.\n\nyou need to order the entire trilogy.\n\n$PRESS_KEY"
private const val END_QUESTION = "are you sure you want to end the game?\n\n$PRESS_YES_OR_NO"

/**
 * endmsg: what it says before it lets somebody go. Those of the first games, and those of DOOM II.
 *
 * The original has them all in one list, with some others that are left out, and does not look at the edition.
 */
private val FAREWELLS =
    listOf(
        "please don't leave, there's more\ndemons to toast!",
        "let's beat it -- this is turning\ninto a bloodbath!",
        "i wouldn't leave if i were you.\ndos is much worse.",
        "you're trying to say you like dos\nbetter than me, right?",
        "don't leave yet -- there's a\ndemon around that corner!",
        "ya know, next time you come in here\ni'm gonna toast ya.",
        "go ahead and leave. see if i care.",
    )
private val COMMERCIAL_FAREWELLS =
    listOf(
        "you want to quit?\nthen, thou hast lost an eighth!",
        "don't go now, there's a\ndimensional shambler waiting\nat the dos prompt!",
        "get outta here and go back\nto your boring programs.",
        "if i were your boss, i'd\ndeathmatch ya in a minute!",
        "look, bud. you leave now\nand you forfeit your body count!",
        "just leave. when you come\nback, i'll be waiting with a bat.",
        "you're lucky i don't smack\nyou for thinking about leaving.",
    )

private const val CANNOT_SAVE = "you can't save if you aren't playing!\n\n$PRESS_KEY"
private const val CANNOT_LOAD =
    "that game cannot go on:\nit belongs to other maps,\nor to another version.\n\n$PRESS_KEY"
private const val NO_QUICK_SLOT = "you haven't picked a quicksave slot yet!\n\n$PRESS_KEY"

/** EMPTYSTRING. */
private const val EMPTY_SLOT = "empty slot"

/** gammamsg. */
private val BRIGHTNESS_MESSAGES =
    listOf("Gamma correction OFF") + (1..Palette.MAX_BRIGHTNESS).map { "Gamma correction level $it" }

/** All the menus of the game, and the keys that lead to them. */
internal fun Doom.doomMenus(edition: Edition): MenuPanel {
    val help = helpMenu(edition)
    val volumes = volumeMenu(settings)
    val slots = SlotMenus(this)

    val askToEnd: MenuAction = {
        if (stage is Stage.Play) ask(END_QUESTION) { showTitles() } else onSound(Sound.OOF)
    }
    val askToQuit: MenuAction = {
        val farewells = if (edition == Edition.COMMERCIAL) COMMERCIAL_FAREWELLS else FAREWELLS
        ask(farewells[time % farewells.size] + "\n\n(press y to quit)") { sayGoodbye() }
    }
    val toggleMessages: MenuAction = {
        settings.showsMessages = !settings.showsMessages
        tellPlayer(if (settings.showsMessages) "Messages ON" else "Messages OFF", isAlwaysSeen = true)
    }

    // DOOM II has one item less, and it is a bit lower
    val main =
        menu(x = 97, y = if (edition == Edition.COMMERCIAL) 72 else 64) {
            decoration("M_DOOM", x = 94, y = 2)
            newGame(edition, doom = this@doomMenus)
            submenu("M_OPTION", 'o', x = 60, y = 37) {
                decoration("M_OPTTTL", x = 108, y = 15)
                item("M_ENDGAM", 'e', askToEnd)
                choice(
                    "M_MESSG",
                    'm',
                    x = 120,
                    { if (settings.showsMessages) "M_MSGON" else "M_MSGOFF" },
                    toggleMessages
                )
                // In this version of the original there is only one either: it says that the other is not available
                choice("M_DETAIL", 'g', x = 175, { "M_GDHIGH" })
                gauge("M_SCRNSZ", 's', Viewport.SIZES.count(), { settings.viewSize - Viewport.SIZES.first }) {
                    settings.viewSize += it
                }
                gauge("M_MSENS", 'm', width = 10, settings::mouseSensitivity) { settings.mouseSensitivity += it }
                item("M_SVOL", 's') { open(volumes) }
            }
            item("M_LOADG", 'l', slots.openToLoad)
            item("M_SAVEG", 's', slots.openToSave)
            if (edition != Edition.COMMERCIAL) item("M_RDTHIS", 'r') { open(help) }
            item("M_QUITG", 'q', askToQuit)
        }

    return menuPanel(main) {
        // With the automap open, these two are for it
        val isSizeFree = { (stage as? Stage.Play)?.automap?.isOpen != true }
        shortcut(Key('-'), Sound.STNMOV, isSizeFree) { settings.viewSize-- }
        shortcut(Key('='), Sound.STNMOV, isSizeFree) { settings.viewSize++ }

        shortcut(Key.function(1)) { open(help) }
        shortcut(Key.function(2), action = slots.openToSave)
        shortcut(Key.function(3), action = slots.openToLoad)
        shortcut(Key.function(4)) { open(volumes) }
        shortcut(Key.function(6), action = slots.quickSave)
        shortcut(Key.function(7), action = askToEnd)
        shortcut(Key.function(8), action = toggleMessages)
        shortcut(Key.function(9), action = slots.quickLoad)
        shortcut(Key.function(10), action = askToQuit)
        shortcut(Key.function(11), sound = null) {
            settings.brightness = (settings.brightness + 1) % BRIGHTNESS_MESSAGES.size
            tellPlayer(BRIGHTNESS_MESSAGES[settings.brightness])
        }
    }
}

/** What the menus say in the game, if there is one. */
private fun Doom.tellPlayer(text: String, isAlwaysSeen: Boolean = false) {
    (stage as? Stage.InLevel)?.game?.player?.tell(text, isAlwaysSeen)
}

/** SoundDef. */
private fun volumeMenu(settings: Settings): Menu =
    menu(x = 80, y = 64) {
        decoration("M_SVOL", x = 60, y = 38)
        gauge("M_SFXVOL", 's', width = 16, settings::soundVolume) { settings.soundVolume += it }
        gauge("M_MUSVOL", 'm', width = 16, settings::musicVolume) { settings.musicVolume += it }
    }

/** LoadDef and SaveDef, and what the quick keys do with them. */
private class SlotMenus(private val doom: Doom) {
    /** quickSaveSlot: that of the quick keys, once it is known. */
    private var quickSlot: Int? = null

    /** If the next one that is chosen will be it. */
    private var isPickingQuickSlot = false

    private fun nameOf(slot: Int): String = doom.saves.names[slot] ?: EMPTY_SLOT

    private val loadMenu = slotMenu("M_LOADG") { slot -> if (doom.saves.names[slot] != null) load(slot) }

    /** M_SaveSelect: first its name has to be written. */
    private val saveMenu =
        slotMenu("M_SAVEG") { slot ->
            write(doom.saves.names[slot].orEmpty()) { name -> save(slot, name) }
        }

    private fun slotMenu(title: String, choose: MenuPanel.(slot: Int) -> Unit): Menu =
        menu(x = 80, y = 54) {
            decoration(title, x = 72, y = 28)
            for (slot in 0..<SaveSlots.COUNT) box('1' + slot, { nameOf(slot) }) { choose(slot) }
        }

    val openToLoad: MenuAction = {
        doom.saves.refresh()
        open(loadMenu)
    }

    /** M_SaveGame. */
    val openToSave: MenuAction = { ifPlaying({ tell(CANNOT_SAVE) }) { openSaveMenu(isQuick = false) } }

    /** M_QuickSave: the first time, the slot has to be picked. */
    val quickSave: MenuAction = {
        ifPlaying({ onSound(Sound.OOF) }) {
            val slot = quickSlot
            if (slot == null) {
                openSaveMenu(isQuick = true)
            } else {
                ask("quicksave over your game named\n\n'${nameOf(slot)}'?\n\n$PRESS_YES_OR_NO") {
                    save(slot, nameOf(slot))
                }
            }
        }
    }

    /** M_QuickLoad. */
    val quickLoad: MenuAction = {
        val slot = quickSlot
        if (slot == null) {
            tell(NO_QUICK_SLOT)
        } else {
            ask("do you want to quickload the game named\n\n'${nameOf(slot)}'?\n\n$PRESS_YES_OR_NO") { load(slot) }
        }
    }

    /** A game can only be saved in the middle of a level. Between two of them, nothing happens. */
    private fun ifPlaying(otherwise: () -> Unit, action: () -> Unit) {
        val game = (doom.stage as? Stage.Play)?.game ?: return otherwise()
        if (game.isInLevel) action()
    }

    private fun MenuPanel.openSaveMenu(isQuick: Boolean) {
        isPickingQuickSlot = isQuick
        doom.saves.refresh()
        open(saveMenu)
    }

    /** M_DoSave. */
    private fun MenuPanel.save(slot: Int, name: String) {
        close()
        if (!doom.save(slot, name)) return tell("the game could not be saved.\n\n$PRESS_KEY")

        if (isPickingQuickSlot) quickSlot = slot
        isPickingQuickSlot = false
    }

    /** M_LoadSelect. */
    private fun MenuPanel.load(slot: Int) {
        close()
        if (!doom.load(slot)) tell(CANNOT_LOAD)
    }
}

/** M_NewGame: first the episode, if there are any, and then the skill. */
private fun MenuBuilder.newGame(edition: Edition, doom: Doom) {
    if (edition == Edition.COMMERCIAL) {
        submenu("M_NGAME", 'n', x = 48, y = 63, firstItem = Skill.MEDIUM.ordinal) {
            skills { doom.play(MapName.Numbered(1), Rules(it)) }
        }
        return
    }

    val episodeKeys = if (edition == Edition.RETAIL) "ktit" else "kti"
    submenu("M_NGAME", 'n', x = 48, y = 63) {
        decoration("M_EPISOD", x = 54, y = 38)
        for ([index, key] in episodeKeys.withIndex()) {
            val episode = index + 1
            if (edition == Edition.SHAREWARE && episode > 1) {
                item("M_EPI$episode", key) { tell(SHAREWARE_MESSAGE) }
            } else {
                submenu("M_EPI$episode", key, x = 48, y = 63, firstItem = Skill.MEDIUM.ordinal) {
                    skills { doom.play(MapName.InEpisode(episode, number = 1), Rules(it)) }
                }
            }
        }
    }
}

/** NewGameMenu: the five skills. The worst one asks before it begins. */
private fun MenuBuilder.skills(start: (Skill) -> Unit) {
    decoration("M_NEWG", x = 96, y = 14)
    decoration("M_SKILL", x = 54, y = 38)

    fun skill(picture: String, key: Char, skill: Skill) =
        item(picture, key) {
            start(skill)
            close()
        }
    skill("M_JKILL", 'i', Skill.BABY)
    skill("M_ROUGH", 'h', Skill.EASY)
    skill("M_HURT", 'h', Skill.MEDIUM)
    skill("M_ULTRA", 'u', Skill.HARD)
    item("M_NMARE", 'n') { ask(NIGHTMARE_QUESTION) { start(Skill.NIGHTMARE) } }
}

/** ReadMenu1 and ReadMenu2: one or two pages that fill the screen, with the skull in a corner. */
private fun helpMenu(edition: Edition): Menu {
    if (edition == Edition.COMMERCIAL) {
        return menu(x = 330, y = 165) {
            decoration("HELP", x = 0, y = 0)
            item { goHome() }
        }
    }
    return menu(x = 280, y = 185) {
        decoration("HELP1", x = 0, y = 0)
        submenu(picture = null, key = null, x = 330, y = 175) {
            decoration(if (edition == Edition.RETAIL) "CREDIT" else "HELP2", x = 0, y = 0)
            item { goHome() }
        }
    }
}
