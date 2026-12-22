package com.nicabstation.inventory.service;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.inventory.dto.InventoryDtos;
import com.nicabstation.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;


@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
public class InventoryService {

    @Autowired
    InventoryRepository inventoryRepository;
    @Autowired
    InventoryCryptoService inventoryCryptoService;

        @Transactional
        public InventoryDtos.StockSummaryResponse upload(
                Long listingId,
                String username,
                InventoryDtos.UploadInventoryRequest request
        ) {

            Long productId = inventoryRepository
                    .lockOwnedProduct(listingId, username)
                    .orElseThrow(() -> new BusinessException(
                            "LISTING_NOT_FOUND",
                            "Listing not found or unavailable",
                            HttpStatus.NOT_FOUND
                    ));

            List<String> codes = request.codes()
                    .stream()
                    .map(String::strip)
                    .toList();

            long uniqueCount = codes.stream()
                    .distinct()
                    .count();

            if (uniqueCount != codes.size()) {
                throw new BusinessException(
                        "DUPLICATE_INVENTORY",
                        "Duplicate codes in request",
                        HttpStatus.CONFLICT
                );
            }

            List<Object[]> rows = codes.stream()
                    .map(code -> {

                        String fingerprint = inventoryCryptoService
                                .fingerprint(productId, code);

                        String encrypted = inventoryCryptoService.encrypt(
                                listingId,
                                fingerprint,
                                code
                        );

                        return new Object[]{
                                listingId,
                                encrypted,
                                fingerprint
                        };
                    })
                    .sorted(Comparator.comparing(
                            row -> (String) row[2]
                    ))
                    .toList();

            try {
                inventoryRepository.batchInsert(rows);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(
                        "DUPLICATE_INVENTORY",
                        "One or more codes cannot be imported",
                        HttpStatus.CONFLICT
                );
            }

            return inventoryRepository.getStockSummary(listingId);
        }

        @Transactional(readOnly = true)
        public InventoryDtos.StockSummaryResponse getStock(
                Long listingId,
                String username
        ) {

            inventoryRepository
                    .findOwnedProduct(listingId, username)
                    .orElseThrow(() -> new BusinessException(
                            "LISTING_NOT_FOUND",
                            "Listing not found",
                            HttpStatus.NOT_FOUND
                    ));

            return inventoryRepository.getStockSummary(listingId);
        }
    }

