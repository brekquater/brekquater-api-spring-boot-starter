// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo.bad;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * A stores API that gets HTTP wrong. Each method is commented with the rules it breaks. Do not copy it. The methods
 * answer with nothing: only their signatures are assessed.
 */
@Profile("bad")
@RestController
class LegacyStoresController {

    private static final String NOTHING = "";

    // BQ-API-006: the mapping has {id}, but the parameter is hidden from the document.
    @GetMapping("/stores/{id}")
    String find(@Parameter(hidden = true) @PathVariable String id) {
        return NOTHING;
    }

    // BQ-API-007: only errors are documented (@ApiResponses replaced the default 200).
    // BQ-ERR-008: 499 is not a registered status code.
    @ApiResponses({
        @ApiResponse(responseCode = "404", description = "No such store"),
        @ApiResponse(responseCode = "499", description = "Made up")
    })
    @GetMapping("/stores/closed")
    String closed() {
        return NOTHING;
    }

    // BQ-DES-019: a GET that creates. BQ-DES-020: the method is tunnelled through a header.
    @ResponseStatus(HttpStatus.CREATED)
    @GetMapping("/stores/open")
    String open(@RequestHeader("X-HTTP-Method-Override") String method) {
        return NOTHING;
    }

    // BQ-NAM-008: a format extension in the path.
    @GetMapping("/stores/export.csv")
    String export() {
        return NOTHING;
    }

    // BQ-DES-023: a list at the top level.
    @GetMapping("/stores/names")
    List<String> names() {
        return List.of();
    }

    @GetMapping("/stores/summary")
    StoreSummary summary() {
        return new StoreSummary(BigDecimal.ONE, Tier.GOLD_TIER, Tier.SILVER_TIER, Mood.veryHappy);
    }

    /** The enum values of the first two are in one style, the third in another (BQ-NAM-010). */
    enum Tier {
        GOLD_TIER,
        SILVER_TIER
    }

    enum Mood {
        veryHappy,
        veryAngry
    }

    /**
     * BQ-NAM-011: the schema name has a dot. BQ-DES-021: the revenue is a number without a format. BQ-DES-022: both
     * tiers write the same enum inline.
     */
    @Schema(name = "legacy.StoreSummary")
    record StoreSummary(BigDecimal revenue, Tier first, Tier second, Mood mood) {}

    // BQ-SEC-021: a page size without a maximum. BQ-SEC-022: and so a number without bounds.
    @GetMapping("/stores/nearby")
    String nearby(@RequestParam int limit) {
        return NOTHING;
    }

    // BQ-SEC-023: the client chooses the id. BQ-DES-024: no Location. BQ-DES-026: no Idempotency-Key.
    @PostMapping("/stores")
    @ResponseStatus(HttpStatus.CREATED)
    StoreDraft register(@RequestBody StoreDraft store) {
        return store;
    }

    /** BQ-DES-025: money as a double. */
    record StoreDraft(String id, double openingBalance) {}

    // BQ-NAM-009: two path parameters with nothing between them.
    @GetMapping("/stores/{region}/{city}")
    String inCity(@PathVariable String region, @PathVariable String city) {
        return NOTHING;
    }
}
