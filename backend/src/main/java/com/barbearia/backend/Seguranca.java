package com.barbearia.backend;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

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
    PasswordEncoder cripto() {
        return new BCryptPasswordEncoder();
    }

    // Cria o primeiro administrador somente quando não existe nenhum usuário
    @Bean
    ApplicationRunner primeiroAdmin(UsuarioRepo repo, PasswordEncoder cripto,
            @Value("${app.admin.usuario}") String login, @Value("${app.admin.senha}") String senha) {
        return args -> {
            if (repo.count() > 0) return;
            var u = new Usuario();
            u.login = login;
            u.senha = cripto.encode(senha);
            u.perfil = "ADMIN";
            repo.save(u);
        };
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        var permissoes = new JwtGrantedAuthoritiesConverter();
        permissoes.setAuthoritiesClaimName("perfil");
        permissoes.setAuthorityPrefix("ROLE_");
        var conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(permissoes);

        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/login", "/error").permitAll()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/barbeiros/**", "/api/servicos/**").authenticated()
                        .requestMatchers("/api/barbeiros/**", "/api/servicos/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(conversor)))
                .build();
    }
}
