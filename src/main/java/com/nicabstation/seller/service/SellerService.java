package com.nicabstation.seller.service;

import com.nicabstation.catalog.entity.ProductEntity;
import com.nicabstation.catalog.enums.ProductStatus;
import com.nicabstation.catalog.repository.ProductRepository;
import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.SellerDtos;
import com.nicabstation.seller.entity.ListingEntity;
import com.nicabstation.seller.entity.SellerEntity;
import com.nicabstation.seller.enums.ListingStatus;
import com.nicabstation.seller.enums.SellerStatus;
import com.nicabstation.seller.repository.ListingRepository;
import com.nicabstation.seller.repository.SellerRepository;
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

@Service
@PreAuthorize("hasRole('SELLER')")
public class SellerService {

    @Autowired
    UserRepository userRepository;
    @Autowired
    SellerRepository sellerRepository;
    @Autowired
    ProductRepository productRepository;
    @Autowired
    ListingRepository listingRepository;


    @Transactional
    public SellerDtos.SellerResponse createProfile(
            String username,
            SellerDtos.CreateSellerRequest request) {

        UserEntity user = requireSellerUser(username);

        if (sellerRepository.existsByUser_Id(user.getId())) {

            throw new BusinessException(
                    "SELLER_ALREADY_EXISTS",
                    "Seller profile already exists",
                    HttpStatus.CONFLICT
            );
        }

        if (sellerRepository.existsBySlug(request.slug())) {

            throw new BusinessException(
                    "STORE_SLUG_ALREADY_EXISTS",
                    "Store slug already exists",
                    HttpStatus.CONFLICT
            );
        }

        SellerEntity seller = new SellerEntity();

        seller.setUser(user);
        seller.setStoreName(request.storeName().trim());
        seller.setSlug(request.slug());
        seller.setDescription(request.description().trim());
        seller.setStatus(SellerStatus.ACTIVE);

        return toSellerResponse(
                sellerRepository.saveAndFlush(seller)
        );
    }

    @Transactional(readOnly = true)
    public SellerDtos.SellerResponse getProfile(String username) {

        return toSellerResponse(
                findSellerProfile(username)
        );
    }

    @Transactional
    public SellerDtos.ListingResponse createListing(
            String username,
            SellerDtos.CreateListingRequest request) {

        SellerEntity seller = requireActiveSeller(username);

        ProductEntity product = productRepository
                .findById(request.productId())
                .filter(p -> p.getStatus() == ProductStatus.ACTIVE)
                .filter(p -> p.getCategory().isActive())
                .orElseThrow(() ->
                        new BusinessException(
                                "PRODUCT_NOT_FOUND",
                                "Active product not found",
                                HttpStatus.NOT_FOUND
                        )
                );

        if (listingRepository.existsBySeller_IdAndProduct_Id(
                seller.getId(),
                product.getId())) {

            throw new BusinessException(
                    "LISTING_ALREADY_EXISTS",
                    "Listing already exists for this product",
                    HttpStatus.CONFLICT
            );
        }

        ListingEntity listing = new ListingEntity();

        listing.setSeller(seller);
        listing.setProduct(product);
        listing.setPrice(request.price());
        listing.setCurrency("IDR");
        listing.setStatus(ListingStatus.PENDING_APPROVAL);

        return toListingResponse(
                listingRepository.saveAndFlush(listing)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerDtos.ListingResponse> getMyListings(
            String username,
            int page,
            int size) {

        SellerEntity seller = findSellerProfile(username);

        if (page < 0 || size < 1 || size > 100) {

            throw new BusinessException(
                    "INVALID_PAGINATION",
                    "Invalid pagination parameters",
                    HttpStatus.BAD_REQUEST
            );
        }

        var listings = listingRepository.findAllBySeller_Id(
                seller.getId(),
                PageRequest.of(
                        page,
                        size,
                        Sort.by(Sort.Direction.DESC, "id")
                )
        );

        return PageResponse.from(
                listings.map(this::toListingResponse)
        );
    }

    @Transactional
    public SellerDtos.ListingResponse updatePrice(
            String username,
            Long listingId,
            SellerDtos.UpdatePriceRequest request) {

        SellerEntity seller = requireActiveSeller(username);

        ListingEntity listing = listingRepository
                .findByIdAndSeller_Id(
                        listingId,
                        seller.getId()
                )
                .orElseThrow(() ->
                        new BusinessException(
                                "LISTING_NOT_FOUND",
                                "Listing not found",
                                HttpStatus.NOT_FOUND
                        )
                );

        if (listing.getStatus() == ListingStatus.INACTIVE) {

            throw new BusinessException(
                    "LISTING_INACTIVE",
                    "Inactive listing cannot be updated",
                    HttpStatus.CONFLICT
            );
        }

        if (listing.getPrice().compareTo(request.price()) != 0) {

            listing.setPrice(request.price());

            listing.setStatus(ListingStatus.PENDING_APPROVAL);
        }

        return toListingResponse(
                listingRepository.saveAndFlush(listing)
        );
    }

    private UserEntity requireSellerUser(String username) {

        UserEntity user = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new BusinessException(
                                "USER_NOT_FOUND",
                                "User not found",
                                HttpStatus.FORBIDDEN
                        )
                );

        boolean hasSellerRole = user.getRoles()
                .stream()
                .anyMatch(role -> role.getName() == RoleName.SELLER);

        if (user.getStatus() != UserStatus.ACTIVE || !hasSellerRole) {

            throw new BusinessException(
                    "SELLER_ACCESS_DENIED",
                    "Seller access denied",
                    HttpStatus.FORBIDDEN
            );
        }

        return user;
    }

    private SellerEntity findSellerProfile(String username) {

        UserEntity user = requireSellerUser(username);

        return sellerRepository
                .findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new BusinessException(
                                "SELLER_NOT_FOUND",
                                "Seller profile not found",
                                HttpStatus.NOT_FOUND
                        )
                );
    }

    private SellerEntity requireActiveSeller(String username) {

        SellerEntity seller = findSellerProfile(username);

        if (seller.getStatus() != SellerStatus.ACTIVE) {

            throw new BusinessException(
                    "SELLER_NOT_ACTIVE",
                    "Seller profile must be active",
                    HttpStatus.FORBIDDEN
            );
        }

        return seller;
    }

    private SellerDtos.SellerResponse toSellerResponse(SellerEntity seller) {

        return new SellerDtos.SellerResponse(
                seller.getId(),
                seller.getUser().getId(),
                seller.getStoreName(),
                seller.getSlug(),
                seller.getDescription(),
                seller.getStatus().name()
        );
    }

    private SellerDtos.ListingResponse toListingResponse(ListingEntity listing) {

        return new SellerDtos.ListingResponse(
                listing.getId(),
                listing.getSeller().getId(),
                listing.getProduct().getId(),
                listing.getProduct().getName(),
                listing.getPrice(),
                listing.getCurrency(),
                listing.getStatus().name()
        );
    }
}