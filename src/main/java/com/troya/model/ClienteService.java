package com.troya.model;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Regras de negócio do cliente.
 */
@Service
public class ClienteService {

    private static final String EMAIL_REGEX = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$";

    @Autowired
    ClienteDAO clienteDAO;

    /**
     * Valida os dados de contato e registra os erros no mapa (campo → mensagem).
     * As mesmas regras do JavaScript do formulário, agora garantidas no servidor.
     */
    public void validar(Cliente c, Map<String, String> erros) {
        c.setNome(limpar(c.getNome()));
        c.setEmpresa(limpar(c.getEmpresa()));
        c.setEmail(limpar(c.getEmail()).toLowerCase());
        c.setTelefone(limpar(c.getTelefone()));

        if (c.getNome().isEmpty()) erros.put("nome", "Informe o seu nome.");
        else if (c.getNome().length() < 3) erros.put("nome", "O nome deve ter ao menos 3 caracteres.");
        else if (c.getNome().length() > 120) erros.put("nome", "Use no máximo 120 caracteres.");

        if (c.getEmpresa().isEmpty()) erros.put("empresa", "Informe o nome da empresa.");
        else if (c.getEmpresa().length() < 2) erros.put("empresa", "Nome da empresa muito curto.");
        else if (c.getEmpresa().length() > 120) erros.put("empresa", "Use no máximo 120 caracteres.");

        if (c.getEmail().isEmpty()) erros.put("email", "Informe o e-mail.");
        else if (!c.getEmail().matches(EMAIL_REGEX) || c.getEmail().length() > 160) erros.put("email", "Informe um e-mail válido.");

        String digitos = c.getTelefone().replaceAll("\\D", "");
        if (digitos.isEmpty()) erros.put("telefone", "Informe o telefone.");
        else if (digitos.length() < 10 || digitos.length() > 11) erros.put("telefone", "Informe o telefone completo com DDD.");
    }

    /**
     * Registra o cliente e devolve o id. O e-mail identifica o cliente:
     * se ele já fez outra cotação, os dados de contato são atualizados
     * e o mesmo registro é reutilizado (1 cliente → N cotações).
     */
    public int registrar(Cliente c) {
        Cliente existente = clienteDAO.buscarPorEmail(c.getEmail());
        if (existente == null) {
            c.setId(clienteDAO.inserir(c));
        } else {
            c.setId(existente.getId());
            clienteDAO.atualizar(c);
        }
        return c.getId();
    }

    private String limpar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
