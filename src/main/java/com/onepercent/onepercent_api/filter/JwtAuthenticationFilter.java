package com.onepercent.onepercent_api.filter;

import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.repository.UserRepository;
import com.onepercent.onepercent_api.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        System.out.println("JWT Filter running for: " + request.getRequestURI());

        // step 1: read the authorization header
        String authHeader = request.getHeader("Authorization");

        // step 2: check that the auth header is not null and starts with "Bearer "
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // step 3: extract the token from auth header
        String token = authHeader.substring(7);

        // step 4: validate token
        System.out.println("Token: " + token);
        System.out.println("Is valid: " + jwtService.isTokenValid(token));
        if (!jwtService.isTokenValid(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        // step 5: extract the email
        String email = jwtService.extractEmail(token);
        System.out.println("Email extracted: " + email);

        // step 6: get the user
        User user = userRepository.findByEmail(email).orElse(null);
        System.out.println("User found: " + (user != null));

        if (user == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // step 7: Create a UsernamePasswordAuthenticationToken with that user
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

        // step 8: check and store UsernamePasswordAuthenticationToken in a SecurityContextHolder
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(usernamePasswordAuthenticationToken);
        SecurityContextHolder.setContext(context);

        // step 9: Call filterChain.doFilter() to pass the request along
        filterChain.doFilter(request, response);
    }
}
