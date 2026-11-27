package com.troya;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.troya.model.Container;
import com.troya.model.ContainerService;
import com.troya.model.Cotacao;
import com.troya.model.CotacaoItem;
import com.troya.model.CotacaoService;

/**
 * Controller das páginas públicas do site: Home, Quem Somos, Catálogo e Solicitar Cotação.
 */
@Controller
public class MenuController {

    /** Containers da vitrine rotativa da Home (mesma seleção do layout aprovado). */
    private static final List<String> VITRINE_HOME = List.of("40hc", "20rf", "20ot", "40fr");

    /** Containers da seção "Containers para cada tipo de operação" da Home. */
    private static final List<String> DESTAQUES_HOME = List.of("40hc", "20dc", "20rf", "20tk", "40fr");

    @Autowired
    ContainerService containerService;

    @Autowired
    CotacaoService cotacaoService;

    /** Campos que o formulário público pode preencher (evita alterar id, status ou data pela requisição). */
    @InitBinder("cotacao")
    public void camposPermitidos(WebDataBinder binder) {
        binder.setAllowedFields("cliente.nome", "cliente.empresa", "cliente.email", "cliente.telefone",
                "itens*containerId", "itens*quantidade", "localEntrega", "mensagem");
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("vitrine", containerService.listarPorSlugs(VITRINE_HOME));
        model.addAttribute("destaques", containerService.listarPorSlugs(DESTAQUES_HOME));
        return "index";
    }

    @GetMapping("/quem-somos")
    public String quemSomos() {
        return "quem-somos";
    }

    /** Catálogo: containers ATIVOS carregados do PostgreSQL. */
    @GetMapping("/catalogo")
    public String catalogo(Model model) {
        model.addAttribute("containers", containerService.listar(Container.ATIVO));
        return "catalogo";
    }

    /**
     * Formulário de cotação. O parâmetro opcional ?container={id} (links do catálogo
     * e da Home) já deixa o container selecionado.
     */
    @GetMapping("/solicitar-cotacao")
    public String solicitarCotacao(@RequestParam(name = "container", required = false) Integer containerId,
                                   Model model) {
        Cotacao cotacao = new Cotacao();
        if (containerId != null) {
            Container c = containerService.buscarPorId(containerId);
            if (c != null && c.isAtivo()) {
                cotacao.getItens().get(0).setContainerId(c.getId());
            }
        }
        // Após um envio bem-sucedido, o redirect traz "resumo" (flash attribute) e a página mostra a confirmação.
        return formularioCotacao(model, cotacao, new HashMap<>());
    }

    /**
     * Recebe a solicitação: o service valida tudo e grava cliente, cotação e itens
     * em uma transação. Em caso de erro, a página volta com os dados preenchidos.
     */
    @PostMapping("/solicitar-cotacao")
    public String registrarCotacao(@ModelAttribute("cotacao") Cotacao cotacao, BindingResult binding,
                                   Model model, RedirectAttributes redirect) {
        // As regras ficam no service (não apenas no HTML/JavaScript).
        Map<String, String> erros = cotacaoService.validar(cotacao);
        if (!erros.isEmpty()) {
            return formularioCotacao(model, cotacao, erros);
        }
        try {
            cotacaoService.registrar(cotacao);
        } catch (IllegalArgumentException e) {
            // Os dados mudaram entre a validação e o registro (ex.: container inativado no meio do caminho).
            return formularioCotacao(model, cotacao, cotacaoService.validar(cotacao));
        } catch (DataAccessException e) {
            erros.put("geral", "Não foi possível registrar a solicitação agora. Tente novamente em instantes.");
            return formularioCotacao(model, cotacao, erros);
        }

        redirect.addFlashAttribute("nomeCliente", cotacao.getCliente().getPrimeiroNome());
        redirect.addFlashAttribute("resumo", resumo(cotacao));
        // Redirect após o POST: atualizar a página não reenvia o formulário.
        return "redirect:/solicitar-cotacao";
    }

    private String formularioCotacao(Model model, Cotacao cotacao, Map<String, String> erros) {
        model.addAttribute("cotacao", cotacao);
        model.addAttribute("containers", containerService.listar(Container.ATIVO));
        model.addAttribute("semContainer", CotacaoItem.SEM_CONTAINER);
        model.addAttribute("erros", erros);
        return "solicitar-cotacao";
    }

    /** Dados exibidos na confirmação (mesmos rótulos do resumo original da página). */
    private Map<String, String> resumo(Cotacao cotacao) {
        CotacaoItem item = cotacao.getItens().get(0);
        String container = "Preciso de orientação para escolher";
        if (!item.isSemContainer()) {
            Container c = containerService.buscarPorId(item.getContainerId());
            container = c == null ? "" : c.getNome();
        }
        Map<String, String> resumo = new LinkedHashMap<>();
        resumo.put("Empresa", cotacao.getCliente().getEmpresa());
        resumo.put("E-mail", cotacao.getCliente().getEmail());
        resumo.put("Telefone", cotacao.getCliente().getTelefone());
        resumo.put("Container", container);
        resumo.put("Quantidade", String.valueOf(item.getQuantidade()));
        resumo.put("Local", cotacao.getLocalEntrega());
        return resumo;
    }
}
