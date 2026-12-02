package sistema_encomendas.historico.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import sistema_encomendas.historico.dto.HistoricoAlteracaoResponseDTO;
import sistema_encomendas.historico.service.HistoricoAlteracaoService;

/** Consulta do histórico. Não há rotas de criação ou edição: o histórico é gerado pelo sistema. */
@RestController
public class HistoricoAlteracaoController {

    private final HistoricoAlteracaoService service;

    public HistoricoAlteracaoController(HistoricoAlteracaoService service) {
        this.service = service;
    }

    @GetMapping("/encomendas/{encomendaId}/historico")
    public List<HistoricoAlteracaoResponseDTO> listarPorEncomenda(@PathVariable Long encomendaId) {
        return service.listarPorEncomenda(encomendaId);
    }
}
