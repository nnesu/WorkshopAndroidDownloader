package top.apricityx.workshop

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DownloadFailureMessageFormatterTest {
    @Test
    fun steamCdn401_withoutBoundAccount_usesGenericLoginHint() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Steam CDN request failed: 401",
            gameTitle = "Slay the Spire",
            hasBoundAccount = false,
            ownershipStatus = SteamAppOwnershipStatus.Unknown,
        )

        assertThat(message).isEqualTo("Steam CDN returned 401. This content may require signing in to a Steam account that owns the game.")
    }

    @Test
    fun steamCdn401_forNotOwnedGame_mentionsMissingOwnership() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Steam CDN request exhausted retries: Steam CDN request failed: 401",
            gameTitle = "Wallpaper Engine",
            hasBoundAccount = true,
            ownershipStatus = SteamAppOwnershipStatus.NotOwned,
        )

        assertThat(message).isEqualTo(
            "Steam CDN returned 401. The bound account does not appear to own \"Wallpaper Engine\". This content may require signing in to a Steam account that owns the game.",
        )
    }

    @Test
    fun non401Failure_keepsOriginalMessage() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Failed to download chunk deadbeef",
            gameTitle = "Wallpaper Engine",
            hasBoundAccount = true,
            ownershipStatus = SteamAppOwnershipStatus.NotOwned,
        )

        assertThat(message).isEqualTo("Failed to download chunk deadbeef")
    }
}
