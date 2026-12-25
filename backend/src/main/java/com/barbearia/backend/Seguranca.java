package com.barbearia.backend;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;

@Configuration
class Seguranca {
    @Bean
    SecretKey chave(@Value("${app.jwt.segredo}") String segredo) {
        var bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32)
            throw new IllegalStateException("app.jwt.segredo precisa ter pelo menos 32 caracteres.");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder decoder(SecretKey chave) {
        return NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder encoder(SecretKey chave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave));
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/api/login", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .build();
    }
}

@RestController
class LoginController {
    record Login(@NotBlank String usuario, @NotBlank String senha) {}

    private final JwtEncoder encoder;
    @Value("${app.admin.usuario}") String usuario;
    @Value("${app.admin.senha}") String senha;

    LoginController(JwtEncoder encoder) { this.encoder = encoder; }

    private static boolean igual(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/api/login")
    ResponseEntity<Map<String, String>> entrar(@Valid @RequestBody Login l) {
        if (!(igual(usuario, l.usuario()) & igual(senha, l.senha())))
            return ResponseEntity.status(401).body(Map.of("erro", "Usuário ou senha incorretos."));
        var dados = JwtClaimsSet.builder().subject(usuario)
                .expiresAt(Instant.now().plusSeconds(8 * 3600)).build();
        var token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), dados)).getTokenValue();
        return ResponseEntity.ok(Map.of("token", token));
    }
}
