package com.cinemasub.app

import com.cinemasub.app.data.TmdbClient
import org.junit.Assert.assertEquals
import org.junit.Test

class TmdbSeasonParseTest {
    @Test fun parsesNumbersAndNames() {
        val json = """{"episodes":[{"episode_number":1,"name":"Pilot"},{"episode_number":2,"name":" Cat's in the Bag... "}]}"""
        assertEquals(mapOf(1 to "Pilot", 2 to "Cat's in the Bag..."), TmdbClient.parseSeasonEpisodes(json))
    }

    @Test fun skipsPlaceholdersAndBlankNames() {
        val json = """{"episodes":[{"episode_number":1,"name":"Episode 1"},{"episode_number":2,"name":"Folge 2"},{"episode_number":3,"name":""},{"episode_number":4,"name":"Echt"}]}"""
        assertEquals(mapOf(4 to "Echt"), TmdbClient.parseSeasonEpisodes(json))
    }

    @Test fun missingEpisodesArrayGivesEmptyMap() = assertEquals(emptyMap<Int, String>(), TmdbClient.parseSeasonEpisodes("""{"id":1}"""))
}
