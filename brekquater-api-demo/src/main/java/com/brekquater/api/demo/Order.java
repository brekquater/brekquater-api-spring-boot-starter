// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An order, as both demo APIs return it.
 *
 * @param id the order number
 * @param status where the order is in its life cycle, for example PENDING or SHIPPED
 */
public record Order(@Schema(example = "1001") String id, @Schema(example = "SHIPPED") String status) {}
