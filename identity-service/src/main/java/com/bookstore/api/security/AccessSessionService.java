package com.bookstore.api.security;

import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.repository.RevokedTokenRepository;
import com.bookstore.api.repository.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccessSessionService {
    private final JwtService jwt;
    private final RevokedTokenRepository revokedTokens;
    private final UserRepository users;

    public AccessSessionService(JwtService jwt, RevokedTokenRepository revokedTokens, UserRepository users) {
        this.jwt = jwt;
        this.revokedTokens = revokedTokens;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Optional<CurrentUser> authenticate(String token) {
        return jwt.parse(token, JwtService.TYPE_ACCESS)
                .filter(claims -> !revokedTokens.existsById(claims.id()))
                .map(JwtService.SessionClaims::user)
                .flatMap(user -> users.findById(user.id()))
                .filter(UserEntity::isActive)
                .map(user -> new CurrentUser(user.getId(), user.getEmail(), user.getRole()));
    }
}
