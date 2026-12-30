package com.unciv.logic

import com.badlogic.gdx.Gdx
import com.unciv.UncivGame
import com.unciv.logic.civilization.PlayerType
import com.unciv.logic.files.UncivFiles
import com.unciv.logic.map.MapParameters
import com.unciv.logic.map.MapSize
import com.unciv.models.metadata.BaseRuleset
import com.unciv.models.metadata.GameParameters
import com.unciv.models.metadata.GameSettings
import com.unciv.models.metadata.GameSetupInfo
import com.unciv.models.metadata.Player
import com.unciv.models.ruleset.RulesetCache
import com.unciv.testing.BaseTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(BaseTestRunner::class)
class DistrictMagnateGameTests {

    @Before
    fun loadRulesets() {
        if (RulesetCache.isEmpty())
            RulesetCache.loadRulesets(noMods = true)
        UncivGame.Current = UncivGame()
        UncivGame.Current.files = UncivFiles(Gdx.files)
        UncivGame.Current.settings = GameSettings().apply {
            musicVolume = 0f
            soundEffectsVolume = 0f
            citySoundsVolume = 0f
            voicesVolume = 0f
        }
    }

    @Test
    fun districtMagnateRulesetLoadsAndValidates() {
        val ruleset = RulesetCache[BaseRuleset.District_Magnate.fullName]
        assertTrue("District Magnate ruleset should be loaded", ruleset != null)
        assertTrue(ruleset!!.modOptions.isBaseRuleset)
        assertTrue(ruleset.nations.values.count { it.isMajorCiv } >= 3)
        assertTrue(ruleset.technologies.size in 15..20)
        assertTrue(ruleset.units.containsKey("Marketer"))
        assertTrue(ruleset.units.containsKey("Lawyer"))
        assertTrue(ruleset.units.containsKey("Raider"))
        assertTrue(ruleset.units.containsKey("Ad Campaign"))
        assertTrue(ruleset.buildings.containsKey("Street Stall"))
        assertTrue(ruleset.victories.containsKey("Capital"))
        assertTrue(ruleset.victories.containsKey("Market Share"))
        assertTrue(ruleset.victories.containsKey("Reputation"))

        val errors = ruleset.getErrorList()
        println(errors.getErrorText(unfiltered = true))
        assertFalse(errors.isNotOK())
    }

    @Test
    fun districtMagnateGameCanBePlayedSeveralTurnsWithAi() {
        val parameters = GameParameters().apply {
            baseRuleset = BaseRuleset.District_Magnate.fullName
            difficulty = "Prince"
            speed = "Standard"
            numberOfCityStates = 2
            noBarbarians = false
            players.clear()
            players.add(Player("Ivanov", PlayerType.Human))
            players.add(Player("Petrova", PlayerType.AI))
            players.add(Player("Sokolov", PlayerType.AI))
        }
        val mapParameters = MapParameters().apply {
            mapSize = MapSize.Tiny
            seed = 7L
            baseRuleset = BaseRuleset.District_Magnate.fullName
        }
        val game = GameStarter.startNewGame(GameSetupInfo(parameters, mapParameters))
        UncivGame.Current.gameInfo = game

        assertEquals(BaseRuleset.District_Magnate.fullName, game.gameParameters.baseRuleset)
        assertTrue(game.civilizations.any { it.civName == "Ivanov" })
        assertTrue(game.civilizations.any { it.civName == "Petrova" && it.isAI() })
        assertTrue(game.civilizations.any { it.civName == "Sokolov" && it.isAI() })

        val human = game.getCivilization("Ivanov")
        assertTrue("Human should start with a branch founder", human.units.getCivUnits().any { it.name == "Settler" })

        val founder = human.units.getCivUnits().first { it.name == "Settler" }
        human.addCity(founder.getTile().position)
        founder.destroy()
        assertEquals(1, human.cities.size)

        val startTurn = game.turns
        repeat(6) { game.nextTurn() }
        assertEquals(startTurn + 6, game.turns)

        val petrova = game.getCivilization("Petrova")
        val sokolov = game.getCivilization("Sokolov")
        assertTrue(
            "AI rivals should act by founding branches or moving agents",
            petrova.cities.isNotEmpty() || petrova.units.getCivUnits().any()
        )
        assertTrue(
            "Second AI rival should remain in the game",
            sokolov.cities.isNotEmpty() || sokolov.units.getCivUnits().any()
        )
        assertTrue(
            "At least one AI rival should have founded a branch after several turns",
            petrova.cities.isNotEmpty() || sokolov.cities.isNotEmpty()
        )
    }
}
