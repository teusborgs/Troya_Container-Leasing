package com.troya.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;

/**
 * DAO da tabela CONTAINER: todo o SQL é escrito à mão e executado pelo JdbcTemplate.
 * Os valores sempre entram como parâmetros (?), nunca concatenados no SQL.
 */
@Repository
public class ContainerDAO {

    @Autowired
    DataSource dataSource;

    JdbcTemplate jdbc;

    @PostConstruct
    private void initialize() {
        jdbc = new JdbcTemplate(dataSource);
    }

    /** CREATE — insere e devolve o id gerado pelo banco. */
    public int inserir(Container c) {
        String sql = "INSERT INTO container (codigo, nome, categoria, rotulo, tamanho, descricao, " +
                     "dimensoes_externas, dimensoes_internas, capacidade, carga_maxima, tara, " +
                     "destaque, aplicacoes, imagem, status) " +
                     "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id";
        return jdbc.queryForObject(sql, Integer.class,
                c.getCodigo(), c.getNome(), c.getCategoria(), c.getRotulo(), c.getTamanho(),
                c.getDescricao(), c.getDimensoesExternas(), c.getDimensoesInternas(),
                c.getCapacidade(), c.getCargaMaxima(), c.getTara(), c.getDestaque(),
                c.getAplicacoes(), c.getImagem(), c.getStatus());
    }

    /*
     * POO — SOBRECARGA: dois métodos listar() com o mesmo nome.
     * - listar()              → todos os containers (gestão em /admin/containers).
     * - listar(String status) → somente os de um status (o catálogo usa ATIVO).
     */

    /** READ — todos os containers, na ordem de cadastro. */
    public List<Container> listar() {
        String sql = "SELECT * FROM container ORDER BY id";
        return Container.converterTodos(jdbc.queryForList(sql));
    }

    /** READ — containers filtrados pelo status (ATIVO ou INATIVO). */
    public List<Container> listar(String status) {
        String sql = "SELECT * FROM container WHERE status = ? ORDER BY id";
        return Container.converterTodos(jdbc.queryForList(sql, status));
    }

    /** READ — um container pelo id; devolve null se não existir. */
    public Container buscarPorId(int id) {
        String sql = "SELECT * FROM container WHERE id = ?";
        List<Map<String, Object>> registros = jdbc.queryForList(sql, id);
        return registros.isEmpty() ? null : Container.converter(registros.get(0));
    }

    /** Verifica se já existe outro container com o mesmo código (ignorando o próprio id). */
    public boolean existeCodigo(String codigo, int ignorarId) {
        String sql = "SELECT COUNT(*) FROM container WHERE UPPER(codigo) = UPPER(?) AND id <> ?";
        Integer total = jdbc.queryForObject(sql, Integer.class, codigo, ignorarId);
        return total != null && total > 0;
    }

    /** UPDATE — atualiza todos os campos; devolve quantas linhas foram alteradas. */
    public int atualizar(Container c) {
        String sql = "UPDATE container SET codigo = ?, nome = ?, categoria = ?, rotulo = ?, tamanho = ?, " +
                     "descricao = ?, dimensoes_externas = ?, dimensoes_internas = ?, capacidade = ?, " +
                     "carga_maxima = ?, tara = ?, destaque = ?, aplicacoes = ?, imagem = ?, status = ? " +
                     "WHERE id = ?";
        return jdbc.update(sql,
                c.getCodigo(), c.getNome(), c.getCategoria(), c.getRotulo(), c.getTamanho(),
                c.getDescricao(), c.getDimensoesExternas(), c.getDimensoesInternas(),
                c.getCapacidade(), c.getCargaMaxima(), c.getTara(), c.getDestaque(),
                c.getAplicacoes(), c.getImagem(), c.getStatus(), c.getId());
    }

    /** UPDATE — altera somente o status (ATIVO / INATIVO); devolve quantas linhas foram alteradas. */
    public int atualizarStatus(int id, String status) {
        String sql = "UPDATE container SET status = ? WHERE id = ?";
        return jdbc.update(sql, status, id);
    }

    /** DELETE — exclui pelo id; devolve quantas linhas foram apagadas. */
    public int excluir(int id) {
        String sql = "DELETE FROM container WHERE id = ?";
        return jdbc.update(sql, id);
    }

    /** Relacionamento — em quantas cotações o container aparece. */
    public int contarCotacoes(int containerId) {
        String sql = "SELECT COUNT(*) FROM cotacao_item WHERE container_id = ?";
        Integer total = jdbc.queryForObject(sql, Integer.class, containerId);
        return total == null ? 0 : total;
    }

    /** Relacionamento — total de cotações de cada container (id do container → total). */
    public Map<Integer, Integer> contarCotacoesPorContainer() {
        String sql = "SELECT container_id, COUNT(*) AS total FROM cotacao_item GROUP BY container_id";
        Map<Integer, Integer> totais = new HashMap<>();
        for (Map<String, Object> registro : jdbc.queryForList(sql)) {
            totais.put(((Number) registro.get("container_id")).intValue(),
                       ((Number) registro.get("total")).intValue());
        }
        return totais;
    }
}
