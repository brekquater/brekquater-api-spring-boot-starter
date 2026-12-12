// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo.good;

import com.brekquater.api.demo.Order;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** An orders API that follows every rule. */
@Profile("good")
@RestController
@RequestMapping("/orders")
@Tag(name = "Orders")
class OrdersController {

    private static final Map<String, Order> ORDERS =
            Map.of("1001", new Order("1001", "SHIPPED"), "1002", new Order("1002", "PENDING"));
    private static final String NEW_ORDER_ID = "1003";
    private static final String NEW_ORDER_STATUS = "PENDING";
    private static final String ID = "Order number";
    // The limits are documented only: the demo has no validator, so a real service would add one and @Valid.
    private static final int ID_LENGTH = 20;
    private static final int STATUS_LENGTH = 20;
    private static final int PRODUCT_LENGTH = 100;
    private static final int MAX_NOTES = 5;
    private static final int NOTE_LENGTH = 40;
    private static final int MAX_PAGE = 10_000;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_QUANTITY = 1_000;
    private static final int KEY_LENGTH = 36;
    private static final String MERGE_PATCH = "application/merge-patch+json";

    @Operation(summary = "List orders, one page at a time")
    @GetMapping
    OrderPage listOrders(
            @Parameter(description = "Page to return, counted from 0") @RequestParam(defaultValue = "0")
                    @Min(0) @Max(MAX_PAGE) int page,
            @Parameter(description = "Orders per page") @RequestParam(defaultValue = "20")
                    @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return new OrderPage(
                ORDERS.values().stream().sorted((a, b) -> a.id().compareTo(b.id())).skip((long) page * size).limit(size).toList());
    }

    /** One page of orders; an object, so that a total or a link can be added later without breaking clients. */
    @Schema(example = "{\"items\": []}")
    record OrderPage(List<Order> items) {}

    @Operation(summary = "Find one order by its number")
    @GetMapping("/{id}")
    Order findOrder(@Parameter(description = ID) @PathVariable @Size(max = ID_LENGTH) String id) {
        return Optional.ofNullable(ORDERS.get(id)).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Operation(summary = "Place an order")
    @PostMapping
    @ApiResponse(
            responseCode = "201",
            description = "Created",
            headers = @Header(name = "Location", schema = @Schema(type = "string")))
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<Order> placeOrder(
            // Documented only: a real service stores the key and answers a repeat with the first result.
            @Parameter(description = "Key that makes a repeated request safe")
                    @RequestHeader(name = "Idempotency-Key", required = false) @Size(max = KEY_LENGTH) String key,
            @RequestBody NewOrder order) {
        return ResponseEntity.created(URI.create("/orders/" + NEW_ORDER_ID))
                .body(new Order(NEW_ORDER_ID, NEW_ORDER_STATUS));
    }

    @Operation(summary = "Cancel an order")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelOrder(@Parameter(description = ID) @PathVariable @Size(max = ID_LENGTH) String id) {
        findOrder(id);
    }

    // JSON Merge Patch (RFC 7396): fields that are sent are replaced, fields that are left out stay as they are.
    @Operation(summary = "Change the status of an order")
    @PatchMapping(path = "/{id}", consumes = MERGE_PATCH)
    Order changeOrder(@Parameter(description = ID) @PathVariable @Size(max = ID_LENGTH) String id, @RequestBody OrderChange change) {
        return new Order(findOrder(id).id(), change.status());
    }

    /**
     * The fields of an order a client may change.
     *
     * @param status the new status
     */
    record OrderChange(@Schema(example = "CANCELLED") @Size(max = STATUS_LENGTH) String status) {}

    /**
     * What a client sends to place an order.
     *
     * @param product the product to order
     * @param quantity how many to order
     * @param notes remarks for the packer
     */
    record NewOrder(
            @Schema(example = "coffee-beans") @Size(max = PRODUCT_LENGTH) String product,
            @Schema(example = "2") @Min(1) @Max(MAX_QUANTITY) int quantity,
            @Size(max = MAX_NOTES) List<@Size(max = NOTE_LENGTH) String> notes) {}
}
