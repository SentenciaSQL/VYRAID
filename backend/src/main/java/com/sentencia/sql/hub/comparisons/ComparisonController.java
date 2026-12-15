package com.sentencia.sql.hub.comparisons;

import com.sentencia.sql.hub.infrastructure.http.PageResponse;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/comparisons")
@Tag(name = "Comparisons")
public class ComparisonController {

    public record CompareRequest(UUID leftAccountId, @NotBlank String rightIdentifier, String mode) {
    }

    private final ComparisonService comparisons;
    private final PlayerComparisonRepository repository;

    public ComparisonController(ComparisonService comparisons, PlayerComparisonRepository repository) {
        this.comparisons = comparisons;
        this.repository = repository;
    }

    @PostMapping
    @Operation(summary = "Comparar métricas compatibles de un mismo videojuego")
    public PlayerComparison create(@AuthenticationPrincipal UserPrincipal principal, @RequestBody CompareRequest request) {
        return comparisons.compare(principal.id(), request.leftAccountId(), request.rightIdentifier(), request.mode());
    }

    @GetMapping
    public PageResponse<PlayerComparison> list(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(repository.findByRequesterUserIdOrderByCreatedAtDesc(
                principal.id(), PageRequest.of(page, Math.min(size, 50))));
    }
}
