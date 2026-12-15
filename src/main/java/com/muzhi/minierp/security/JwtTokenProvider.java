package com.muzhi.minierp.security;

import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.RedisKey;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParserBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties properties;

    private final RedisTemplate<String, User> redisTemplate;


    public String createToken(UserPrincipal currentUser) {
        Objects.requireNonNull(currentUser, "currentUser must not be null");

        Instant now = Instant.now();
        Instant expireAt = now.plus(properties.getExpireMinutes(), ChronoUnit.MINUTES);

        JwtBuilder jwtBuilder = Jwts.builder()
                .subject(currentUser.getUsername())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expireAt))
                .claim("userId", currentUser.getId())
                .claim("userNo", currentUser.getUserNo())
                .claim("roleCode", currentUser.getRoleCode())
                .claim("tokenType", currentUser.getTokenType())
                .signWith(this.getSigningKey());

        if (StringUtils.hasText(properties.getIssuer())) {
            jwtBuilder.issuer(properties.getIssuer());
        }

        return jwtBuilder.compact();
    }

    public boolean validateToken(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        try {
            this.parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public Authentication getAuthentication(String token) {
        UserPrincipal currentUser = this.loadLoginUser(token);
        return new UsernamePasswordAuthenticationToken(
                currentUser,
                null,
                currentUser.getAuthorities()
        );
    }

    public UserPrincipal loadLoginUser(String token) {
        Claims claims = this.parseClaims(token);
        String roleCode = this.getStringClaim(claims, "roleCode");

        RedisKey.User key = RedisKey.User.USERINFO;
        User user = redisTemplate.opsForValue().get(key.getKey(claims.getSubject()));
        Long userId = this.getLongClaim(claims, "userId");
        if (user == null || userId == null || !userId.equals(user.getId())
                || roleCode == null || !roleCode.equals(user.getRoleCode())) {
            throw new BadCredentialsException("http.status.unauthorized");
        }
        List<GrantedAuthority> authorities = AuthorityUtils.createAuthorityList(user.getPermissionCodes());
        UserPrincipal currentUser = new UserPrincipal(
                claims.getSubject(),
                "",
                true,
                authorities
        );
        currentUser.setId(userId);
        currentUser.setUserNo(this.getStringClaim(claims, "userNo"));
        currentUser.setTokenType(this.getStringClaim(claims, "tokenType"));
        currentUser.setRoleCode(roleCode);
        currentUser.setRealName(user.getRealName());
        currentUser.setRoles(user.getRoles());
        if (DefaultRoleEnum.SALES.getRoleCode().equals(roleCode)) {
            currentUser.setSalespersonIdentity(user.getSalespersonIdentity());
        }
        if (DefaultRoleEnum.AGENT.getRoleCode().equals(roleCode)) {
            currentUser.setAgentIdentity(user.getAgentIdentity());
        }
        return currentUser;
    }

    private SecretKey getSigningKey() {
        if (!StringUtils.hasText(properties.getSecret())) {
            throw new IllegalStateException("security.jwt.secret must not be blank");
        }
        return Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    private Claims parseClaims(String token) {
        JwtParserBuilder parserBuilder = Jwts.parser()
                .verifyWith(this.getSigningKey());

        if (StringUtils.hasText(properties.getIssuer())) {
            parserBuilder.requireIssuer(properties.getIssuer());
        }

        return parserBuilder
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private String getStringClaim(Claims claims, String name) {
        Object value = claims.get(name);
        return value == null ? null : value.toString();
    }

    private Long getLongClaim(Claims claims, String name) {
        Object value = claims.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            return Long.valueOf(text);
        }
        return null;
    }

}
