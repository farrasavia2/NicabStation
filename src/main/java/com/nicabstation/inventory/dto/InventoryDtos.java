package com.nicabstation.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record UploadInventoryRequest(

            @NotNull
            @Size(min = 1, max = 100)
            List<
                    @NotBlank
                    @Size(max = 255)
                    String
                    > codes
    ) {
        @Override
        public String toString() {
            return "UploadInventoryRequest[codes=REDACTED]";
        }
    }

    public record StockSummaryResponse(
            Long listingId,
            long total,
            long available,
            long reserved,
            long sold,
            long disabled
    ) {
    }
}