package com.troya.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;

/**
 * DAO das tabelas COTACAO e COTACAO_ITEM (SQL manual com JdbcTemplate).
 */
@Repository
public class CotacaoDAO {

    @Autowired
    DataSource dataSource;

    JdbcTemplate jdbc;

    @PostConstruct
    private void initialize() {
        jdbc = new JdbcTemplate(dataSource);
    }

    /** CREATE — insere a cotação do cliente e devolve o id gerado. */
    public int inserir(Cotacao c) {
        String sql = "INSERT INTO cotacao (cliente_id, data, local_entrega, mensagem, status) " +
                     "VALUES (?,?,?,?,?) RETURNING id";
        return jdbc.queryForObject(sql, Integer.class,
                c.getCliente().getId(), Timestamp.valueOf(c.getData()),
                c.getLocalEntrega(), c.getMensagem(), c.getStatus());
    }

    /** CREATE — insere um item (container + quantidade) da cotação. */
    public void inserirItem(int cotacaoId, CotacaoItem item) {
        String sql = "INSERT INTO cotacao_item (cotacao_id, container_id, quantidade) VALUES (?,?,?)";
        jdbc.update(sql, cotacaoId, item.getContainerId(), item.getQuantidade());
    }

    /** READ — cotações com os dados do cliente (JOIN), das mais recentes para as mais antigas. */
    public List<Cotacao> listar() {
        String sql = "SELECT ct.id, ct.data, ct.local_entrega, ct.mensagem, ct.status, " +
                     "cl.id AS cliente_id, cl.nome AS cliente_nome, cl.empresa AS cliente_empresa, " +
                     "cl.email AS cliente_email, cl.telefone AS cliente_telefone " +
                     "FROM cotacao ct JOIN cliente cl ON cl.id = ct.cliente_id " +
                     "ORDER BY ct.data DESC, ct.id DESC";
        List<Cotacao> cotacoes = new ArrayList<>();
        for (var registro : jdbc.queryForList(sql)) {
            Cotacao c = Cotacao.converter(registro);
            c.setItens(listarItens(c.getId()));
            cotacoes.add(c);
        }
        return cotacoes;
    }

    /** READ — itens de uma cotação com o código e o nome do container (JOIN). */
    public List<CotacaoItem> listarItens(int cotacaoId) {
        String sql = "SELECT i.id, i.cotacao_id, i.container_id, i.quantidade, " +
                     "co.codigo AS container_codigo, co.nome AS container_nome " +
                     "FROM cotacao_item i JOIN container co ON co.id = i.container_id " +
                     "WHERE i.cotacao_id = ? ORDER BY i.id";
        List<CotacaoItem> itens = new ArrayList<>();
        for (var registro : jdbc.queryForList(sql, cotacaoId)) {
            itens.add(CotacaoItem.converter(registro));
        }
        return itens;
    }
}
