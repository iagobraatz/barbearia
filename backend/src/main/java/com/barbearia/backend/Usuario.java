package com.barbearia.backend;

import jakarta.persistence.*;

@Entity
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String login;
    public String senha; // hash BCrypt, nunca devolvido pela API
    public String perfil;
}
