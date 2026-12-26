package com.barbearia.backend;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

@RestController
class LoginController {
    record Login(@NotBlank String usuario, @NotBlank String senha) {}

    private final UsuarioRepo repo;
    private final PasswordEncoder cripto;
    private final JwtEncoder encoder;

    LoginController(UsuarioRepo repo, PasswordEncoder cripto, JwtEncoder encoder) {
        this.repo = repo; this.cripto = cripto; this.encoder = encoder;
    }

    @PostMapping("/api/login")
    ResponseEntity<Map<String, String>> entrar(@Valid @RequestBody Login l) {
        var u = repo.findByLogin(l.usuario()).orElse(null);
        if (u == null || !cripto.matches(l.senha(), u.senha))
            return Erros.resposta(401, "Usuário ou senha incorretos.");
        var dados = JwtClaimsSet.builder().subject(u.login).claim("perfil", u.perfil)
                .expiresAt(Instant.now().plusSeconds(8 * 3600)).build();
        var token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), dados)).getTokenValue();
        return ResponseEntity.ok(Map.of("token", token, "perfil", u.perfil));
    }

    record Troca(@NotBlank String atual, @NotBlank @Size(min = 8, max = 72) String nova) {}

    // 400 e não 401: senha atual errada não deve encerrar a sessão
    @PutMapping("/api/minha-senha")
    ResponseEntity<?> trocarSenha(@Valid @RequestBody Troca t, Principal eu) {
        var u = repo.findByLogin(eu.getName()).orElseThrow();
        if (!cripto.matches(t.atual(), u.senha)) return Erros.resposta(400, "Senha atual incorreta.");
        u.senha = cripto.encode(t.nova());
        repo.save(u);
        return ResponseEntity.noContent().build();
    }
}

@RestController @RequestMapping("/api/usuarios")
class UsuarioController {
    record Novo(@NotBlank @Size(max = 50) String login, @NotBlank @Size(min = 8, max = 72) String senha,
                @NotNull @Pattern(regexp = "ADMIN|ATENDENTE") String perfil) {}
    record Dados(Long id, String login, String perfil) {}

    private final UsuarioRepo repo;
    private final PasswordEncoder cripto;

    UsuarioController(UsuarioRepo repo, PasswordEncoder cripto) { this.repo = repo; this.cripto = cripto; }

    @GetMapping
    List<Dados> listar() {
        return repo.findAll(Sort.by("login")).stream().map(u -> new Dados(u.id, u.login, u.perfil)).toList();
    }

    @PostMapping
    Dados criar(@Valid @RequestBody Novo n) {
        var u = new Usuario();
        u.login = n.login();
        u.senha = cripto.encode(n.senha());
        u.perfil = n.perfil();
        repo.save(u);
        return new Dados(u.id, u.login, u.perfil);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<?> excluir(@PathVariable Long id, Principal atual) {
        var u = repo.findById(id).orElseThrow();
        if (u.login.equals(atual.getName()))
            return Erros.resposta(409, "Você não pode excluir o próprio usuário.");
        repo.delete(u);
        return ResponseEntity.noContent().build();
    }
}
