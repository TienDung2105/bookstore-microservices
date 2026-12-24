package com.bookstore.api.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class InternalKeyFilter extends OncePerRequestFilter {
  private final InternalHttp internal;
  private final ObjectMapper json;

  public InternalKeyFilter(InternalHttp internal, ObjectMapper json) {
    this.internal = internal;
    this.json = json;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    if (req.getServletPath().startsWith("/internal/")) {
      try {
        internal.requireKey(req.getHeader(InternalHttp.HEADER));
      } catch (ApiException e) {
        res.setStatus(403);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        json.writeValue(res.getWriter(), ApiResponse.error(e.getMessage(), null));
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
