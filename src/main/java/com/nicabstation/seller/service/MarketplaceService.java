package com.nicabstation.seller.service;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.MarketplaceDtos;
import com.nicabstation.seller.repository.ListingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketplaceService {

    @Autowired
    ListingRepository listingRepository;

    @Transactional(readOnly = true)
    public PageResponse<MarketplaceDtos.MarketplaceOfferResponse> getOffers(
            Long productId,
            String keyword,
            int page,
            int size) {

        if (productId < 0
                || page < 0
                || size < 1
                || size > 100) {

            throw new BusinessException(
                    "INVALID_SEARCH_PARAMETER",
                    "Invalid search parameters",
                    HttpStatus.BAD_REQUEST
            );
        }

        var offers = listingRepository.findMarketplaceOffers(
                productId,
                keyword.trim(),
                PageRequest.of(page, size)
        );

        return PageResponse.from(
                offers.map(offer -> new MarketplaceDtos.MarketplaceOfferResponse(
                        offer.getListingId(),
                        offer.getSellerId(),
                        offer.getSellerName(),
                        offer.getProductId(),
                        offer.getProductName(),
                        offer.getSku(),
                        offer.getPrice(),
                        offer.getCurrency(),
                        offer.getPriceRank(),
                        offer.getSellerCount(),
                        offer.getLowestPrice(),
                        offer.getHighestPrice(),
                        offer.getAveragePrice(),
                        offer.getDifferenceFromLowest(),
                        offer.getAvailableStock()
                ))
        );
    }
}
