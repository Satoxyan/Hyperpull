package io.github.satoxyan.hyperpull.mediacard.island

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ArtworkTokenTest {
    @Test fun differentConstantStateChangesToken() {
        assertNotEquals(artworkToken(7, 1), artworkToken(7, 2))
    }

    @Test fun sameStateSameToken() {
        assertEquals(artworkToken(7, 1), artworkToken(7, 1))
    }

    @Test fun nullStateIsStable() {
        assertEquals(artworkToken(7, null), artworkToken(7, null))
    }
}
