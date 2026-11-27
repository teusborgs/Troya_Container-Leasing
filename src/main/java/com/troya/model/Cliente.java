package com.troya.model;

import java.util.Map;

/**
 * Model do cliente que solicita cotações (tabela CLIENTE).
 * Os campos são os mesmos do formulário "Solicitar cotação".
 */
public class Cliente {

    private int id;
    private String nome;
    private String empresa;
    private String email;
    private String telefone;

    public Cliente() {
    }

    public Cliente(int id, String nome, String empresa, String email, String telefone) {
        this.id = id;
        this.nome = nome;
        this.empresa = empresa;
        this.email = email;
        this.telefone = telefone;
    }

    /** Converte um registro (linha do SELECT) em objeto Cliente. */
    public static Cliente converter(Map<String, Object> registro) {
        return new Cliente(
                ((Number) registro.get("id")).intValue(),
                (String) registro.get("nome"),
                (String) registro.get("empresa"),
                (String) registro.get("email"),
                (String) registro.get("telefone"));
    }

    /** Primeiro nome, usado na mensagem de confirmação. */
    public String getPrimeiroNome() {
        return nome == null || nome.isBlank() ? "" : nome.trim().split("\\s+")[0];
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
}
