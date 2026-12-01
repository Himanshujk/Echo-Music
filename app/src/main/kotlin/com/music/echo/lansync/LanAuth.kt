package echo.music.iad1tya.lansync

import java.security.MessageDigest
import java.security.SecureRandom

/** Authentication rules for the Echo Connect HTTP server. */
internal object LanAuth {
  /** Wrong 6-digit codes allowed before the current code is thrown away. */
  const val MAX_PAIR_ATTEMPTS = 5

  private const val BEARER_PREFIX = "Bearer "
  private val random = SecureRandom()

  /** Pairing is the only unauthenticated surface: it is how a peer earns the token. */
  fun isPublic(path: String): Boolean = path == "/v1/pair/start" || path == "/v1/pair/verify"

  /** True when [header] is exactly `Bearer <token>`. Nothing is authorized while unpaired. */
  fun authorized(header: String?, token: String?): Boolean {
    if (header == null || token.isNullOrEmpty() || !header.startsWith(BEARER_PREFIX)) return false
    val presented = header.substring(BEARER_PREFIX.length).toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(presented, token.toByteArray(Charsets.UTF_8))
  }

  /** A 6-digit pairing code from a cryptographically secure source. */
  fun newPairCode(): String = (100_000 + random.nextInt(900_000)).toString()
}
