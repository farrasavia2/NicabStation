package com.nicabstation.seller.service;


import com.nicabstation.catalog.enums.ProductStatus;
import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.MarketplaceDtos;
import com.nicabstation.seller.entity.ListingEntity;
import com.nicabstation.seller.enums.ListingStatus;
import com.nicabstation.seller.enums.ReviewDecision;
import com.nicabstation.seller.enums.SellerStatus;
import com.nicabstation.seller.repository.ListingRepository;
import com.nicabstation.seller.repository.ListingReviewRepository;
import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.enums.RoleName;
import com.nicabstation.user.enums.UserStatus;
import com.nicabstation.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class AdminListingService {


    @Autowired
    ListingRepository listingRepository;
    @Autowired
    ListingReviewRepository listingReviewRepository;
    @Autowired
    UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<MarketplaceDtos.ModerationListingResponse> getPendingListings(
            String username,
            int page,
            int size) {

        requireAdmin(username);

        if (page < 0 || size < 1 || size > 100) {

            throw new BusinessException(
                    "INVALID_PAGINATION",
                    "Invalid pagination parameters",
                    HttpStatus.BAD_REQUEST
            );
        }

        return PageResponse.from(
                listingRepository.findAllByStatus(
                        ListingStatus.PENDING_APPROVAL,
                        PageRequest.of(
                                page,
                                size,
                                Sort.by(Sort.Direction.ASC, "id")
                        )
                ).map(this::toResponse)
        );
    }

    @Transactional
    public MarketplaceDtos.ModerationListingResponse reviewListing(
            String username,
            Long listingId,
            MarketplaceDtos.ReviewListingRequest request) {

        UserEntity admin = requireAdmin(username);

        ListingEntity listing = listingRepository
                .findById(listingId)
                .orElseThrow(() ->
                        new BusinessException(
                                "LISTING_NOT_FOUND",
                                "Listing not found",
                                HttpStatus.NOT_FOUND
                        )
                );

        if (listing.getStatus() != ListingStatus.PENDING_APPROVAL) {

            throw new BusinessException(
                    "INVALID_LISTING_STATUS",
                    "Listing is not pending approval",
                    HttpStatus.CONFLICT
            );
        }

        if (!Objects.equals(
                listing.getVersion(),
                request.expectedVersion())) {

            throw new BusinessException(
                    "LISTING_VERSION_CHANGED",
                    "Listing has changed. Please review it again",
                    HttpStatus.CONFLICT
            );
        }

        String reason = request.reason() == null
                ? null
                : request.reason().trim();

        Long reviewedVersion = listing.getVersion();

        if (request.decision() == ReviewDecision.APPROVE) {

            validateListingEligibility(listing);

            listing.setStatus(ListingStatus.ACTIVE);

        } else {

            if (reason == null || reason.isBlank()) {

                throw new BusinessException(
                        "REJECTION_REASON_REQUIRED",
                        "Rejection reason is required",
                        HttpStatus.BAD_REQUEST
                );
            }

            listing.setStatus(ListingStatus.REJECTED);
        }

        ListingEntity savedListing =
                listingRepository.saveAndFlush(listing);

        listingReviewRepository.insertReview(
                savedListing.getId(),
                admin.getId(),
                request.decision(),
                reason,
                savedListing.getPrice(),
                reviewedVersion
        );

        return toResponse(savedListing);
    }

    private void validateListingEligibility(ListingEntity listing) {

        var seller = listing.getSeller();
        var product = listing.getProduct();
        var user = seller.getUser();

        boolean hasSellerRole = user.getRoles()
                .stream()
                .anyMatch(role -> role.getName() == RoleName.SELLER);

        if (seller.getStatus() != SellerStatus.ACTIVE
                || user.getStatus() != UserStatus.ACTIVE
                || !hasSellerRole
                || product.getStatus() != ProductStatus.ACTIVE
                || !product.getCategory().isActive()) {

            throw new BusinessException(
                    "LISTING_NOT_ELIGIBLE",
                    "Seller or product is no longer active",
                    HttpStatus.CONFLICT
            );
        }
    }

    private UserEntity requireAdmin(String username) {

        UserEntity user = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new BusinessException(
                                "ADMIN_ACCESS_DENIED",
                                "Admin access denied",
                                HttpStatus.FORBIDDEN
                        )
                );

        boolean isAdmin = user.getRoles()
                .stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN);

        if (!isAdmin || user.getStatus() != UserStatus.ACTIVE) {

            throw new BusinessException(
                    "ADMIN_ACCESS_DENIED",
                    "Admin access denied",
                    HttpStatus.FORBIDDEN
            );
        }

        return user;
    }

    private MarketplaceDtos.ModerationListingResponse toResponse(
            ListingEntity listing) {

        return new MarketplaceDtos.ModerationListingResponse(
                listing.getId(),
                listing.getSeller().getId(),
                listing.getSeller().getStoreName(),
                listing.getProduct().getId(),
                listing.getProduct().getName(),
                listing.getPrice(),
                listing.getStatus().name(),
                listing.getVersion()
        );
    }
}
