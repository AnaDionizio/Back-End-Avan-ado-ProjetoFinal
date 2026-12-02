package sistema_encomendas.produto.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Produto - regras de domínio")
class ProdutoTest {

    @Test
    @DisplayName("Produto novo começa ativo e com nome sem espaços extras")
    void produtoNovoComecaAtivo() {
        Produto produto = new Produto("  Bolo  ", "1 kg", new BigDecimal("85.00"));

        assertTrue(produto.isAtivo());
        assertEquals("Bolo", produto.getNome());
    }

    @Test
    @DisplayName("Preço negativo é recusado")
    void precoNegativoRecusado() {
        assertThrows(IllegalArgumentException.class,
                () -> new Produto("Bolo", null, new BigDecimal("-1.00")));

        Produto produto = new Produto("Bolo", null, new BigDecimal("10.00"));
        assertThrows(IllegalArgumentException.class, () -> produto.alterarPreco(new BigDecimal("-0.01")));
        assertEquals(0, produto.getPreco().compareTo(new BigDecimal("10.00")));
    }

    @Test
    @DisplayName("Desativar e reativar")
    void desativarEReativar() {
        Produto produto = new Produto("Bolo", null, BigDecimal.TEN);

        produto.desativar();
        assertFalse(produto.isAtivo());

        produto.reativar();
        assertTrue(produto.isAtivo());
    }
}
