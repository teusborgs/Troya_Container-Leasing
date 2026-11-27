package com.troya;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.troya.model.Container;
import com.troya.model.ContainerService;
import com.troya.model.CotacaoService;

/**
 * Controller da área de gestão (sem login nesta atividade).
 * CRUD completo de CONTAINER e consulta das cotações recebidas.
 */
@Controller
public class AdminController {

    @Autowired
    ContainerService containerService;

    @Autowired
    CotacaoService cotacaoService;

    @GetMapping("/admin")
    public String admin() {
        return "redirect:/admin/containers";
    }

    /** READ — lista todos os containers do banco (ativos e inativos). */
    @GetMapping("/admin/containers")
    public String listarContainers(Model model) {
        model.addAttribute("containers", containerService.listar());
        model.addAttribute("totais", containerService.contarCotacoesPorContainer());
        return "admin/containers";
    }

    /** CREATE (1/2) — formulário vazio. */
    @GetMapping("/admin/containers/novo")
    public String novoContainer(Model model) {
        return formulario(model, new Container(), new HashMap<>());
    }

    /** UPDATE (1/2) — formulário preenchido com os dados atuais do registro. */
    @GetMapping("/admin/containers/editar/{id}")
    public String editarContainer(@PathVariable int id, Model model, RedirectAttributes redirect) {
        Container container = containerService.buscarPorId(id);
        if (container == null) {
            redirect.addFlashAttribute("erro", "Container não encontrado. Ele pode ter sido excluído.");
            return "redirect:/admin/containers";
        }
        return formulario(model, container, new HashMap<>());
    }

    /** CREATE / UPDATE (2/2) — id = 0 cadastra; id > 0 atualiza. */
    @PostMapping("/admin/containers/salvar")
    public String salvarContainer(@ModelAttribute("container") Container container, BindingResult binding,
                                  Model model, RedirectAttributes redirect) {
        boolean novo = container.getId() == 0;
        Map<String, String> erros = containerService.validar(container);
        if (!erros.isEmpty()) {
            return formulario(model, container, erros);
        }
        try {
            containerService.salvar(container);
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
            return "redirect:/admin/containers";
        } catch (DataIntegrityViolationException e) {
            erros.put("geral", "O banco recusou os dados (verifique se o código já não está em uso).");
            return formulario(model, container, erros);
        }
        redirect.addFlashAttribute("sucesso", "Container " + container.getCodigo()
                + (novo ? " cadastrado com sucesso." : " atualizado com sucesso."));
        redirect.addFlashAttribute("destacar", container.getId());
        return "redirect:/admin/containers";
    }

    /** Inativar / ativar — alterna o status sem abrir o formulário. */
    @PostMapping("/admin/containers/status/{id}")
    public String alternarStatus(@PathVariable int id, RedirectAttributes redirect) {
        try {
            Container c = containerService.alternarStatus(id);
            redirect.addFlashAttribute("sucesso", "Container " + c.getCodigo()
                    + (c.isAtivo() ? " ativado: voltou ao catálogo e à cotação." : " inativado: saiu do catálogo e da cotação."));
            redirect.addFlashAttribute("destacar", c.getId());
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/admin/containers";
    }

    /** DELETE — exclui do banco, exceto se o container estiver em alguma cotação. */
    @PostMapping("/admin/containers/excluir/{id}")
    public String excluirContainer(@PathVariable int id, RedirectAttributes redirect) {
        try {
            containerService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Container excluído com sucesso.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/admin/containers";
    }

    /** Consulta das cotações recebidas (cliente + itens), somente leitura. */
    @GetMapping("/admin/cotacoes")
    public String listarCotacoes(Model model) {
        model.addAttribute("cotacoes", cotacaoService.listar());
        return "admin/cotacoes";
    }

    private String formulario(Model model, Container container, Map<String, String> erros) {
        model.addAttribute("container", container);
        model.addAttribute("imagens", containerService.imagensDisponiveis());
        model.addAttribute("erros", erros);
        return "admin/container-form";
    }
}
