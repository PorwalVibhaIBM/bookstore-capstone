package com.bookstore.service;

import com.bookstore.domain.Address;
import com.bookstore.dto.Dtos.AddressRequest;
import com.bookstore.dto.Dtos.AddressResponse;
import com.bookstore.repo.AddressRepository;
import com.bookstore.repo.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddressService {

    private final AddressRepository addresses;
    private final UserRepository users;

    public AddressService(AddressRepository addresses, UserRepository users) {
        this.addresses = addresses;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long userId) {
        return addresses.findByUserIdOrderByIdDesc(userId).stream().map(AddressResponse::from).toList();
    }

    @Transactional
    public AddressResponse create(Long userId, AddressRequest r) {
        Address a = new Address(users.getReferenceById(userId), r.fullName().trim(), r.line1().trim(),
                r.line2() == null || r.line2().isBlank() ? null : r.line2().trim(), r.city().trim(),
                r.state().trim(), r.postalCode().trim(), r.country().trim());
        return AddressResponse.from(addresses.save(a));
    }
}
