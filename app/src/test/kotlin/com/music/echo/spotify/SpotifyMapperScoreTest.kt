package echo.music.iad1tya.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** matchScore runs from 0 to 1. The playlist importer compares it against a 0..1 threshold. */
class SpotifyMapperScoreTest {
  private fun score(title: String, artist: String, durationSec: Int) =
    SpotifyMapper.matchScore(
      spotifyTitle = "Blinding Lights",
      spotifyArtist = "The Weeknd",
      spotifyDurationMs = 200_000,
      candidateTitle = title,
      candidateArtist = artist,
      candidateDurationSec = durationSec,
    )

  @Test
  fun theSameSongScoresNearOneAndNeverAboveIt() {
    val same = score("Blinding Lights", "The Weeknd", 200)
    assertTrue("same song scored $same", same in 0.9..1.0)
  }

  @Test
  fun anotherSongScoresClearlyLower() {
    val other = score("Shape of You", "Ed Sheeran", 233)
    assertTrue("other song scored $other", other < 0.9)
  }

  @Test
  fun pairScoringAgreesWithMatchScore() {
    val cases =
      listOf(
        Triple("Blinding Lights", "The Weeknd", 200),
        Triple("Blinding Lights (Remastered 2020)", "The Weeknd", 203),
        Triple("Shape of You", "Ed Sheeran", 233),
        Triple("Blinding Lights", "The Weeknd", 400),
      )
    val spotify = SpotifyMapper.precompute("Blinding Lights", "The Weeknd", 200_000)
    for ((title, artist, sec) in cases) {
      val candidate = SpotifyMapper.precompute(title, artist, 0)
      assertEquals(
        "$title/$sec",
        score(title, artist, sec),
        SpotifyMapper.matchScorePair(spotify, candidate, sec),
        1e-9,
      )
    }
  }

  private fun accepted(title: String, artist: String, durationSec: Int) =
    SpotifyMapper.isAcceptableMatch(
      titleSimilarity = SpotifyMapper.titleSimilarity("Blinding Lights", title),
      matchScore = score(title, artist, durationSec),
    )

  @Test
  fun anotherSongBySameArtistIsRejected() {
    assertTrue(!accepted("Starboy", "The Weeknd", 230))
    assertTrue(!accepted("Save Your Tears", "The Weeknd", 200))
  }

  @Test
  fun theSameSongIsAcceptedEvenWithASuffix() {
    assertTrue(accepted("Blinding Lights", "The Weeknd", 200))
    assertTrue(accepted("Blinding Lights (Remastered 2020)", "The Weeknd", 203))
  }
}
