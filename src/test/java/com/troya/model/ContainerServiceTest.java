package com.troya.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes do ContainerService: exclusão protegida, validação e a sobrecarga de listar().
 */
@ExtendWith(MockitoExtension.class)
class ContainerServiceTest {

    @Mock
    ContainerDAO containerDAO;

    @InjectMocks
    ContainerService containerService;

    @Test
    void naoExcluiContainerQueEstaEmCotacao() {
        when(containerDAO.buscarPorId(3)).thenReturn(container(3, "40' HC"));
        when(containerDAO.contarCotacoes(3)).thenReturn(2);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> containerService.excluir(3));

        assertTrue(e.getMessage().contains("não pode ser excluído"));
        verify(containerDAO, never()).excluir(anyInt());
    }

    @Test
    void excluiContainerSemCotacoes() {
        when(containerDAO.buscarPorId(5)).thenReturn(container(5, "40' RH"));
        when(containerDAO.contarCotacoes(5)).thenReturn(0);

        containerService.excluir(5);

        verify(containerDAO).excluir(5);
    }

    @Test
    void alternarStatusInativaEReativa() {
        Container c = container(4, "20' RF");
        when(containerDAO.buscarPorId(4)).thenReturn(c);

        assertEquals(Container.INATIVO, containerService.alternarStatus(4).getStatus());
        verify(containerDAO).atualizarStatus(4, Container.INATIVO);

        assertEquals(Container.ATIVO, containerService.alternarStatus(4).getStatus());
        verify(containerDAO).atualizarStatus(4, Container.ATIVO);
    }

    @Test
    void excluirInexistenteInformaErro() {
        when(containerDAO.buscarPorId(99)).thenReturn(null);
        assertThrows(IllegalStateException.class, () -> containerService.excluir(99));
    }

    @Test
    void validacaoApontaCamposObrigatorios() {
        var erros = containerService.validar(new Container());
        assertTrue(erros.keySet().containsAll(List.of("codigo", "nome", "categoria", "tamanho", "descricao", "imagem")));
    }

    @Test
    void validacaoAceitaContainerCompleto() {
        when(containerDAO.existeCodigo(anyString(), anyInt())).thenReturn(false);
        Container c = container(0, "20' DC");
        assertTrue(containerService.validar(c).isEmpty(), containerService.validar(c).toString());
    }

    @Test
    void imagensDisponiveisVemDaPastaDoProjeto() {
        assertTrue(containerService.imagensDisponiveis().contains("/img/equipment/20dc.jpg"));
    }

    /** POO — Sobrecarga: listar() e listar(String status) chamam consultas diferentes. */
    @Test
    void sobrecargaDeListar() {
        when(containerDAO.listar()).thenReturn(List.of(container(1, "20' DC"), container(2, "40' DC")));
        when(containerDAO.listar(Container.ATIVO)).thenReturn(List.of(container(1, "20' DC")));

        assertEquals(2, containerService.listar().size());
        assertEquals(1, containerService.listar(Container.ATIVO).size());
    }

    private static Container container(int id, String codigo) {
        return new Container(id, codigo, "Container " + codigo, "dry", "Dry", 20, "Descrição",
                "6,06 × 2,44 × 2,59 m", "5,90 × 2,35 × 2,39 m", "33,2 m³", "28.200 kg", "2.200 kg",
                "Uso geral", "Armazenamento", "/img/equipment/20dc.jpg", Container.ATIVO);
    }
}
