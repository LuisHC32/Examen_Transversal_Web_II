package com.laminas.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ActorResolverTest {

	private final ActorResolver resolver = new ActorResolver();

	@Test
	void usesSystemWhenTheHeaderIsMissingOrBlank() {
		assertThat(resolver.resolve(null)).isEqualTo("system");
		assertThat(resolver.resolve("   ")).isEqualTo("system");
	}

	@Test
	void trimsAndCutsTheActorToOneHundredCharacters() {
		assertThat(resolver.resolve("  luis  ")).isEqualTo("luis");
		assertThat(resolver.resolve("a".repeat(140))).hasSize(100);
	}
}
