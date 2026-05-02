package com.aarah.backend.address.mapper;

import com.aarah.backend.address.dto.AddressRequest;
import com.aarah.backend.address.dto.AddressResponse;
import com.aarah.backend.address.entity.Address;

/**
 * Utility class responsible for converting between
 * Address entities and Address DTOs.
 *
 * <p>
 * This class prevents exposing entity structures directly
 * to API consumers and keeps controller/service layers clean.
 * </p>
 *
 * Conversions supported:
 *
 * AddressRequest  → Address Entity
 * Address Entity  → AddressResponse
 */
public final class AddressMapper {

    /**
     * Private constructor to prevent instantiation.
     */
    private AddressMapper() {
    }

    /**
     * Converts AddressRequest DTO to Address entity.
     *
     * @param request address request payload received from client
     * @return Address entity populated with request data
     */
    public static Address toEntity(AddressRequest request) {

        if (request == null) {
            return null;
        }

        Address address = new Address();

        address.setFirstName(request.getFirstName());
        address.setLastName(request.getLastName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setIsDefault(request.getIsDefault());

        return address;
    }

    /**
     * Converts Address entity to AddressResponse DTO.
     *
     * @param address address entity
     * @return AddressResponse DTO
     */
    public static AddressResponse toResponse(Address address) {

        if (address == null) {
            return null;
        }

        AddressResponse response = new AddressResponse();

        response.setId(address.getId());
        response.setFirstName(address.getFirstName());
        response.setLastName(address.getLastName());
        response.setPhone(address.getPhone());
        response.setAddressLine1(address.getAddressLine1());
        response.setAddressLine2(address.getAddressLine2());
        response.setCity(address.getCity());
        response.setState(address.getState());
        response.setPostalCode(address.getPostalCode());
        response.setCountry(address.getCountry());
        response.setIsDefault(address.getIsDefault());

        return response;
    }
}