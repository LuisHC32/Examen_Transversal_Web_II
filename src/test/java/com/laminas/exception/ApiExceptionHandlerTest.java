package com.laminas.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

class ApiExceptionHandlerTest {

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.standaloneSetup(new Probe()).setControllerAdvice(new ApiExceptionHandler()).build();
	}

	@Test
	void unexpectedErrorsDoNotExposeInternalDetails() throws Exception {
		mvc.perform(get("/boom")).andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("Ocurrió un error interno"))
				.andExpect(jsonPath("$.error").value("Internal Server Error"))
				.andExpect(jsonPath("$.path").value("/boom"))
				.andExpect(result -> org.assertj.core.api.Assertions.assertThat(result.getResponse().getContentAsString())
						.doesNotContain("secreto-interno"));
	}

	@Test
	void anOversizedUploadIs413() throws Exception {
		mvc.perform(get("/big")).andExpect(status().isContentTooLarge())
				.andExpect(jsonPath("$.message").value("La foto no puede superar 5 MB"))
				.andExpect(jsonPath("$.error").value("Payload Too Large"));
	}

	@RestController
	static class Probe {

		@GetMapping("/boom")
		void boom() {
			throw new RuntimeException("secreto-interno");
		}

		@GetMapping("/big")
		void big() {
			throw new MaxUploadSizeExceededException(5L * 1024 * 1024);
		}
	}
}
