package com.barbearia.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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
                        servicos.save(servico).id, LocalDate.now().plusDays(1));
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
