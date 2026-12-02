package sistema_encomendas.encomenda.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.cliente.entity.Cliente;
import sistema_encomendas.cliente.service.ClienteService;
import sistema_encomendas.encomenda.dto.EncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaResponseDTO;
import sistema_encomendas.encomenda.dto.ItemEncomendaRequestDTO;
import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.encomenda.mapper.EncomendaMapper;
import sistema_encomendas.encomenda.repository.EncomendaRepository;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.funcionario.service.FuncionarioService;
import sistema_encomendas.produto.entity.Produto;
import sistema_encomendas.produto.service.ProdutoService;
import sistema_encomendas.shared.enums.StatusEncomenda;
import sistema_encomendas.shared.exception.RecursoNaoEncontradoException;
import sistema_encomendas.shared.exception.RegraDeNegocioException;
import sistema_encomendas.tipoencomenda.entity.TipoEncomenda;
import sistema_encomendas.tipoencomenda.service.TipoEncomendaService;

@Service
public class EncomendaService {

    private final EncomendaRepository repository;
    private final EncomendaMapper mapper;
    private final ClienteService clienteService;
    private final FuncionarioService funcionarioService;
    private final TipoEncomendaService tipoEncomendaService;
    private final ProdutoService produtoService;

    public EncomendaService(EncomendaRepository repository,
                            EncomendaMapper mapper,
                            ClienteService clienteService,
                            FuncionarioService funcionarioService,
                            TipoEncomendaService tipoEncomendaService,
                            ProdutoService produtoService) {
        this.repository = repository;
        this.mapper = mapper;
        this.clienteService = clienteService;
        this.funcionarioService = funcionarioService;
        this.tipoEncomendaService = tipoEncomendaService;
        this.produtoService = produtoService;
    }

    @Transactional
    public EncomendaResponseDTO registrar(EncomendaRequestDTO dto) {
        Cliente cliente = clienteService.obterEntidade(dto.clienteId());
        Funcionario funcionario = funcionarioService.obterEntidade(dto.funcionarioId());
        TipoEncomenda tipo = tipoEncomendaService.obterEntidade(dto.tipoEncomendaId());

        if (!cliente.isAtivo()) {
            throw new RegraDeNegocioException("O cliente informado está inativo");
        }
        if (!funcionario.isAtivo()) {
            throw new RegraDeNegocioException("O funcionário informado está inativo");
        }
        if (!tipo.isAtivo()) {
            throw new RegraDeNegocioException("O tipo de encomenda informado está inativo");
        }

        // As regras de criação (ex.: data de entrega) ficam no construtor da entidade.
        Encomenda encomenda = new Encomenda(
                dto.dataEntrega(),
                dto.observacoes(),
                dto.canalAtendimento(),
                cliente,
                funcionario,
                tipo);

        // Itens enviados junto com o cadastro (opcional)
        if (dto.itens() != null) {
            for (ItemEncomendaRequestDTO itemDto : dto.itens()) {
                Produto produto = produtoService.obterEntidade(itemDto.produtoId());
                encomenda.adicionarItem(produto, itemDto.quantidade());
            }
        }

        // O cascade da entidade salva os itens junto com a encomenda.
        return mapper.toResponse(repository.save(encomenda));
    }

    @Transactional(readOnly = true)
    public List<EncomendaResponseDTO> listarTodas() {
        return mapper.toResponseList(repository.findAll());
    }

    @Transactional(readOnly = true)
    public EncomendaResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(obterEntidade(id));
    }

    @Transactional
    public EncomendaResponseDTO alterarStatus(Long id, StatusEncomenda novoStatus) {
        Encomenda encomenda = obterEntidade(id);
        encomenda.alterarStatus(novoStatus);
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO cancelar(Long id) {
        Encomenda encomenda = obterEntidade(id);
        encomenda.cancelar();
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO adicionarItem(Long id, ItemEncomendaRequestDTO dto) {
        Encomenda encomenda = obterEntidade(id);
        Produto produto = produtoService.obterEntidade(dto.produtoId());

        encomenda.adicionarItem(produto, dto.quantidade());

        // Grava agora para que o novo item já volte com id na resposta.
        repository.flush();
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO alterarQuantidadeItem(Long id, Long itemId, Integer novaQuantidade) {
        Encomenda encomenda = obterEntidade(id);
        garantirQueItemExiste(encomenda, itemId);

        encomenda.alterarQuantidadeItem(itemId, novaQuantidade);
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO removerItem(Long id, Long itemId) {
        Encomenda encomenda = obterEntidade(id);
        garantirQueItemExiste(encomenda, itemId);

        encomenda.removerItem(itemId);
        return mapper.toResponse(encomenda);
    }

    /** Devolve 404 quando o item não pertence à encomenda informada. */
    private void garantirQueItemExiste(Encomenda encomenda, Long itemId) {
        boolean existe = encomenda.getItens().stream()
                .anyMatch(item -> itemId.equals(item.getId()));

        if (!existe) {
            throw new RecursoNaoEncontradoException(
                    "Item " + itemId + " não encontrado na encomenda " + encomenda.getId());
        }
    }

    /** Usado também por outros módulos (ex.: futuros PagamentoService e HistoricoService). */
    @Transactional(readOnly = true)
    public Encomenda obterEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Encomenda não encontrada: id " + id));
    }
}
