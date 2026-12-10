package echo.music.iad1tya.spotifyimport

import org.junit.Assert.assertEquals
import org.junit.Test

class RemovedByUserTest {
  @Test
  fun songMirroredEarlierButGoneNowIsRemoved() {
    assertEquals(setOf("b"), removedByUser(setOf("a"), setOf("a", "b"), emptySet()))
  }

  @Test
  fun earlierRemovalsStayRemovedAcrossSyncs() {
    assertEquals(setOf("b"), removedByUser(setOf("a"), setOf("a"), setOf("b")))
  }

  @Test
  fun songPutBackByTheUserIsNoLongerRemoved() {
    assertEquals(emptySet<String>(), removedByUser(setOf("a", "b"), setOf("a"), setOf("b")))
  }

  @Test
  fun firstMirrorRemovesNothing() {
    assertEquals(emptySet<String>(), removedByUser(emptySet(), emptySet(), emptySet()))
  }
}
