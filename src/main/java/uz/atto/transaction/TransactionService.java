package uz.atto.transaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.transaction.dto.TransactionPageResponse;
import uz.atto.transaction.dto.TransactionSummary;

import java.util.UUID;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse history(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessRuleException("Sahifalash parametrlari yaroqsiz (size 1–100 bo‘lishi kerak).");
        }
        Page<TransactionRecord> result = transactionRepository.findByUserIdOrderByOccurredAtDesc(userId, PageRequest.of(page, size));
        return new TransactionPageResponse(
                result.getContent().stream().map(TransactionSummary::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }
}