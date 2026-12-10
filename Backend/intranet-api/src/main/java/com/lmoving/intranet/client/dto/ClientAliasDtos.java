package com.lmoving.intranet.client.dto;

import java.time.LocalDateTime;
import com.lmoving.intranet.client.ClientAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ClientAliasDtos {
    private ClientAliasDtos() {}
    public record Request(@NotBlank @Size(max=200) String alias) {}
    public record Response(Long id, Long clientId, String alias, boolean active, LocalDateTime createdAt) {
        public static Response from(ClientAlias a) {
            return new Response(a.getId(), a.getClient().getId(), a.getAlias(), a.isActive(), a.getCreatedAt());
        }
    }
    public record StatusRequest(Boolean active) {}
}
