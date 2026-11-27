package com.troya.model;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Regras de negócio dos containers. O controller chama o service,
 * o service valida os dados e chama o DAO.
 */
@Service
public class ContainerService {

    /** Pasta (dentro de /static) com as imagens de containers que o site já possui. */
    private static final String PASTA_IMAGENS = "/img/equipment/";

    @Autowired
    ContainerDAO containerDAO;

    /*
     * POO — SOBRECARGA: mesmo nome de método, parâmetros diferentes.
     * - listar()              → todos (página de gestão).
     * - listar(String status) → filtrados por status (catálogo e cotação usam ATIVO).
     */
    public List<Container> listar() {
        return containerDAO.listar();
    }

    public List<Container> listar(String status) {
        return containerDAO.listar(status);
    }

    /** Containers ativos na ordem dos slugs pedidos (seleções da página inicial). */
    public List<Container> listarPorSlugs(List<String> slugs) {
        List<Container> ativos = listar(Container.ATIVO);
        List<Container> resultado = new ArrayList<>();
        for (String slug : slugs) {
            for (Container c : ativos) {
                if (c.getSlug().equals(slug)) resultado.add(c);
            }
        }
        return resultado;
    }

    public Container buscarPorId(int id) {
        return containerDAO.buscarPorId(id);
    }

    public Map<Integer, Integer> contarCotacoesPorContainer() {
        return containerDAO.contarCotacoesPorContainer();
    }

    /**
     * Valida os campos do container. Devolve um mapa campo → mensagem;
     * se o mapa estiver vazio, os dados são válidos.
     */
    public Map<String, String> validar(Container c) {
        normalizar(c);
        Map<String, String> erros = new LinkedHashMap<>();

        obrigatorio(erros, "codigo", c.getCodigo(), "o código", 12);
        if (!erros.containsKey("codigo") && containerDAO.existeCodigo(c.getCodigo(), c.getId())) {
            erros.put("codigo", "Já existe um container com este código.");
        }
        obrigatorio(erros, "nome", c.getNome(), "o nome", 80);
        if (!List.of("dry", "refrigerado", "especial").contains(c.getCategoria())) {
            erros.put("categoria", "Selecione a categoria.");
        }
        obrigatorio(erros, "rotulo", c.getRotulo(), "o rótulo exibido no card", 60);
        if (c.getTamanho() != 20 && c.getTamanho() != 40) {
            erros.put("tamanho", "Selecione o tamanho (20 ou 40 pés).");
        }
        obrigatorio(erros, "descricao", c.getDescricao(), "a descrição", 500);
        obrigatorio(erros, "dimensoesExternas", c.getDimensoesExternas(), "as dimensões externas", 60);
        obrigatorio(erros, "dimensoesInternas", c.getDimensoesInternas(), "as dimensões internas", 60);
        obrigatorio(erros, "capacidade", c.getCapacidade(), "a capacidade", 60);
        obrigatorio(erros, "cargaMaxima", c.getCargaMaxima(), "a carga máxima", 60);
        obrigatorio(erros, "tara", c.getTara(), "a tara", 60);
        obrigatorio(erros, "destaque", c.getDestaque(), "o destaque", 120);
        if (c.getAplicacoes().length() > 500) {
            erros.put("aplicacoes", "Use no máximo 500 caracteres.");
        }
        if (!imagensDisponiveis().contains(c.getImagem())) {
            erros.put("imagem", "Selecione uma das imagens disponíveis.");
        }
        if (!Container.ATIVO.equals(c.getStatus()) && !Container.INATIVO.equals(c.getStatus())) {
            erros.put("status", "Selecione o status.");
        }
        return erros;
    }

    /**
     * Cadastra (id = 0) ou atualiza (id > 0) um container.
     * Lança IllegalArgumentException se os dados forem inválidos
     * e IllegalStateException se o container a atualizar não existir.
     */
    public void salvar(Container c) {
        if (!validar(c).isEmpty()) {
            throw new IllegalArgumentException("Dados do container inválidos.");
        }
        if (c.getId() == 0) {
            c.setId(containerDAO.inserir(c));
        } else if (containerDAO.atualizar(c) == 0) {
            throw new IllegalStateException("Container não encontrado. Ele pode ter sido excluído.");
        }
    }

    /**
     * Inativa um container ativo ou reativa um inativo.
     * Inativo: sai do catálogo e não pode mais ser cotado (as cotações antigas continuam intactas).
     *
     * @return o container com o novo status
     */
    public Container alternarStatus(int id) {
        Container c = containerDAO.buscarPorId(id);
        if (c == null) {
            throw new IllegalStateException("Container não encontrado. Ele pode ter sido excluído.");
        }
        c.setStatus(c.isAtivo() ? Container.INATIVO : Container.ATIVO);
        containerDAO.atualizarStatus(id, c.getStatus());
        return c;
    }

    /**
     * Exclui um container. Se ele estiver em alguma cotação, a exclusão é bloqueada
     * para não comprometer a integridade das cotações já registradas.
     */
    public void excluir(int id) {
        Container c = containerDAO.buscarPorId(id);
        if (c == null) {
            throw new IllegalStateException("Container não encontrado. Ele pode já ter sido excluído.");
        }
        int cotacoes = containerDAO.contarCotacoes(id);
        if (cotacoes > 0) {
            throw new IllegalStateException("O container " + c.getCodigo() + " não pode ser excluído porque está em "
                    + cotacoes + (cotacoes == 1 ? " cotação registrada" : " cotações registradas")
                    + ". Para retirá-lo do catálogo, altere o status para Inativo.");
        }
        try {
            containerDAO.excluir(id);
        } catch (DataIntegrityViolationException e) {
            // Proteção extra: a chave estrangeira do banco também impede a exclusão.
            throw new IllegalStateException("O container " + c.getCodigo()
                    + " está vinculado a cotações e não pode ser excluído.");
        }
    }

    /** Imagens de containers existentes em /static/img/equipment (opções do formulário). */
    public List<String> imagensDisponiveis() {
        TreeSet<String> imagens = new TreeSet<>();
        try {
            Resource[] arquivos = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:static" + PASTA_IMAGENS + "*");
            for (Resource arquivo : arquivos) {
                String nome = arquivo.getFilename();
                if (nome != null && nome.matches("(?i).+\\.(jpg|jpeg|png|webp)")) {
                    imagens.add(PASTA_IMAGENS + nome);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível listar as imagens de containers.", e);
        }
        return new ArrayList<>(imagens);
    }

    /* ---------- Auxiliares ---------- */

    private void obrigatorio(Map<String, String> erros, String campo, String valor, String nome, int max) {
        if (valor.isEmpty()) {
            erros.put(campo, "Informe " + nome + ".");
        } else if (valor.length() > max) {
            erros.put(campo, "Use no máximo " + max + " caracteres.");
        }
    }

    /** Remove espaços extras e troca valores nulos por texto vazio. */
    private void normalizar(Container c) {
        c.setCodigo(limpar(c.getCodigo()).toUpperCase());
        c.setNome(limpar(c.getNome()));
        c.setCategoria(limpar(c.getCategoria()));
        c.setRotulo(limpar(c.getRotulo()));
        c.setDescricao(limpar(c.getDescricao()));
        c.setDimensoesExternas(limpar(c.getDimensoesExternas()));
        c.setDimensoesInternas(limpar(c.getDimensoesInternas()));
        c.setCapacidade(limpar(c.getCapacidade()));
        c.setCargaMaxima(limpar(c.getCargaMaxima()));
        c.setTara(limpar(c.getTara()));
        c.setDestaque(limpar(c.getDestaque()));
        c.setAplicacoes(String.join("\n", c.getAplicacoesLista()));
        c.setImagem(limpar(c.getImagem()));
        c.setStatus(limpar(c.getStatus()));
    }

    private String limpar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
