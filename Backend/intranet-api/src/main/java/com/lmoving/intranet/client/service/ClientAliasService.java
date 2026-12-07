package com.lmoving.intranet.client.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lmoving.intranet.client.Client;
import com.lmoving.intranet.client.ClientAlias;
import com.lmoving.intranet.client.dto.ClientAliasDtos.*;
import com.lmoving.intranet.client.repository.ClientAliasRepository;
import com.lmoving.intranet.client.repository.ClientRepository;

@Service
public class ClientAliasService {
    private final ClientAliasRepository aliases;
    private final ClientRepository clients;
    public ClientAliasService(ClientAliasRepository aliases, ClientRepository clients) {
        this.aliases = aliases; this.clients = clients;
    }
    @Transactional(readOnly=true)
    public List<Response> list(Long clientId) {
        if (!clients.existsById(clientId)) throw new IllegalArgumentException("No se encontró el cliente.");
        return aliases.findAllByClientIdOrderByAliasAsc(clientId).stream().map(Response::from).toList();
    }
    @Transactional
    public Response create(Long clientId, Request request) {
        Client client = clients.findById(clientId).orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente."));
        String value = request.alias().trim();
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException("El alias no es válido.");
        if (normalize(client.getBusinessName()).equals(normalized) || normalize(client.getDocumentNumber()).equals(normalized))
            throw new IllegalArgumentException("Este texto ya coincide con el nombre o documento oficial del cliente.");
        boolean conflictsWithClient = clients.findAllByActiveTrueOrderByBusinessNameAsc().stream()
            .filter(other -> !other.getId().equals(clientId))
            .anyMatch(other -> normalize(other.getBusinessName()).equals(normalized)
                || normalize(other.getDocumentNumber()).equals(normalized));
        if (conflictsWithClient || aliases.findByNormalizedAlias(normalized).isPresent())
            throw new IllegalArgumentException("Este alias ya está registrado o coincide con el nombre/documento de otro cliente.");
        ClientAlias alias = new ClientAlias();
        alias.setClient(client); alias.setAlias(value); alias.setNormalizedAlias(normalized);
        return Response.from(aliases.save(alias));
    }
    @Transactional
    public Response changeStatus(Long clientId, Long id, boolean active) {
        ClientAlias alias = aliases.findById(id).orElseThrow(() -> new IllegalArgumentException("No se encontró el alias."));
        if (!alias.getClient().getId().equals(clientId))
            throw new IllegalArgumentException("El alias no pertenece al cliente indicado.");
        alias.setActive(active);
        return Response.from(alias);
    }
    public static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", " ").trim();
    }
}
