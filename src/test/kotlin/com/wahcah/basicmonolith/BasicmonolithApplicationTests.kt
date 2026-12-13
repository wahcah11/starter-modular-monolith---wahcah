package com.wahcah.basicmonolith

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest(classes = [BasicmonolithApplication::class])
@ActiveProfiles("test")
class BasicmonolithApplicationTests {

	@Test
	fun contextLoads() {
	}

}
