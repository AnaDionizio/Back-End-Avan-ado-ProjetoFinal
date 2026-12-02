package sistema_encomendas.tipoencomenda.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TipoEncomenda - regras de domínio")
class TipoEncomendaTest {

    @Test
    @DisplayName("Prazo de alteração negativo é recusado")
    void prazoNegativoRecusado() {
        assertThrows(IllegalArgumentException.class, () -> new TipoEncomenda("Bolo", null, -1));

        TipoEncomenda tipo = new TipoEncomenda("Bolo", null, 3);
        assertThrows(IllegalArgumentException.class, () -> tipo.alterarPrazoAlteracao(-5));
        assertEquals(3, tipo.getPrazoAlteracaoDias());
    }

    @Test
    @DisplayName("Prazo zero é permitido (alteração até o dia da entrega)")
    void prazoZeroPermitido() {
        TipoEncomenda tipo = new TipoEncomenda("Salgados", null, 0);

        assertEquals(0, tipo.getPrazoAlteracaoDias());
    }
}
