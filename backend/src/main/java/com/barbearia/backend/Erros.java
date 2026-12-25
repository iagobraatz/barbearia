package com.barbearia.backend;

import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
class Erros {
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> conflito(DataIntegrityViolationException e) {
        var msg = String.valueOf(e.getMostSpecificCause().getMessage()).contains("sem_conflito")
                ? "Esse barbeiro já tem um horário nesse período."
                : "Não foi possível: o registro está em uso ou é inválido.";
        return resposta(409, msg);
    }

    // Disputas simultâneas pelo mesmo horário podem virar deadlock no PostgreSQL
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<?> disputa() { return resposta(409, "Outro agendamento foi feito ao mesmo tempo. Tente de novo."); }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<?> naoEncontrado() { return resposta(404, "Registro não encontrado."); }

    @ExceptionHandler({DateTimeParseException.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    ResponseEntity<?> invalido() { return resposta(400, "Confira os dados informados."); }

    static ResponseEntity<Map<String, String>> resposta(int status, String msg) {
        return ResponseEntity.status(status).body(Map.of("erro", msg));
    }
}
