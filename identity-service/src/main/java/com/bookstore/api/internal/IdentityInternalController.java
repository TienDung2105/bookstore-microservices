package com.bookstore.api.internal;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.InternalDtos.Account;
import com.bookstore.api.common.InternalDtos.AccountIds;
import com.bookstore.api.common.InternalDtos.Count;
import com.bookstore.api.common.InternalHttp;
import com.bookstore.api.security.AccessSessionService;
import com.bookstore.api.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal")
public class IdentityInternalController {
    private final InternalHttp internal;
    private final AccessSessionService sessions;
    private final IdentityDirectoryService directory;

    public IdentityInternalController(InternalHttp internal, AccessSessionService sessions,
                                      IdentityDirectoryService directory) {
        this.internal = internal;
        this.sessions = sessions;
        this.directory = directory;
    }

    @GetMapping("/session")
    CurrentUser session(@RequestHeader(value = InternalHttp.HEADER, required = false) String key,
                        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        internal.requireKey(key);
        if (!authorization.startsWith("Bearer ")) {
            throw ApiException.unauthorized("Vui lòng đăng nhập");
        }
        return sessions.authenticate(authorization.substring(7))
                .orElseThrow(() -> ApiException.unauthorized("Phiên đăng nhập không hợp lệ"));
    }

    @PostMapping("/accounts")
    List<Account> accounts(@RequestHeader(value = InternalHttp.HEADER, required = false) String key,
                           @RequestBody AccountIds request) {
        internal.requireKey(key);
        if (request.ids() == null || request.ids().size() > 100 || request.ids().stream().anyMatch(Objects::isNull)) {
            throw ApiException.badRequest("Danh sách tài khoản không hợp lệ");
        }
        return directory.accounts(request.ids());
    }

    @GetMapping("/customers/count")
    Count customerCount(@RequestHeader(value = InternalHttp.HEADER, required = false) String key,
                        @RequestParam Instant from, @RequestParam Instant to) {
        internal.requireKey(key);
        return new Count(directory.customerCount(from, to));
    }
}
