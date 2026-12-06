// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo.bad;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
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

    // BQ-API-007: only errors are documented (HandEditedDocument removes the 200 springdoc adds).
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

    // BQ-NAM-009: two path parameters with nothing between them.
    @GetMapping("/stores/{region}/{city}")
    String inCity(@PathVariable String region, @PathVariable String city) {
        return NOTHING;
    }
}
