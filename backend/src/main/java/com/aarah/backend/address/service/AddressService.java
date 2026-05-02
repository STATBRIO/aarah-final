package com.aarah.backend.address.service;

import com.aarah.backend.address.dto.AddressRequest;
import com.aarah.backend.address.dto.AddressResponse;
import com.aarah.backend.address.entity.Address;
import com.aarah.backend.address.mapper.AddressMapper;
import com.aarah.backend.address.repository.AddressRepository;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service class responsible for managing user addresses.
 *
 * <p>
 * This class contains business logic related to:
 * - creating addresses
 * - retrieving user addresses
 * - updating addresses
 * - deleting addresses
 * - managing default address behavior
 * </p>
 *
 * <p>
 * All address operations are scoped to the currently authenticated user.
 * </p>
 */
@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    /**
     * Constructor-based dependency injection.
     *
     * @param addressRepository repository used for address persistence
     * @param userRepository repository used to fetch user entity
     */
    public AddressService(AddressRepository addressRepository,
                          UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    /**
     * Creates a new address for a user.
     *
     * @param request address request payload
     * @param user authenticated user id
     * @return saved address response
     */
    @Transactional
    public AddressResponse createAddress(AddressRequest request, User user) {

        Address address = AddressMapper.toEntity(request);

        address.setUser(user);
        address.setCreatedAt(LocalDateTime.now());
        address.setUpdatedAt(LocalDateTime.now());

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            removeExistingDefaultAddress(user.getId());
            address.setIsDefault(true);
        }

        Address savedAddress = addressRepository.save(address);

        return AddressMapper.toResponse(savedAddress);
    }

    /**
     * Retrieves all addresses belonging to the given user.
     *
     * @param user authenticated user id
     * @return list of address responses
     */
    public List<AddressResponse> getUserAddresses(User user) {

        List<Address> addresses = addressRepository.findByUserId(user.getId());

        List<AddressResponse> responses = new ArrayList<>();

        for (Address address : addresses) {
            responses.add(AddressMapper.toResponse(address));
        }

        return responses;
    }

    /**
     * Updates an existing address.
     *
     * @param addressId id of address to update
     * @param request updated address data
     * @param userId authenticated user id
     * @return updated address response
     */
    @Transactional
    public AddressResponse updateAddress(Long addressId,
                                         AddressRequest request,
                                         Long userId) {

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));

        validateOwnership(address, userId);

        address.setFirstName(request.getFirstName());
        address.setLastName(request.getLastName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());

        address.setUpdatedAt(LocalDateTime.now());

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            removeExistingDefaultAddress(userId);
            address.setIsDefault(true);
        }

        Address updatedAddress = addressRepository.save(address);

        return AddressMapper.toResponse(updatedAddress);
    }

    /**
     * Deletes an address owned by the user.
     *
     * @param addressId address id
     * @param userId authenticated user id
     */
    @Transactional
    public void deleteAddress(Long addressId, Long userId) {

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));

        validateOwnership(address, userId);

        addressRepository.delete(address);
    }

    /**
     * Removes existing default address for the user.
     *
     * <p>
     * Ensures that only one address remains default.
     * </p>
     *
     * @param userId user id
     */
    private void removeExistingDefaultAddress(Long userId) {

        Optional<Address> defaultAddress =
                addressRepository.findByUserIdAndIsDefaultTrue(userId);

        if (defaultAddress.isPresent()) {

            Address existingDefault = defaultAddress.get();
            existingDefault.setIsDefault(false);

            addressRepository.save(existingDefault);
        }
    }

    /**
     * Validates that the address belongs to the current user.
     *
     * @param address address entity
     * @param userId authenticated user id
     */
    private void validateOwnership(Address address, Long userId) {

        if (!address.getUser().getId().equals(userId)) {
            throw new RuntimeException("Access denied for this address");
        }
    }
}