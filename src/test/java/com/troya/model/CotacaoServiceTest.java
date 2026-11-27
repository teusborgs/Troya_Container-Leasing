package com.troya.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes da regra de negócio da cotação (sem banco: os DAOs são simulados com Mockito).
 */
@ExtendWith(MockitoExtension.class)
class CotacaoServiceTest {

    @Mock
    CotacaoDAO cotacaoDAO;

    @Mock
    ContainerService containerService;

    @Mock
    ClienteDAO clienteDAO;

    @Spy
    @InjectMocks
    ClienteService clienteService;

    @InjectMocks
    CotacaoService cotacaoService;

    private Container ativo;
    private Container inativo;

    @BeforeEach
    void preparar() {
        cotacaoService.clienteService = clienteService;
        ativo = container(3, "40' HC", Container.ATIVO);
        inativo = container(9, "TST 01", Container.INATIVO);
    }

    @Test
    void aceitaCotacaoValidaComContainerAtivo() {
        when(containerService.buscarPorId(3)).thenReturn(ativo);
        Map<String, String> erros = cotacaoService.validar(cotacao(3, 2));
        assertTrue(erros.isEmpty(), "não deveria haver erros: " + erros);
    }

    @Test
    void recusaContainerInativo() {
        when(containerService.buscarPorId(9)).thenReturn(inativo);
        Map<String, String> erros = cotacaoService.validar(cotacao(9, 1));
        assertEquals("O container TST 01 não está disponível para cotação.", erros.get("container"));
    }

    @Test
    void recusaContainerInexistente() {
        when(containerService.buscarPorId(999)).thenReturn(null);
        Map<String, String> erros = cotacaoService.validar(cotacao(999, 1));
        assertTrue(erros.containsKey("container"));
    }

    @Test
    void recusaQuantidadeZeroOuNegativa() {
        when(containerService.buscarPorId(3)).thenReturn(ativo);
        assertEquals("A quantidade mínima é 1.", cotacaoService.validar(cotacao(3, 0)).get("quantidade"));
        assertEquals("A quantidade mínima é 1.", cotacaoService.validar(cotacao(3, -4)).get("quantidade"));
    }

    @Test
    void recusaContainerNaoSelecionado() {
        Cotacao c = cotacao(3, 1);
        c.getItens().get(0).setContainerId(null);
        assertEquals("Selecione o container de interesse.", cotacaoService.validar(c).get("container"));
    }

    @Test
    void recusaDadosDoClienteInvalidos() {
        when(containerService.buscarPorId(3)).thenReturn(ativo);
        Cotacao c = cotacao(3, 1);
        c.getCliente().setEmail("sem-arroba");
        c.getCliente().setTelefone("123");
        Map<String, String> erros = cotacaoService.validar(c);
        assertTrue(erros.containsKey("email"));
        assertTrue(erros.containsKey("telefone"));
    }

    @Test
    void registrarNaoGravaNadaQuandoInvalida() {
        when(containerService.buscarPorId(9)).thenReturn(inativo);
        assertThrows(IllegalArgumentException.class, () -> cotacaoService.registrar(cotacao(9, 1)));
        verify(clienteDAO, never()).inserir(any());
        verify(cotacaoDAO, never()).inserir(any());
    }

    @Test
    void registrarGravaClienteCotacaoEItens() {
        when(containerService.buscarPorId(3)).thenReturn(ativo);
        when(clienteDAO.buscarPorEmail("maria@empresa.com.br")).thenReturn(null);
        when(clienteDAO.inserir(any())).thenReturn(7);
        when(cotacaoDAO.inserir(any())).thenReturn(15);

        int id = cotacaoService.registrar(cotacao(3, 2));

        assertEquals(15, id);
        verify(clienteDAO).inserir(any());
        verify(cotacaoDAO).inserirItem(anyInt(), any());
    }

    @Test
    void orientacaoRegistraCotacaoSemItens() {
        when(clienteDAO.buscarPorEmail(any())).thenReturn(null);
        when(cotacaoDAO.inserir(any())).thenReturn(20);

        Cotacao c = cotacao(CotacaoItem.SEM_CONTAINER, 1);
        assertTrue(cotacaoService.validar(c).isEmpty());
        cotacaoService.registrar(c);

        verify(cotacaoDAO, times(1)).inserir(any());
        verify(cotacaoDAO, never()).inserirItem(anyInt(), any());
    }

    @Test
    void clienteComMesmoEmailEReaproveitado() {
        when(containerService.buscarPorId(3)).thenReturn(ativo);
        when(clienteDAO.buscarPorEmail("maria@empresa.com.br"))
                .thenReturn(new Cliente(7, "Maria", "Empresa", "maria@empresa.com.br", "11987654321"));
        when(cotacaoDAO.inserir(any())).thenReturn(16);

        Cotacao c = cotacao(3, 1);
        cotacaoService.registrar(c);

        assertEquals(7, c.getCliente().getId());
        verify(clienteDAO, never()).inserir(any());
        verify(clienteDAO).atualizar(any());
        assertFalse(c.getItens().isEmpty());
    }

    /* ---------- dados de apoio ---------- */

    private static Cotacao cotacao(int containerId, int quantidade) {
        Cotacao c = new Cotacao();
        c.getCliente().setNome("Maria Silva");
        c.getCliente().setEmpresa("Empresa");
        c.getCliente().setEmail("maria@empresa.com.br");
        c.getCliente().setTelefone("(11) 98765-4321");
        c.getItens().get(0).setContainerId(containerId);
        c.getItens().get(0).setQuantidade(quantidade);
        c.setLocalEntrega("Campinas / SP");
        c.setMensagem("");
        return c;
    }

    private static Container container(int id, String codigo, String status) {
        return new Container(id, codigo, "Container " + codigo, "dry", "Dry", 40, "Descrição",
                "-", "-", "-", "-", "-", "-", "", "/img/equipment/40hc.jpg", status);
    }
}
