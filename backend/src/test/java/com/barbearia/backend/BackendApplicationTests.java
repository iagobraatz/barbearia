package com.barbearia.backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Usa um banco separado, porque os dados são apagados antes de cada teste
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/barbearia_teste",
        "app.admin.usuario=teste", "app.admin.senha=teste123",
        "app.jwt.segredo=segredo-usado-somente-nos-testes-automaticos"})
@AutoConfigureMockMvc
class BackendApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired AgendamentoRepo agendamentos;
    @Autowired ClienteRepo clientes;
    @Autowired BarbeiroRepo barbeiros;
    @Autowired ServicoRepo servicos;
    @Autowired UsuarioRepo usuarios;

    // Sempre a próxima segunda, para os testes não caírem em um domingo
    private final LocalDate segunda = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    private String corpo;

    @BeforeEach
    void preparar() {
        agendamentos.deleteAll();
        clientes.deleteAll();
        barbeiros.deleteAll();
        servicos.deleteAll();

        var cliente = new Cliente();
        cliente.nome = "Cliente";
        var barbeiro = new Barbeiro();
        barbeiro.nome = "Barbeiro";
        var servico = new Servico();
        servico.nome = "Corte";
        servico.preco = BigDecimal.TEN;
        servico.duracaoMinutos = 30;

        corpo = """
                {"clienteId":%d,"barbeiroId":%d,"servicoId":%d,"inicio":"%sT%%s:00"}"""
                .formatted(clientes.save(cliente).id, barbeiros.save(barbeiro).id,
                        servicos.save(servico).id, segunda);
    }

    private int status(MockHttpServletRequestBuilder pedido) throws Exception {
        return mvc.perform(pedido).andReturn().getResponse().getStatus();
    }

    private int agendar(String hora) throws Exception {
        return status(post("/api/agendamentos").with(jwt())
                .contentType(MediaType.APPLICATION_JSON).content(corpo.formatted(hora)));
    }

    private int login(String senha) throws Exception {
        return status(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"teste\",\"senha\":\"" + senha + "\"}"));
    }

    @Test
    void respeitaOExpediente() throws Exception {
        assertEquals(400, agendar("08:45"));
        assertEquals(400, agendar("18:45"));
        assertEquals(200, agendar("18:30"));
    }

    @Test
    void reagendaSemSobrepor() throws Exception {
        assertEquals(200, agendar("10:00"));
        var caminho = "/api/agendamentos/" + agendamentos.findAll().getFirst().id;
        assertEquals(200, agendar("11:00"));
        assertEquals(409, status(put(caminho).with(jwt())
                .contentType(MediaType.APPLICATION_JSON).content(corpo.formatted("11:15"))));
        assertEquals(200, status(put(caminho).with(jwt())
                .contentType(MediaType.APPLICATION_JSON).content(corpo.formatted("10:15"))));
    }

    @Test
    void listaSomenteHorariosLivres() throws Exception {
        assertEquals(200, agendar("10:00"));
        var livres = mvc.perform(get("/api/agendamentos/horarios").with(jwt())
                        .param("dia", segunda.toString())
                        .param("barbeiroId", "" + barbeiros.findAll().getFirst().id)
                        .param("servicoId", "" + servicos.findAll().getFirst().id))
                .andReturn().getResponse().getContentAsString();
        assertTrue(livres.contains("09:30"));
        assertFalse(livres.contains("09:45"));
        assertTrue(livres.contains("10:30"));
    }

    @Test
    void somenteAdminAlteraBarbeiros() throws Exception {
        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        var novo = post("/api/barbeiros").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Novo\"}");
        assertEquals(403, status(novo.with(jwt())));
        assertEquals(200, status(novo.with(admin)));
        assertEquals(200, status(get("/api/barbeiros").with(jwt())));
    }

    @Test
    void tokenDoAdminLiberaUsuarios() throws Exception {
        var resposta = mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"teste\",\"senha\":\"teste123\"}"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(resposta, "$.token");
        assertEquals(200, status(get("/api/usuarios").header("Authorization", "Bearer " + token)));
        assertEquals(403, status(get("/api/usuarios").with(jwt())));
    }

    private String horarios(LocalDate dia, String ignorar) throws Exception {
        return mvc.perform(get("/api/agendamentos/horarios").with(jwt())
                        .param("dia", dia.toString()).param("ignorar", ignorar)
                        .param("barbeiroId", "" + barbeiros.findAll().getFirst().id)
                        .param("servicoId", "" + servicos.findAll().getFirst().id))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void reajusteNaoMudaPrecoJaAgendado() throws Exception {
        assertEquals(200, agendar("10:00"));
        var servico = servicos.findAll().getFirst();
        servico.preco = new BigDecimal("99.00");
        servicos.save(servico);
        var caminho = "/api/agendamentos/" + agendamentos.findAll().getFirst().id;
        assertEquals(200, status(put(caminho).with(jwt())
                .contentType(MediaType.APPLICATION_JSON).content(corpo.formatted("11:00"))));
        assertEquals(0, BigDecimal.TEN.compareTo(agendamentos.findAll().getFirst().precoCobrado));
    }

    @Test
    void horariosConsideramReagendamentoEDomingo() throws Exception {
        assertEquals(200, agendar("10:00"));
        var id = "" + agendamentos.findAll().getFirst().id;
        assertFalse(horarios(segunda, "").contains("10:00"));
        assertTrue(horarios(segunda, id).contains("10:00"));
        assertEquals("[]", horarios(segunda.minusDays(1), ""));
    }

    @Test
    void protegeOProprioUsuario() throws Exception {
        var eu = jwt().jwt(j -> j.subject("teste")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        var id = usuarios.findByLogin("teste").orElseThrow().id;
        assertEquals(409, status(delete("/api/usuarios/" + id).with(eu)));
        assertEquals(400, status(put("/api/minha-senha").with(eu).contentType(MediaType.APPLICATION_JSON)
                .content("{\"atual\":\"errada00\",\"nova\":\"outrasenha1\"}")));
    }

    @Test
    void protegeAApi() throws Exception {
        assertEquals(200, login("teste123"));
        assertEquals(401, login("errada"));
        assertEquals(401, status(get("/api/clientes")));
    }

    @Test
    void recusaHorarioSobreposto() throws Exception {
        assertEquals(200, agendar("10:00"));
        assertEquals(409, agendar("10:15"));
        assertEquals(200, agendar("10:30"));
    }

    @Test
    void cancelarLiberaOHorario() throws Exception {
        assertEquals(200, agendar("10:00"));
        var id = agendamentos.findAll().getFirst().id;
        var cancelar = "/api/agendamentos/" + id + "/CANCELADO";

        assertEquals(200, status(patch(cancelar).with(jwt())));
        assertEquals(409, status(patch(cancelar).with(jwt())));
        assertEquals(200, agendar("10:00"));
    }

    @Test
    void pedidosSimultaneosCriamUmSoHorario() throws Exception {
        try (var executor = Executors.newFixedThreadPool(5)) {
            Callable<Integer> pedido = () -> agendar("14:00");
            var respostas = executor.invokeAll(Collections.nCopies(5, pedido));
            int criados = 0;
            for (var r : respostas) {
                if (r.get() == 200) criados++;
                else assertEquals(409, r.get());
            }
            assertEquals(1, criados);
        }
    }
}
