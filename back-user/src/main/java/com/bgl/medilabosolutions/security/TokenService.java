package com.bgl.medilabosolutions.security;


import com.bgl.medilabosolutions.dto.UserTokenDto;
import com.bgl.medilabosolutions.entities.UserEntity;
import com.bgl.medilabosolutions.exceptions.UserNotFoundException;
import com.bgl.medilabosolutions.repositories.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;


@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final UserRepository userRepository;

    public TokenService(JwtEncoder encoder, UserRepository userRepository) {
        this.encoder = encoder;
        this.userRepository = userRepository;
    }

    @Value("${jwt.refresh-secret}")
    private String refreshSecret;
    @Value("${jwt.access-ttl-minutes}")
    private long accessTtl;
    @Value("${jwt.refresh-ttl-days}")
    private long refreshTtl;

    public String generateToken(Authentication auth) {
        UserEntity user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + auth.getName()));

        List<String> roles = auth.getAuthorities().stream()
                .map(a -> Objects.requireNonNull(a.getAuthority()).replace("ROLE_", ""))
                .toList();

        return buildAccess(user.getId(), user.getEmail(), roles);
    }

    private String buildAccess(Long id, String email, List<String> roles) {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(id))
                .claim("email", email)
                .issuedAt(now)
                .expiresAt(now.plus(accessTtl, ChronoUnit.MINUTES))
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private SecretKey refreshKey() {
        return new SecretKeySpec(refreshSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String generateRefreshToken(Authentication auth) {
        UserEntity user = userRepository.findByEmail(auth.getName())
                            .orElseThrow(() -> new UserNotFoundException("User not found with email: " + auth.getName()));
        Instant now = Instant.now();

        List<String> roles = auth.getAuthorities().stream()
                .map(a -> Objects.requireNonNull(a.getAuthority()).replace("ROLE_", ""))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("roles", roles)
                .issuedAt(now)
                .expiresAt(now.plus(refreshTtl, ChronoUnit.DAYS))
                .build();
        var enc = new NimbusJwtEncoder(new ImmutableSecret<>(refreshKey()));
        return enc.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public String refresh(String refreshToken) {
        Jwt jwt = NimbusJwtDecoder.withSecretKey(refreshKey())
                .macAlgorithm(MacAlgorithm.HS256).build().decode(refreshToken); // lève JwtException si expiré ou invalide
        return buildAccess(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("email"), jwt.getClaimAsStringList("roles"));
    }
}