package com.nearme.api.service;

import com.nearme.api.dto.AuthRequest;
import com.nearme.api.dto.AuthResponse;
import com.nearme.api.dto.RegisterRequest;
import com.nearme.api.entity.Profile;
import com.nearme.api.entity.UserAccount;
import com.nearme.api.exception.ApiException;
import com.nearme.api.repository.ProfileRepository;
import com.nearme.api.repository.UserAccountRepository;
import com.nearme.api.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ProfileService profileService;

    public AuthService(
            UserAccountRepository userAccountRepository,
            ProfileRepository profileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            ProfileService profileService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.profileService = profileService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userAccountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        UserAccount user = new UserAccount(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                "USER"
        );
        user = userAccountRepository.save(user);

        Profile profile = new Profile(user, request.displayName().trim());
        profile.setBio(request.bio() == null ? "" : request.bio().trim());
        profile.setOnline(true);
        profile.setLastSeenAt(Instant.now());
        profile = profileRepository.save(profile);

        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), profileService.toResponse(profile));
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        Profile profile = profileRepository.findByUserEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));

        profile.setOnline(true);
        profile.setLastSeenAt(Instant.now());
        profile = profileRepository.save(profile);

        String token = jwtService.generateToken(profile.getUser().getEmail());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), profileService.toResponse(profile));
    }
}
