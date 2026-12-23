package com.shopsphere.controller;

import com.shopsphere.entity.Address;
import com.shopsphere.entity.User;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.AddressRepository;
import com.shopsphere.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressController(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId())
                .stream().map(this::toMap).toList());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(Authentication auth, @RequestBody Address addr) {
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        addr.setId(null);
        addr.setUser(user);
        Address saved = addressRepository.save(addr);
        return ResponseEntity.ok(toMap(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(Authentication auth, @PathVariable Long id) {
        Address addr = addressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        if (!addr.getUser().getEmail().equalsIgnoreCase(auth.getName())) {
            throw new BadRequestException("Cannot delete another user's address");
        }
        addressRepository.delete(addr);
        return ResponseEntity.ok(Map.of("message", "Address removed"));
    }

    private Map<String, Object> toMap(Address a) {
        return Map.of(
                "id", a.getId(),
                "recipientName", a.getRecipientName(),
                "phone", a.getPhone(),
                "streetLine", a.getStreetLine(),
                "city", a.getCity(),
                "state", a.getState(),
                "postalCode", a.getPostalCode(),
                "country", a.getCountry(),
                "isDefault", a.isDefault(),
                "formatted", a.formatFull()
        );
    }
}
