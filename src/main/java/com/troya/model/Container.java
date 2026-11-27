package com.troya.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Model de um container do catálogo (tabela CONTAINER).
 *
 * POO — SOBRECARGA (Overloading): esta classe tem dois construtores com o
 * mesmo nome e listas de parâmetros diferentes. O Java escolhe qual executar
 * pelos argumentos informados:
 *   - Container()                → objeto vazio, usado pelo Spring para receber
 *                                   o formulário de cadastro/edição (th:object).
 *   - Container(id, codigo, ...) → objeto completo, montado pelo converter()
 *                                   a partir de um registro do banco.
 */
public class Container {

    public static final String ATIVO = "ATIVO";
    public static final String INATIVO = "INATIVO";

    private int id;
    private String codigo;            // ex.: 20' DC
    private String nome;              // ex.: Container Dry 20'
    private String categoria;         // dry | refrigerado | especial (usado nos filtros)
    private String rotulo;            // ex.: Dry · High Cube (texto exibido no card)
    private int tamanho;              // 20 ou 40 pés
    private String descricao;
    private String dimensoesExternas;
    private String dimensoesInternas;
    private String capacidade;
    private String cargaMaxima;
    private String tara;
    private String destaque;
    private String aplicacoes;        // uma aplicação por linha
    private String imagem;            // caminho em /static, ex.: /img/equipment/20dc.jpg
    private String status = ATIVO;    // ATIVO | INATIVO

    // POO — Sobrecarga: construtor sem parâmetros (formulários do Spring).
    public Container() {
    }

    // POO — Sobrecarga: construtor completo (registro lido do PostgreSQL).
    public Container(int id, String codigo, String nome, String categoria, String rotulo, int tamanho,
                     String descricao, String dimensoesExternas, String dimensoesInternas,
                     String capacidade, String cargaMaxima, String tara, String destaque,
                     String aplicacoes, String imagem, String status) {
        this.id = id;
        this.codigo = codigo;
        this.nome = nome;
        this.categoria = categoria;
        this.rotulo = rotulo;
        this.tamanho = tamanho;
        this.descricao = descricao;
        this.dimensoesExternas = dimensoesExternas;
        this.dimensoesInternas = dimensoesInternas;
        this.capacidade = capacidade;
        this.cargaMaxima = cargaMaxima;
        this.tara = tara;
        this.destaque = destaque;
        this.aplicacoes = aplicacoes;
        this.imagem = imagem;
        this.status = status;
    }

    /** Converte um registro (linha do SELECT) em objeto Container. */
    public static Container converter(Map<String, Object> registro) {
        return new Container(
                ((Number) registro.get("id")).intValue(),
                (String) registro.get("codigo"),
                (String) registro.get("nome"),
                (String) registro.get("categoria"),
                (String) registro.get("rotulo"),
                ((Number) registro.get("tamanho")).intValue(),
                (String) registro.get("descricao"),
                (String) registro.get("dimensoes_externas"),
                (String) registro.get("dimensoes_internas"),
                (String) registro.get("capacidade"),
                (String) registro.get("carga_maxima"),
                (String) registro.get("tara"),
                (String) registro.get("destaque"),
                (String) registro.get("aplicacoes"),
                (String) registro.get("imagem"),
                (String) registro.get("status"));
    }

    /** Converte uma lista de registros em lista de containers. */
    public static List<Container> converterTodos(List<Map<String, Object>> registros) {
        List<Container> lista = new ArrayList<>();
        for (Map<String, Object> registro : registros) {
            lista.add(converter(registro));
        }
        return lista;
    }

    /* ---------- Informações derivadas, usadas pelas páginas ---------- */

    /** Identificador amigável para âncoras do catálogo: "20' DC" vira "20dc". */
    public String getSlug() {
        return codigo == null ? "" : codigo.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    /** Somente containers ativos podem ser cotados (regra de negócio). */
    public boolean isAtivo() {
        return ATIVO.equals(status);
    }

    /** Aplicações em lista, uma por linha do campo de texto. */
    public List<String> getAplicacoesLista() {
        List<String> lista = new ArrayList<>();
        if (aplicacoes == null) return lista;
        for (String linha : aplicacoes.split("\\R")) {
            if (!linha.isBlank()) lista.add(linha.trim());
        }
        return lista;
    }

    /* ---------- Getters e setters ---------- */

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getRotulo() { return rotulo; }
    public void setRotulo(String rotulo) { this.rotulo = rotulo; }

    public int getTamanho() { return tamanho; }
    public void setTamanho(int tamanho) { this.tamanho = tamanho; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getDimensoesExternas() { return dimensoesExternas; }
    public void setDimensoesExternas(String dimensoesExternas) { this.dimensoesExternas = dimensoesExternas; }

    public String getDimensoesInternas() { return dimensoesInternas; }
    public void setDimensoesInternas(String dimensoesInternas) { this.dimensoesInternas = dimensoesInternas; }

    public String getCapacidade() { return capacidade; }
    public void setCapacidade(String capacidade) { this.capacidade = capacidade; }

    public String getCargaMaxima() { return cargaMaxima; }
    public void setCargaMaxima(String cargaMaxima) { this.cargaMaxima = cargaMaxima; }

    public String getTara() { return tara; }
    public void setTara(String tara) { this.tara = tara; }

    public String getDestaque() { return destaque; }
    public void setDestaque(String destaque) { this.destaque = destaque; }

    public String getAplicacoes() { return aplicacoes; }
    public void setAplicacoes(String aplicacoes) { this.aplicacoes = aplicacoes; }

    public String getImagem() { return imagem; }
    public void setImagem(String imagem) { this.imagem = imagem; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
