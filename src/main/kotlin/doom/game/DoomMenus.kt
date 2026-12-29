// Ported from linuxdoom-1.10/m_menu.c (the menus of DOOM, and what they do) and dstrings.c (endmsg)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Key
import doom.play.Rules
import doom.play.Skill
import doom.sound.Sound
import doom.ui.Menu
import doom.ui.MenuAction
import doom.ui.MenuBuilder
import doom.ui.MenuPanel
import doom.ui.menu
import doom.ui.menuPanel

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

/** All the menus of the game, and the keys that lead to them. */
internal fun Doom.doomMenus(edition: Edition): MenuPanel {
    val help = helpMenu(edition)
    val askToEnd: MenuAction = {
        if (stage is Stage.Play) ask(END_QUESTION) { showTitles() } else onSound(Sound.OOF)
    }
    val askToQuit: MenuAction = {
        val farewells = if (edition == Edition.COMMERCIAL) COMMERCIAL_FAREWELLS else FAREWELLS
        ask(farewells[time % farewells.size] + "\n\n(press y to quit)") { quit() }
    }

    // DOOM II has one item less, and it is a bit lower
    val main =
        menu(x = 97, y = if (edition == Edition.COMMERCIAL) 72 else 64) {
            decoration("M_DOOM", x = 94, y = 2)
            newGame(edition, doom = this@doomMenus)
            // The other options come with what they change
            submenu("M_OPTION", 'o', x = 60, y = 37) {
                decoration("M_OPTTTL", x = 108, y = 15)
                item("M_ENDGAM", 'e', askToEnd)
            }
            // They do nothing until the games can be saved
            item("M_LOADG", 'l')
            item("M_SAVEG", 's')
            if (edition != Edition.COMMERCIAL) item("M_RDTHIS", 'r') { open(help) }
            item("M_QUITG", 'q', askToQuit)
        }

    return menuPanel(main) {
        shortcut(Key.function(1)) { open(help) }
        shortcut(Key.function(7), askToEnd)
        shortcut(Key.function(10), askToQuit)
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
