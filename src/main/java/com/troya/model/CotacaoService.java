package com.troya.model;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio das cotações.
 *
 * REGRA DE NEGÓCIO PRINCIPAL: somente containers ATIVOS podem ser incluídos
 * em uma solicitação de cotação. Além disso, a quantidade precisa ser maior
 * que zero e todo container enviado precisa existir no banco.
 * Essas validações acontecem aqui no servidor, mesmo que o navegador já valide.
 */
@Service
public class CotacaoService {

    /** Mesmo limite do campo de quantidade do formulário. */
    public static final int QUANTIDADE_MAXIMA = 99;

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Autowired
    CotacaoDAO cotacaoDAO;

    @Autowired
    ClienteService clienteService;

    @Autowired
    ContainerService containerService;

    /**
     * Valida a cotação inteira (cliente, itens e dados da operação).
     * Devolve um mapa campo → mensagem; vazio significa que tudo está correto.
     * As chaves são os nomes usados na página: nome, empresa, email, telefone,
     * container, quantidade, local e mensagem.
     */
    public Map<String, String> validar(Cotacao c) {
        Map<String, String> erros = new LinkedHashMap<>();

        // 1) Dados de contato do cliente
        if (c.getCliente() == null) c.setCliente(new Cliente());
        clienteService.validar(c.getCliente(), erros);

        // 2) Containers solicitados
        validarItens(c.getItens(), erros);

        // 3) Local e mensagem
        c.setLocalEntrega(c.getLocalEntrega() == null ? "" : c.getLocalEntrega().trim());
        if (c.getLocalEntrega().isEmpty()) erros.put("local", "Informe o local de utilização ou entrega.");
        else if (c.getLocalEntrega().length() < 3) erros.put("local", "Descreva o local com mais detalhes.");
        else if (c.getLocalEntrega().length() > 200) erros.put("local", "Use no máximo 200 caracteres.");

        c.setMensagem(c.getMensagem() == null ? "" : c.getMensagem().trim());
        if (c.getMensagem().length() > 1000) erros.put("mensagem", "Limite de 1000 caracteres.");

        return erros;
    }

    private void validarItens(List<CotacaoItem> itens, Map<String, String> erros) {
        if (itens == null || itens.isEmpty() || itens.get(0).getContainerId() == null) {
            erros.put("container", "Selecione o container de interesse.");
            return;
        }
        Set<Integer> repetidos = new HashSet<>();
        for (CotacaoItem item : itens) {
            // Quantidade: maior que zero (e dentro do limite do formulário)
            Integer qtd = item.getQuantidade();
            if (qtd == null) erros.put("quantidade", "Informe a quantidade.");
            else if (qtd <= 0) erros.put("quantidade", "A quantidade mínima é 1.");
            else if (qtd > QUANTIDADE_MAXIMA) erros.put("quantidade", "Para mais de 99 unidades, detalhe na mensagem.");

            // "Preciso de orientação para escolher": nenhum container definido ainda
            if (item.isSemContainer()) continue;

            if (item.getContainerId() == null) {
                erros.put("container", "Selecione o container de interesse.");
                continue;
            }
            // O container precisa existir no banco...
            Container container = containerService.buscarPorId(item.getContainerId());
            if (container == null) {
                erros.put("container", "O container selecionado não existe mais. Selecione outro.");
            // ...e estar ATIVO (regra de negócio)
            } else if (!container.isAtivo()) {
                erros.put("container", "O container " + container.getCodigo() + " não está disponível para cotação.");
            } else if (!repetidos.add(container.getId())) {
                erros.put("container", "O mesmo container foi informado mais de uma vez.");
            }
        }
    }

    /**
     * Registra a solicitação completa em uma única TRANSAÇÃO:
     * cliente → cotação → itens. Se qualquer passo falhar, nada é gravado.
     * Lança IllegalArgumentException se a cotação for inválida.
     *
     * @return id da cotação criada
     */
    @Transactional
    public int registrar(Cotacao c) {
        if (!validar(c).isEmpty()) {
            throw new IllegalArgumentException("A cotação possui informações inválidas.");
        }
        clienteService.registrar(c.getCliente());
        c.setData(LocalDateTime.now(FUSO));
        c.setStatus(Cotacao.RECEBIDA);
        if (c.getMensagem().isEmpty()) c.setMensagem(null);

        int cotacaoId = cotacaoDAO.inserir(c);
        for (CotacaoItem item : c.getItens()) {
            if (!item.isSemContainer()) {
                cotacaoDAO.inserirItem(cotacaoId, item);
            }
        }
        c.setId(cotacaoId);
        return cotacaoId;
    }

    /** Cotações registradas, com cliente e itens (consulta de relacionamentos). */
    public List<Cotacao> listar() {
        return cotacaoDAO.listar();
    }
}
