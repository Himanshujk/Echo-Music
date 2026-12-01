package echo.music.iad1tya.lansync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanAuthTest {
  @Test
  fun onlyPairingRoutesArePublic() {
    assertTrue(LanAuth.isPublic("/v1/pair/start"))
    assertTrue(LanAuth.isPublic("/v1/pair/verify"))
    listOf(
        "/v1/state",
        "/v1/control",
        "/v1/handoff",
        "/v1/episodes/sync",
        "/v1/sync",
        "/v1/pair/unpair",
        "/v1/pair/start/",
        "/v1/unknown",
      )
      .forEach { assertFalse("$it should need the token", LanAuth.isPublic(it)) }
  }

  @Test
  fun acceptsOnlyTheExactBearerToken() {
    assertTrue(LanAuth.authorized("Bearer secret", "secret"))
    assertFalse(LanAuth.authorized(null, "secret"))
    assertFalse(LanAuth.authorized("", "secret"))
    assertFalse(LanAuth.authorized("secret", "secret"))
    assertFalse(LanAuth.authorized("Basic secret", "secret"))
    assertFalse(LanAuth.authorized("bearer secret", "secret"))
    assertFalse(LanAuth.authorized("Bearer wrong", "secret"))
    assertFalse(LanAuth.authorized("Bearer secret2", "secret"))
    assertFalse(LanAuth.authorized("Bearer secre", "secret"))
  }

  @Test
  fun nothingIsAuthorizedWhileUnpaired() {
    assertFalse(LanAuth.authorized("Bearer ", null))
    assertFalse(LanAuth.authorized("Bearer ", ""))
    assertFalse(LanAuth.authorized("Bearer anything", null))
    assertFalse(LanAuth.authorized("Bearer anything", ""))
  }

  @Test
  fun pairCodesAreSixDigits() {
    repeat(1_000) {
      val code = LanAuth.newPairCode()
      assertEquals(code, 6, code.length)
      assertTrue(code, code.all { it in '0'..'9' })
      assertTrue(code, code[0] != '0')
    }
  }
}
