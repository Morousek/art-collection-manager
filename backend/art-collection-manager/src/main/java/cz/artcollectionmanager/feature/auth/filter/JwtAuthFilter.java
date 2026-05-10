package cz.artcollectionmanager.feature.auth.filter;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.auth.provider.AccessTokenClaims;
import cz.artcollectionmanager.feature.auth.provider.CookieProvider;
import cz.artcollectionmanager.feature.auth.provider.JwtTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final CookieProvider cookieProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String token = cookieProvider.extractAccessToken(request).orElse(null);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            if (jwtTokenProvider.isValid(token)) {
                AccessTokenClaims claims = jwtTokenProvider.extractClaims(token);
                TenantContext.set(claims.organizationId());
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                claims.userId(),
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + claims.role()))
                        );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } finally {
            filterChain.doFilter(request, response);
            // Must clear ThreadLocal — server threads are reused and without this
            // the next request on the same thread would inherit the previous tenant's ID.
            TenantContext.clear();
        }
    }
}
