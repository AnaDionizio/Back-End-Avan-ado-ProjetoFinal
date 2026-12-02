package sistema_encomendas.pagamento.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;
import sistema_encomendas.pagamento.dto.FormaPagamentoRequestDTO;
import sistema_encomendas.pagamento.dto.ObservacaoPagamentoRequestDTO;
import sistema_encomendas.pagamento.dto.PagamentoRequestDTO;
import sistema_encomendas.pagamento.dto.PagamentoResponseDTO;
import sistema_encomendas.pagamento.dto.ResumoPagamentosResponseDTO;
import sistema_encomendas.pagamento.dto.ValorPagamentoRequestDTO;
import sistema_encomendas.pagamento.service.PagamentoService;

/** Pagamentos não são excluídos: valores lançados errado são corrigidos pelos PATCH. */
@RestController
public class PagamentoController {

    private final PagamentoService service;

    public PagamentoController(PagamentoService service) {
        this.service = service;
    }

    @PostMapping("/encomendas/{encomendaId}/pagamentos")
    public ResponseEntity<PagamentoResponseDTO> registrar(@PathVariable Long encomendaId,
                                                          @Valid @RequestBody PagamentoRequestDTO dto) {
        PagamentoResponseDTO criado = service.registrar(encomendaId, dto);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/pagamentos/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    /** Valor total, total pago, saldo devedor e lista de pagamentos da encomenda. */
    @GetMapping("/encomendas/{encomendaId}/pagamentos")
    public ResumoPagamentosResponseDTO resumoDaEncomenda(@PathVariable Long encomendaId) {
        return service.resumoDaEncomenda(encomendaId);
    }

    @GetMapping("/pagamentos/{id}")
    public PagamentoResponseDTO buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PatchMapping("/pagamentos/{id}/valor")
    public PagamentoResponseDTO alterarValor(@PathVariable Long id,
                                             @Valid @RequestBody ValorPagamentoRequestDTO dto) {
        return service.alterarValor(id, dto.valor());
    }

    @PatchMapping("/pagamentos/{id}/forma")
    public PagamentoResponseDTO alterarFormaPagamento(@PathVariable Long id,
                                                      @Valid @RequestBody FormaPagamentoRequestDTO dto) {
        return service.alterarFormaPagamento(id, dto.formaPagamento());
    }

    @PatchMapping("/pagamentos/{id}/observacao")
    public PagamentoResponseDTO atualizarObservacao(@PathVariable Long id,
                                                    @Valid @RequestBody ObservacaoPagamentoRequestDTO dto) {
        return service.atualizarObservacao(id, dto.observacao());
    }
}
