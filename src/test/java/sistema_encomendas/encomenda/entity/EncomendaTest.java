package sistema_encomendas.encomenda.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sistema_encomendas.DadosDeTeste.comId;
import static sistema_encomendas.DadosDeTeste.encomenda;
import static sistema_encomendas.DadosDeTeste.produto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import sistema_encomendas.DadosDeTeste;
import sistema_encomendas.produto.entity.Produto;
import sistema_encomendas.shared.enums.CanalAtendimento;
import sistema_encomendas.shared.enums.StatusEncomenda;

@DisplayName("Encomenda - regras de domínio")
class EncomendaTest {

    // ---------- Criação ----------

    @Test
    @DisplayName("Nova encomenda começa REGISTRADA e com valor total zero")
    void novaEncomendaComecaRegistrada() {
        Encomenda encomenda = encomenda(10, 3);

        assertEquals(StatusEncomenda.REGISTRADA, encomenda.getStatus());
        assertEquals(0, encomenda.calcularValorTotal().compareTo(BigDecimal.ZERO));
        assertTrue(encomenda.getItens().isEmpty());
    }

    @Test
    @DisplayName("Não aceita data de entrega no passado")
    void naoAceitaDataDeEntregaNoPassado() {
        assertThrows(IllegalArgumentException.class, () -> new Encomenda(
                LocalDate.now().minusDays(1), null, CanalAtendimento.TELEFONE,
                DadosDeTeste.cliente(), DadosDeTeste.funcionario(), DadosDeTeste.tipo(3)));
    }

    // ---------- Status ----------

    @Test
    @DisplayName("Status percorre a ordem completa até ENTREGUE")
    void statusSegueOrdemCompleta() {
        Encomenda encomenda = encomenda(10, 3);

        encomenda.alterarStatus(StatusEncomenda.AGUARDANDO_PRODUCAO);
        encomenda.alterarStatus(StatusEncomenda.EM_PRODUCAO);
        encomenda.alterarStatus(StatusEncomenda.EM_FINALIZACAO);
        encomenda.alterarStatus(StatusEncomenda.PRONTA);
        encomenda.alterarStatus(StatusEncomenda.ENTREGUE);

        assertEquals(StatusEncomenda.ENTREGUE, encomenda.getStatus());
    }

    @Test
    @DisplayName("Não permite pular etapas de status")
    void naoPermitePularStatus() {
        Encomenda encomenda = encomenda(10, 3);

        assertThrows(IllegalStateException.class, () -> encomenda.alterarStatus(StatusEncomenda.PRONTA));
        assertEquals(StatusEncomenda.REGISTRADA, encomenda.getStatus());
    }

    @Test
    @DisplayName("Encomenda cancelada não muda mais de status")
    void canceladaNaoMudaDeStatus() {
        Encomenda encomenda = encomenda(10, 3);
        encomenda.cancelar();

        assertEquals(StatusEncomenda.CANCELADA, encomenda.getStatus());
        assertThrows(IllegalStateException.class,
                () -> encomenda.alterarStatus(StatusEncomenda.AGUARDANDO_PRODUCAO));
        assertThrows(IllegalStateException.class, encomenda::cancelar);
    }

    @Test
    @DisplayName("Encomenda entregue não pode ser cancelada")
    void entregueNaoPodeSerCancelada() {
        Encomenda encomenda = encomenda(10, 3);
        encomenda.alterarStatus(StatusEncomenda.AGUARDANDO_PRODUCAO);
        encomenda.alterarStatus(StatusEncomenda.EM_PRODUCAO);
        encomenda.alterarStatus(StatusEncomenda.EM_FINALIZACAO);
        encomenda.alterarStatus(StatusEncomenda.PRONTA);
        encomenda.alterarStatus(StatusEncomenda.ENTREGUE);

        assertThrows(IllegalStateException.class, encomenda::cancelar);
    }

    // ---------- Itens e valor total ----------

    @Test
    @DisplayName("Valor total é a soma dos subtotais dos itens")
    void valorTotalSomaSubtotais() {
        Encomenda encomenda = encomenda(10, 3);
        encomenda.adicionarItem(produto("85.00"), 2);
        encomenda.adicionarItem(produto("1.50"), 20);

        assertEquals(0, encomenda.calcularValorTotal().compareTo(new BigDecimal("200.00")));
    }

    @Test
    @DisplayName("Item guarda o preço do momento do pedido")
    void itemGuardaPrecoDoMomentoDoPedido() {
        Encomenda encomenda = encomenda(10, 3);
        Produto bolo = produto("85.00");
        encomenda.adicionarItem(bolo, 2);

        bolo.alterarPreco(new BigDecimal("100.00"));

        assertEquals(0, encomenda.calcularValorTotal().compareTo(new BigDecimal("170.00")));
    }

    @Test
    @DisplayName("Alterar quantidade recalcula o subtotal e recusa quantidade zero")
    void alterarQuantidadeRecalculaSubtotal() {
        Encomenda encomenda = encomenda(10, 3);
        comId(encomenda.adicionarItem(produto("85.00"), 2), 1L);

        ItemEncomenda item = encomenda.alterarQuantidadeItem(1L, 3);

        assertEquals(0, item.getSubtotal().compareTo(new BigDecimal("255.00")));
        assertThrows(IllegalArgumentException.class, () -> encomenda.alterarQuantidadeItem(1L, 0));
    }

    @Test
    @DisplayName("Remover item atualiza o valor total")
    void removerItemAtualizaTotal() {
        Encomenda encomenda = encomenda(10, 3);
        comId(encomenda.adicionarItem(produto("85.00"), 2), 1L);
        comId(encomenda.adicionarItem(produto("1.50"), 20), 2L);

        encomenda.removerItem(1L);

        assertEquals(1, encomenda.getItens().size());
        assertEquals(0, encomenda.calcularValorTotal().compareTo(new BigDecimal("30.00")));
    }

    @Test
    @DisplayName("Item inexistente na encomenda é recusado")
    void itemInexistenteRecusado() {
        Encomenda encomenda = encomenda(10, 3);

        assertThrows(IllegalArgumentException.class, () -> encomenda.removerItem(99L));
    }

    @Test
    @DisplayName("Produto inativo não pode ser adicionado")
    void produtoInativoNaoPodeSerAdicionado() {
        Encomenda encomenda = encomenda(10, 3);
        Produto produto = produto("10.00");
        produto.desativar();

        assertThrows(IllegalStateException.class, () -> encomenda.adicionarItem(produto, 1));
    }

    @Test
    @DisplayName("Itens não podem ser alterados em encomenda cancelada")
    void itensBloqueadosEmEncomendaCancelada() {
        Encomenda encomenda = encomenda(10, 3);
        comId(encomenda.adicionarItem(produto("85.00"), 1), 1L);
        encomenda.cancelar();

        assertThrows(IllegalStateException.class, () -> encomenda.adicionarItem(produto("1.00"), 1));
        assertThrows(IllegalStateException.class, () -> encomenda.alterarQuantidadeItem(1L, 2));
        assertThrows(IllegalStateException.class, () -> encomenda.removerItem(1L));
    }

    // ---------- Prazo de alteração ----------

    @Test
    @DisplayName("Dentro do prazo a encomenda pode ser alterada")
    void dentroDoPrazoPodeAlterar() {
        Encomenda encomenda = encomenda(10, 3);
        LocalDate hoje = LocalDate.now();

        assertTrue(encomenda.podeSerAlterada(hoje));

        encomenda.atualizarInformacoes("Sem glúten", hoje.plusDays(12), hoje);

        assertEquals(hoje.plusDays(12), encomenda.getDataEntrega());
        assertEquals("Sem glúten", encomenda.getObservacoes());
    }

    @Test
    @DisplayName("Fora do prazo a alteração exige autorização excepcional, válida uma única vez")
    void foraDoPrazoExigeAutorizacao() {
        Encomenda encomenda = encomenda(2, 3); // entrega em 2 dias, prazo de 3 dias: já passou
        LocalDate hoje = LocalDate.now();

        assertFalse(encomenda.podeSerAlterada(hoje));
        assertThrows(IllegalStateException.class,
                () -> encomenda.atualizarInformacoes("x", hoje.plusDays(5), hoje));

        encomenda.autorizarAlteracaoExcepcional();
        encomenda.atualizarInformacoes("Nova observação", hoje.plusDays(1), hoje);
        assertEquals(hoje.plusDays(1), encomenda.getDataEntrega());

        // Continua fora do prazo e a autorização já foi usada
        assertThrows(IllegalStateException.class,
                () -> encomenda.atualizarInformacoes("De novo", hoje.plusDays(1), hoje));
    }

    @Test
    @DisplayName("Encomenda cancelada não pode ter informações alteradas")
    void canceladaNaoPodeSerAlterada() {
        Encomenda encomenda = encomenda(10, 3);
        encomenda.cancelar();
        LocalDate hoje = LocalDate.now();

        assertThrows(IllegalStateException.class,
                () -> encomenda.atualizarInformacoes("x", hoje.plusDays(12), hoje));
    }
}
