package com.troya.model;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Model de uma solicitação de cotação (tabela COTACAO).
 * Uma cotação pertence a um cliente e contém um ou mais itens (containers + quantidades).
 *
 * O formulário "Solicitar cotação" é ligado diretamente a este objeto (th:object):
 * cliente.nome, cliente.email, ..., itens[0].containerId, itens[0].quantidade,
 * localEntrega e mensagem.
 */
public class Cotacao {

    public static final String RECEBIDA = "RECEBIDA";

    private int id;
    private Cliente cliente;
    private LocalDateTime data;
    private String localEntrega;
    private String mensagem;
    private String status = RECEBIDA;
    private List<CotacaoItem> itens = new ArrayList<>();

    /** Cotação vazia para o formulário: já começa com um item (o container escolhido). */
    public Cotacao() {
        this.cliente = new Cliente();
        this.itens.add(new CotacaoItem());
    }

    /** Cotação lida do banco (os itens são carregados depois pelo DAO). */
    public Cotacao(int id, Cliente cliente, LocalDateTime data, String localEntrega,
                   String mensagem, String status) {
        this.id = id;
        this.cliente = cliente;
        this.data = data;
        this.localEntrega = localEntrega;
        this.mensagem = mensagem;
        this.status = status;
    }

    /** Converte um registro (SELECT com JOIN em CLIENTE) em objeto Cotacao. */
    public static Cotacao converter(Map<String, Object> registro) {
        Cliente cliente = new Cliente(
                ((Number) registro.get("cliente_id")).intValue(),
                (String) registro.get("cliente_nome"),
                (String) registro.get("cliente_empresa"),
                (String) registro.get("cliente_email"),
                (String) registro.get("cliente_telefone"));
        return new Cotacao(
                ((Number) registro.get("id")).intValue(),
                cliente,
                ((Timestamp) registro.get("data")).toLocalDateTime(),
                (String) registro.get("local_entrega"),
                (String) registro.get("mensagem"),
                (String) registro.get("status"));
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }

    public String getLocalEntrega() { return localEntrega; }
    public void setLocalEntrega(String localEntrega) { this.localEntrega = localEntrega; }

    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<CotacaoItem> getItens() { return itens; }
    public void setItens(List<CotacaoItem> itens) { this.itens = itens; }
}
