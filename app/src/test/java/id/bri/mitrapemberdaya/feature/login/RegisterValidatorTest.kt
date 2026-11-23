package id.bri.mitrapemberdaya.feature.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RegisterValidatorTest {
    private val valid = RegisterUiState(
        name = "Budi Santoso", email = "budi@example.com",
        password = "rahasia123", confirmPassword = "rahasia123",
    )

    @Test fun `input valid lolos`() = assertNull(RegisterValidator.validate(valid))

    @Test fun `email tidak valid ditolak`() =
        assertNotNull(RegisterValidator.validate(valid.copy(email = "budi@")))

    @Test fun `sandi pendek ditolak`() =
        assertNotNull(RegisterValidator.validate(valid.copy(password = "123", confirmPassword = "123")))

    @Test fun `konfirmasi sandi harus sama`() =
        assertEquals(
            "Konfirmasi kata sandi tidak sama.",
            RegisterValidator.validate(valid.copy(confirmPassword = "beda12345")),
        )
}
