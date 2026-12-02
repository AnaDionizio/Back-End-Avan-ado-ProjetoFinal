package sistema_encomendas.encomenda.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.cliente.entity.Cliente;
import sistema_encomendas.cliente.service.ClienteService;
import sistema_encomendas.encomenda.dto.AtualizarEncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.AutorizarAlteracaoRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaResponseDTO;
import sistema_encomendas.encomenda.dto.ItemEncomendaRequestDTO;
import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.encomenda.mapper.EncomendaMapper;
import sistema_encomendas.encomenda.repository.EncomendaRepository;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.funcionario.service.FuncionarioService;
import sistema_encomendas.historico.service.HistoricoAlteracaoService;
import sistema_encomendas.pagamento.repository.PagamentoRepository;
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
    private final HistoricoAlteracaoService historicoService;
    // Repository (e não o PagamentoService) para evitar dependência circular entre os services.
    private final PagamentoRepository pagamentoRepository;

    public EncomendaService(EncomendaRepository repository,
                            EncomendaMapper mapper,
                            ClienteService clienteService,
                            FuncionarioService funcionarioService,
                            TipoEncomendaService tipoEncomendaService,
                            ProdutoService produtoService,
                            HistoricoAlteracaoService historicoService,
                            PagamentoRepository pagamentoRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.clienteService = clienteService;
        this.funcionarioService = funcionarioService;
        this.tipoEncomendaService = tipoEncomendaService;
        this.produtoService = produtoService;
        this.historicoService = historicoService;
        this.pagamentoRepository = pagamentoRepository;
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

    /**
     * Altera data de entrega e observações.
     * A entidade verifica o prazo de alteração (ou a autorização excepcional);
     * cada campo que mudar gera um registro no histórico.
     */
    @Transactional
    public EncomendaResponseDTO atualizar(Long id, AtualizarEncomendaRequestDTO dto) {
        Encomenda encomenda = obterEntidade(id);
        Funcionario funcionario = obterFuncionarioAtivo(dto.funcionarioId());
        LocalDate hoje = LocalDate.now();

        LocalDate dataAnterior = encomenda.getDataEntrega();
        String observacoesAnteriores = encomenda.getObservacoes();
        boolean mudouData = !dto.dataEntrega().equals(dataAnterior);
        boolean mudouObservacoes = !Objects.equals(dto.observacoes(), observacoesAnteriores);

        if (!mudouData && !mudouObservacoes) {
            throw new RegraDeNegocioException("Nenhuma alteração foi informada");
        }

        // Fora do prazo, a alteração só passa se houver autorização excepcional.
        boolean excepcional = !encomenda.podeSerAlterada(hoje);

        encomenda.atualizarInformacoes(dto.observacoes(), dto.dataEntrega(), hoje);

        if (mudouData) {
            historicoService.registrar("dataEntrega", String.valueOf(dataAnterior),
                    String.valueOf(dto.dataEntrega()), dto.motivo(), excepcional, encomenda, funcionario);
        }
        if (mudouObservacoes) {
            historicoService.registrar("observacoes", observacoesAnteriores,
                    dto.observacoes(), dto.motivo(), excepcional, encomenda, funcionario);
        }
        return mapper.toResponse(encomenda);
    }

    /** Libera uma única alteração depois do prazo, registrando quem autorizou e por quê. */
    @Transactional
    public EncomendaResponseDTO autorizarAlteracao(Long id, AutorizarAlteracaoRequestDTO dto) {
        Encomenda encomenda = obterEntidade(id);
        Funcionario funcionario = obterFuncionarioAtivo(dto.funcionarioId());

        if (encomenda.getStatus() == StatusEncomenda.ENTREGUE
                || encomenda.getStatus() == StatusEncomenda.CANCELADA) {
            throw new RegraDeNegocioException("Encomenda entregue ou cancelada não pode ser alterada");
        }
        if (encomenda.podeSerAlterada(LocalDate.now())) {
            throw new RegraDeNegocioException(
                    "A encomenda ainda está dentro do prazo de alteração; não é preciso autorização");
        }

        encomenda.autorizarAlteracaoExcepcional();
        historicoService.registrar("autorizacaoExcepcional", "não autorizada", "autorizada",
                dto.motivo(), true, encomenda, funcionario);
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
        garantirTotalCobrePagamentos(encomenda);
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO removerItem(Long id, Long itemId) {
        Encomenda encomenda = obterEntidade(id);
        garantirQueItemExiste(encomenda, itemId);

        encomenda.removerItem(itemId);
        garantirTotalCobrePagamentos(encomenda);
        return mapper.toResponse(encomenda);
    }

    /**
     * O valor total não pode ficar menor que o que já foi pago.
     * A exceção desfaz a transação, então a mudança no item é descartada.
     */
    private void garantirTotalCobrePagamentos(Encomenda encomenda) {
        BigDecimal totalPago = pagamentoRepository.somarValoresPorEncomenda(encomenda.getId());
        BigDecimal novoTotal = encomenda.calcularValorTotal();
        if (novoTotal.compareTo(totalPago) < 0) {
            throw new RegraDeNegocioException("O valor total da encomenda (" + novoTotal
                    + ") ficaria menor que o valor já pago (" + totalPago + ")");
        }
    }

    private Funcionario obterFuncionarioAtivo(Long funcionarioId) {
        Funcionario funcionario = funcionarioService.obterEntidade(funcionarioId);
        if (!funcionario.isAtivo()) {
            throw new RegraDeNegocioException("O funcionário informado está inativo");
        }
        return funcionario;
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
