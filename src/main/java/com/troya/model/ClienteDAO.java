package com.troya.model;

import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;

/**
 * DAO da tabela CLIENTE (SQL manual com JdbcTemplate).
 */
@Repository
public class ClienteDAO {

    @Autowired
    DataSource dataSource;

    JdbcTemplate jdbc;

    @PostConstruct
    private void initialize() {
        jdbc = new JdbcTemplate(dataSource);
    }

    /** CREATE — insere e devolve o id gerado. */
    public int inserir(Cliente c) {
        String sql = "INSERT INTO cliente (nome, empresa, email, telefone) VALUES (?,?,?,?) RETURNING id";
        return jdbc.queryForObject(sql, Integer.class, c.getNome(), c.getEmpresa(), c.getEmail(), c.getTelefone());
    }

    /** READ — busca pelo e-mail (identificador do cliente); devolve null se não existir. */
    public Cliente buscarPorEmail(String email) {
        String sql = "SELECT * FROM cliente WHERE LOWER(email) = LOWER(?)";
        List<Map<String, Object>> registros = jdbc.queryForList(sql, email);
        return registros.isEmpty() ? null : Cliente.converter(registros.get(0));
    }

    /** UPDATE — atualiza os dados de contato. */
    public int atualizar(Cliente c) {
        String sql = "UPDATE cliente SET nome = ?, empresa = ?, telefone = ? WHERE id = ?";
        return jdbc.update(sql, c.getNome(), c.getEmpresa(), c.getTelefone(), c.getId());
    }
}
