package com.example

import com.example.data.model.AdPlacement
import com.example.data.model.ContentType
import com.example.data.repository.AccountRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class KalarAdminUnitTest {

    @Test
    fun `strong password generator meets complexity requirements`() {
        val repo = AccountRepository()
        val password = repo.generateStrongPassword(14)
        assertEquals(14, password.length)
        assertTrue(password.any { it.isUpperCase() })
        assertTrue(password.any { it.isLowerCase() })
        assertTrue(password.any { it.isDigit() })
        assertTrue(password.any { !it.isLetterOrDigit() })
    }

    @Test
    fun `expiry timestamp check handles past future and null`() {
        val past = Instant.now().minusSeconds(3600).toString()
        val future = Instant.now().plusSeconds(3600).toString()
        assertTrue(AccountRepository.isTimestampExpired(past))
        assertFalse(AccountRepository.isTimestampExpired(future))
        assertFalse(AccountRepository.isTimestampExpired(null))
    }

    @Test
    fun `content type and ad placement mapping work for all enum values`() {
        assertEquals(ContentType.ANIMATION, ContentType.fromApi("animation"))
        assertEquals(ContentType.DOCUMENTARY, ContentType.fromApi("documentary"))
        assertEquals(AdPlacement.PRE_ROLL_VIDEO, AdPlacement.fromApi("pre_roll_video"))
        assertEquals(AdPlacement.MOVIE_DETAIL_BANNER, AdPlacement.fromApi("movie_detail_banner"))
    }
}
