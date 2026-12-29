// Ported from linuxdoom-1.10/d_englsh.h (E1TEXT, C1TEXT...) and f_finale.c (F_StartFinale)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.game.MapName
import doom.play.Exit

/** A part of the story: its [text], over a [flat] that covers the screen. */
class Chapter(val flat: String, text: String) {
    /** Two of them end with an empty line, that only makes them wait a bit more. */
    val text = text.trimIndent()
}

/** What is read after the last map of each episode. */
private val EPISODES =
    listOf(
        Chapter(
            "FLOOR4_8",
            """
            Once you beat the big badasses and
            clean out the moon base you're supposed
            to win, aren't you? Aren't you? Where's
            your fat reward and ticket home? What
            the hell is this? It's not supposed to
            end this way!

            It stinks like rotten meat, but looks
            like the lost Deimos base.  Looks like
            you're stuck on The Shores of Hell.
            The only way out is through.

            To continue the DOOM experience, play
            The Shores of Hell and its amazing
            sequel, Inferno!

            """,
        ),
        Chapter(
            "SFLR6_1",
            """
            You've done it! The hideous cyber-
            demon lord that ruled the lost Deimos
            moon base has been slain and you
            are triumphant! But ... where are
            you? You clamber to the edge of the
            moon and look down to see the awful
            truth.

            Deimos floats above Hell itself!
            You've never heard of anyone escaping
            from Hell, but you'll make the bastards
            sorry they ever heard of you! Quickly,
            you rappel down to  the surface of
            Hell.

            Now, it's on to the final chapter of
            DOOM! -- Inferno.
            """,
        ),
        Chapter(
            "MFLR8_4",
            """
            The loathsome spiderdemon that
            masterminded the invasion of the moon
            bases and caused so much death has had
            its ass kicked for all time.

            A hidden doorway opens and you enter.
            You've proven too tough for Hell to
            contain, and now Hell at last plays
            fair -- for you emerge from the door
            to see the green fields of Earth!
            Home at last.

            You wonder what's been happening on
            Earth while you were battling evil
            unleashed. It's good that no Hell-
            spawn could have come through that
            door with you ...
            """,
        ),
        Chapter(
            "MFLR8_3",
            """
            the spider mastermind must have sent forth
            its legions of hellspawn before your
            final confrontation with that terrible
            beast from hell.  but you stepped forward
            and brought forth eternal damnation and
            suffering upon the horde as a true hero
            would in the face of something so evil.

            besides, someone was gonna pay for what
            happened to daisy, your pet rabbit.

            but now, you see spread before you more
            potential pain and gibbitude as a nation
            of demons run amok among our cities.

            next stop, hell on earth!
            """,
        ),
    )

/** And after some maps of DOOM II. The original also has those of two other games, but it never uses them. */
private val MAPS =
    mapOf(
        6 to Chapter(
            "SLIME16",
            """
            YOU HAVE ENTERED DEEPLY INTO THE INFESTED
            STARPORT. BUT SOMETHING IS WRONG. THE
            MONSTERS HAVE BROUGHT THEIR OWN REALITY
            WITH THEM, AND THE STARPORT'S TECHNOLOGY
            IS BEING SUBVERTED BY THEIR PRESENCE.

            AHEAD, YOU SEE AN OUTPOST OF HELL, A
            FORTIFIED ZONE. IF YOU CAN GET PAST IT,
            YOU CAN PENETRATE INTO THE HAUNTED HEART
            OF THE STARBASE AND FIND THE CONTROLLING
            SWITCH WHICH HOLDS EARTH'S POPULATION
            HOSTAGE.
            """,
        ),
        11 to Chapter(
            "RROCK14",
            """
            YOU HAVE WON! YOUR VICTORY HAS ENABLED
            HUMANKIND TO EVACUATE EARTH AND ESCAPE
            THE NIGHTMARE.  NOW YOU ARE THE ONLY
            HUMAN LEFT ON THE FACE OF THE PLANET.
            CANNIBAL MUTATIONS, CARNIVOROUS ALIENS,
            AND EVIL SPIRITS ARE YOUR ONLY NEIGHBORS.
            YOU SIT BACK AND WAIT FOR DEATH, CONTENT
            THAT YOU HAVE SAVED YOUR SPECIES.

            BUT THEN, EARTH CONTROL BEAMS DOWN A
            MESSAGE FROM SPACE: "SENSORS HAVE LOCATED
            THE SOURCE OF THE ALIEN INVASION. IF YOU
            GO THERE, YOU MAY BE ABLE TO BLOCK THEIR
            ENTRY.  THE ALIEN BASE IS IN THE HEART OF
            YOUR OWN HOME CITY, NOT FAR FROM THE
            STARPORT." SLOWLY AND PAINFULLY YOU GET
            UP AND RETURN TO THE FRAY.
            """,
        ),
        20 to Chapter(
            "RROCK07",
            """
            YOU ARE AT THE CORRUPT HEART OF THE CITY,
            SURROUNDED BY THE CORPSES OF YOUR ENEMIES.
            YOU SEE NO WAY TO DESTROY THE CREATURES'
            ENTRYWAY ON THIS SIDE, SO YOU CLENCH YOUR
            TEETH AND PLUNGE THROUGH IT.

            THERE MUST BE A WAY TO CLOSE IT ON THE
            OTHER SIDE. WHAT DO YOU CARE IF YOU'VE
            GOT TO GO THROUGH HELL TO GET TO IT?
            """,
        ),
        30 to Chapter(
            "RROCK17",
            """
            THE HORRENDOUS VISAGE OF THE BIGGEST
            DEMON YOU'VE EVER SEEN CRUMBLES BEFORE
            YOU, AFTER YOU PUMP YOUR ROCKETS INTO
            HIS EXPOSED BRAIN. THE MONSTER SHRIVELS
            UP AND DIES, ITS THRASHING LIMBS
            DEVASTATING UNTOLD MILES OF HELL'S
            SURFACE.

            YOU'VE DONE IT. THE INVASION IS OVER.
            EARTH IS SAVED. HELL IS A WRECK. YOU
            WONDER WHERE BAD FOLKS WILL GO WHEN THEY
            DIE, NOW. WIPING THE SWEAT FROM YOUR
            FOREHEAD YOU BEGIN THE LONG TREK BACK
            HOME. REBUILDING EARTH OUGHT TO BE A
            LOT MORE FUN THAN RUINING IT WAS.

            """,
        ),
        15 to Chapter(
            "RROCK13",
            """
            CONGRATULATIONS, YOU'VE FOUND THE SECRET
            LEVEL! LOOKS LIKE IT'S BEEN BUILT BY
            HUMANS, RATHER THAN DEMONS. YOU WONDER
            WHO THE INMATES OF THIS CORNER OF HELL
            WILL BE.
            """,
        ),
        31 to Chapter(
            "RROCK19",
            """
            CONGRATULATIONS, YOU'VE FOUND THE
            SUPER SECRET LEVEL!  YOU'D BETTER
            BLAZE THROUGH THIS ONE!

            """,
        ),
    )

/** The maps whose story is only for those who find the way to the next hidden one. */
private val HIDDEN_WAYS = setOf(15, 31)

/**
 * What is told when somebody leaves the map through an [exit], or null if the story does not go on there.
 *
 * After the last map there is always something: an episode that is not of the original ends as the fourth one.
 */
internal fun MapName.chapterAfter(exit: Exit): Chapter? =
    when (this) {
        // The last map of an episode, whatever the exit is
        is MapName.InEpisode -> if (after(exit) == null) EPISODES.getOrElse(episode - 1) { EPISODES.last() } else null
        is MapName.Numbered -> if (number in HIDDEN_WAYS && exit != Exit.SECRET) null else MAPS[number]
    }
