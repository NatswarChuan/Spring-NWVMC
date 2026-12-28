package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.AutoRestController;

/**
 * Top-level fixture declaring a deliberate typo inside {@code disabledEndpoints} to verify
 * Levenshtein startup fail-fast suggestions.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@AutoRestController(disabledEndpoints = {"getPag"})
public interface Release015TypoEndpointFixture {}
