package com.troya.model;

import java.util.Map;

/**
 * Model de um item da cotação (tabela COTACAO_ITEM): qual container e quantas unidades.
 */
public class CotacaoItem {

    /** Valor da opção "Preciso de orientação para escolher" no formulário (nenhum container definido). */
    public static final int SEM_CONTAINER = 0;

    private int id;
    private int cotacaoId;
    private Integer containerId;     // Integer: fica null quando nada foi selecionado
    private Integer quantidade = 1;  // valor inicial do formulário
    private String containerCodigo;  // preenchidos na consulta (JOIN com CONTAINER)
    private String containerNome;

    public CotacaoItem() {
    }

    public CotacaoItem(int id, int cotacaoId, int containerId, int quantidade,
                       String containerCodigo, String containerNome) {
        this.id = id;
        this.cotacaoId = cotacaoId;
        this.containerId = containerId;
        this.quantidade = quantidade;
        this.containerCodigo = containerCodigo;
        this.containerNome = containerNome;
    }

    /** Converte um registro (SELECT com JOIN em CONTAINER) em objeto CotacaoItem. */
    public static CotacaoItem converter(Map<String, Object> registro) {
        return new CotacaoItem(
                ((Number) registro.get("id")).intValue(),
                ((Number) registro.get("cotacao_id")).intValue(),
                ((Number) registro.get("container_id")).intValue(),
                ((Number) registro.get("quantidade")).intValue(),
                (String) registro.get("container_codigo"),
                (String) registro.get("container_nome"));
    }

    /** true quando o cliente escolheu "Preciso de orientação" em vez de um container. */
    public boolean isSemContainer() {
        return containerId != null && containerId == SEM_CONTAINER;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCotacaoId() { return cotacaoId; }
    public void setCotacaoId(int cotacaoId) { this.cotacaoId = cotacaoId; }

    public Integer getContainerId() { return containerId; }
    public void setContainerId(Integer containerId) { this.containerId = containerId; }

    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }

    public String getContainerCodigo() { return containerCodigo; }
    public void setContainerCodigo(String containerCodigo) { this.containerCodigo = containerCodigo; }

    public String getContainerNome() { return containerNome; }
    public void setContainerNome(String containerNome) { this.containerNome = containerNome; }
}
