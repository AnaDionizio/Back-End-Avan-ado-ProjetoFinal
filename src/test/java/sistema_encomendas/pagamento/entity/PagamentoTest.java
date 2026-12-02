package sistema_encomendas.pagamento.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static sistema_encomendas.DadosDeTeste.encomenda;
import static sistema_encomendas.DadosDeTeste.funcionario;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.shared.enums.FormaPagamento;

@DisplayName("Pagamento - regras de domínio")
class PagamentoTest {

    @Test
    @DisplayName("Registra pagamento com data preenchida automaticamente")
    void registraPagamento() {
        Pagamento pagamento = new Pagamento(new BigDecimal("50.00"), FormaPagamento.PIX, "sinal",
                encomenda(10, 3), funcionario());

        assertNotNull(pagamento.getDataPagamento());
        assertEquals(FormaPagamento.PIX, pagamento.getFormaPagamento());
    }

    @Test
    @DisplayName("Valor zero ou negativo é recusado")
    void valorZeroOuNegativoRecusado() {
        Encomenda encomenda = encomenda(10, 3);

        assertThrows(IllegalArgumentException.class, () -> new Pagamento(BigDecimal.ZERO,
                FormaPagamento.DINHEIRO, null, encomenda, funcionario()));

        Pagamento pagamento = new Pagamento(BigDecimal.TEN, FormaPagamento.DINHEIRO, null,
                encomenda, funcionario());
        assertThrows(IllegalArgumentException.class, () -> pagamento.alterarValor(new BigDecimal("-5")));
    }

    @Test
    @DisplayName("Não registra pagamento para encomenda cancelada")
    void naoRegistraParaEncomendaCancelada() {
        Encomenda encomenda = encomenda(10, 3);
        encomenda.cancelar();

        assertThrows(IllegalStateException.class, () -> new Pagamento(BigDecimal.TEN,
                FormaPagamento.PIX, null, encomenda, funcionario()));
    }
}
