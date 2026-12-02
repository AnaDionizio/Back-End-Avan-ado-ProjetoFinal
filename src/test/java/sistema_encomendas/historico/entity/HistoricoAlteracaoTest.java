package sistema_encomendas.historico.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static sistema_encomendas.DadosDeTeste.encomenda;
import static sistema_encomendas.DadosDeTeste.funcionario;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("HistoricoAlteracao - regras de domínio")
class HistoricoAlteracaoTest {

    @Test
    @DisplayName("Registra a alteração com data automática")
    void registraAlteracao() {
        HistoricoAlteracao historico = new HistoricoAlteracao("dataEntrega", "2026-12-20", "2026-12-22",
                "  Cliente pediu  ", false, encomenda(10, 3), funcionario());

        assertNotNull(historico.getDataAlteracao());
        assertEquals("Cliente pediu", historico.getMotivo());
    }

    @Test
    @DisplayName("Motivo e campo alterado são obrigatórios")
    void motivoECampoObrigatorios() {
        assertThrows(IllegalArgumentException.class, () -> new HistoricoAlteracao("dataEntrega", "a", "b",
                "   ", false, encomenda(10, 3), funcionario()));
        assertThrows(IllegalArgumentException.class, () -> new HistoricoAlteracao(" ", "a", "b",
                "motivo", false, encomenda(10, 3), funcionario()));
    }
}
