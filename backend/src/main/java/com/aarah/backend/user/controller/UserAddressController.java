package com.aarah.backend.user.controller;

import com.aarah.backend.address.dto.AddressRequest;
import com.aarah.backend.address.dto.AddressResponse;
import com.aarah.backend.address.service.AddressService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD for delivery addresses of the logged-in user.
 */
@RestController
@RequestMapping("/api/user/addresses")
public class UserAddressController {

    private final AddressService addressService;
    private final UserRepository userRepository;

    public UserAddressController(AddressService addressService, UserRepository userRepository) {
        this.addressService = addressService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<AddressResponse> create(@RequestBody AddressRequest request, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(addressService.createAddress(request, user));
    }

    @GetMapping
    public List<AddressResponse> list(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return addressService.getUserAddresses(user);
    }

    @PutMapping("/{id}")
    public AddressResponse update(@PathVariable Long id,
                                  @RequestBody AddressRequest request,
                                  Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return addressService.updateAddress(id, request, user.getId());
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        addressService.deleteAddress(id, user.getId());
    }
}
