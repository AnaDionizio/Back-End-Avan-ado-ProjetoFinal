package sistema_encomendas.encomenda.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import sistema_encomendas.encomenda.dto.AlterarStatusRequestDTO;
import sistema_encomendas.encomenda.dto.AtualizarEncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.AutorizarAlteracaoRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaResponseDTO;
import sistema_encomendas.encomenda.dto.ItemEncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.QuantidadeItemRequestDTO;
import sistema_encomendas.encomenda.service.EncomendaService;

@RestController
@RequestMapping("/encomendas")
public class EncomendaController {

    private final EncomendaService service;

    public EncomendaController(EncomendaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EncomendaResponseDTO> registrar(@Valid @RequestBody EncomendaRequestDTO dto) {
        EncomendaResponseDTO criada = service.registrar(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping
    public List<EncomendaResponseDTO> listarTodas() {
        return service.listarTodas();
    }

    @GetMapping("/{id}")
    public EncomendaResponseDTO buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    /** Altera data de entrega e observações (respeitando o prazo) e registra no histórico. */
    @PutMapping("/{id}")
    public EncomendaResponseDTO atualizar(@PathVariable Long id,
                                          @Valid @RequestBody AtualizarEncomendaRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    /** Libera uma alteração depois do prazo (vale para uma única alteração). */
    @PatchMapping("/{id}/autorizar-alteracao")
    public EncomendaResponseDTO autorizarAlteracao(@PathVariable Long id,
                                                   @Valid @RequestBody AutorizarAlteracaoRequestDTO dto) {
        return service.autorizarAlteracao(id, dto);
    }

    @PatchMapping("/{id}/status")
    public EncomendaResponseDTO alterarStatus(@PathVariable Long id,
                                              @Valid @RequestBody AlterarStatusRequestDTO dto) {
        return service.alterarStatus(id, dto.status());
    }

    /** Encomendas não são excluídas: são canceladas, preservando o histórico. */
    @PatchMapping("/{id}/cancelar")
    public EncomendaResponseDTO cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    // ---------- Itens da encomenda ----------

    @PostMapping("/{id}/itens")
    public ResponseEntity<EncomendaResponseDTO> adicionarItem(@PathVariable Long id,
                                                              @Valid @RequestBody ItemEncomendaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.adicionarItem(id, dto));
    }

    @PatchMapping("/{id}/itens/{itemId}")
    public EncomendaResponseDTO alterarQuantidadeItem(@PathVariable Long id,
                                                      @PathVariable Long itemId,
                                                      @Valid @RequestBody QuantidadeItemRequestDTO dto) {
        return service.alterarQuantidadeItem(id, itemId, dto.quantidade());
    }

    @DeleteMapping("/{id}/itens/{itemId}")
    public EncomendaResponseDTO removerItem(@PathVariable Long id, @PathVariable Long itemId) {
        return service.removerItem(id, itemId);
    }
}
