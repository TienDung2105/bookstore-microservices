package com.bookstore.api.internal;

import com.bookstore.api.common.InternalDtos.Account;
import com.bookstore.api.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class IdentityDirectoryService {
    private final UserRepository users;

    public IdentityDirectoryService(UserRepository users) {
        this.users = users;
    }

    public List<Account> accounts(List<Long> ids) {
        return users.findAllById(ids).stream()
                .map(user -> new Account(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(), user.getAddress()))
                .toList();
    }

    public long customerCount(Instant from, Instant to) {
        return users.countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan("CUSTOMER", from, to);
    }
}
