package com.agglotek.insidesales.service.impl;

import com.agglotek.insidesales.ApiResponse;
import com.agglotek.insidesales.dao.entity.Client;
import com.agglotek.insidesales.dto.ClientNameSuggestionDTO;
import com.agglotek.insidesales.repository.ClientRepository;
import com.agglotek.insidesales.service.api.IClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ClientServiceImpl implements IClientService {

    @Autowired
    private ClientRepository clientRepository;

    public Client saveClient(Client client) {
        if (client.getArchive() == null) {
            client.setArchive(false);
        }
        return clientRepository.save(client);
    }

    public List<Client> getAllClients() {
        return clientRepository.findByArchiveFalse();
    }

    public List<Client> getArchivedClients() {
        return clientRepository.findByArchiveTrue();
    }

    public List<Client> getClientsByUserId(Integer userId) {
        return clientRepository.findByUserIdAndArchiveFalse(userId);
    }

    public List<Client> getUnassignedClients() {
        return clientRepository.findByAssignedSalesUserIdIsNullAndArchiveFalse();
    }

    public List<Client> getClientsByAssignedSalesUserId(Integer userId) {
        return clientRepository.findByAssignedSalesUserIdAndArchiveFalse(userId);
    }

    public ApiResponse editClient(Client clientData) {

        Optional<Client> optionalClient = clientRepository.findById(clientData.getClientId());
        if (!optionalClient.isPresent()) {
            return new ApiResponse(false, "Client not found");
        }

        Client existingClient = optionalClient.get();

        if (clientData.getName() != null && !clientData.getName().equals(existingClient.getName())) {
            existingClient.setName(clientData.getName());
        }
        if (clientData.getEmail() != null && !clientData.getEmail().equals(existingClient.getEmail())) {
            existingClient.setEmail(clientData.getEmail());
        }
        if (clientData.getPhoneNumber() != null && !clientData.getPhoneNumber().equals(existingClient.getPhoneNumber())) {
            existingClient.setPhoneNumber(clientData.getPhoneNumber());
        }
        if (clientData.getAlterPhoneNumber() != null && !clientData.getAlterPhoneNumber().equals(existingClient.getAlterPhoneNumber())) {
            existingClient.setAlterPhoneNumber(clientData.getAlterPhoneNumber());
        }
        if (clientData.getClientType() != null && !clientData.getClientType().equals(existingClient.getClientType())) {
            existingClient.setClientType(clientData.getClientType());
        }
        if (clientData.getTimeZone() != null && !clientData.getTimeZone().equals(existingClient.getTimeZone())) {
            existingClient.setTimeZone(clientData.getTimeZone());
        }
        if (clientData.getAvailableHrs() != null && !clientData.getAvailableHrs().equals(existingClient.getAvailableHrs())) {
            existingClient.setAvailableHrs(clientData.getAvailableHrs());
        }
        if (clientData.getOurTime() != null && !clientData.getOurTime().equals(existingClient.getOurTime())) {
            existingClient.setOurTime(clientData.getOurTime());
        }
        if (clientData.getCountry() != null && !clientData.getCountry().equals(existingClient.getCountry())) {
            existingClient.setCountry(clientData.getCountry());
        }

        if (clientData.getState() != null && !clientData.getState().equals(existingClient.getState())) {
            existingClient.setState(clientData.getState());
        }
        if (clientData.getAddress() != null && !clientData.getAddress().equals(existingClient.getAddress())) {
            existingClient.setAddress(clientData.getAddress());
        }
        if (clientData.getDetails() != null && !clientData.getDetails().equals(existingClient.getDetails())) {
            existingClient.setDetails(clientData.getDetails());
        }
        if (clientData.getStakeHolders() != null && !clientData.getStakeHolders().equals(existingClient.getStakeHolders())) {
            existingClient.setStakeHolders(clientData.getStakeHolders());
        }
        if (clientData.getDateOfEntry() != null && !clientData.getDateOfEntry().equals(existingClient.getDateOfEntry())) {
            existingClient.setDateOfEntry(clientData.getDateOfEntry());
        }

        clientRepository.save(existingClient);
        return new ApiResponse(true, "Client updated successfully!", existingClient);
    }

    public ApiResponse deleteClient(Client clientData) {

        if (clientData == null || clientData.getClientId() == null) {
            return new ApiResponse(false, "Client ID is required");
        }

        Optional<Client> optionalClient = clientRepository.findById(clientData.getClientId());
        if (!optionalClient.isPresent()) {
            return new ApiResponse(false, "Client not found");
        }

        Client existingClient = optionalClient.get();
        existingClient.setArchive(true);

        clientRepository.save(existingClient);
        return new ApiResponse(true, "Client deleted successfully!", existingClient);
    }

    @Override
    public Client getClientByProjectId(Integer projectId) {
        return clientRepository.findClientByProjectId(projectId)
                .orElseThrow(() -> new RuntimeException("Client not found for projectId: " + projectId));
    }

    public ApiResponse assignClientsToSales(Map<Integer, List<Integer>> usersToClientsMap) {
        int totalUpdated = 0;
        int totalUsers = 0;

        try {
            for (Integer userId : usersToClientsMap.keySet()) {

                List<Integer> clientIds = usersToClientsMap.get(userId);

                if (clientIds == null || clientIds.isEmpty()) continue;

                int updated = clientRepository.assignClientsToUser(userId, clientIds);
                totalUpdated += updated;
                totalUsers ++;
            }

            return new ApiResponse(true, totalUpdated + " Clients assigned successfully to " + totalUsers + " Sales persons", null);

        } catch (Exception e) {
            e.printStackTrace();
            return new ApiResponse(false, "Failed to assign clients to users!", null);
        }
    }

    public void updateClientToFabricator(Integer clientId) {
        clientRepository.markAsFabricator(clientId);
    }

    @Override
    public List<ClientNameSuggestionDTO> searchClientNames(String query) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        String queryLower = query.trim().toLowerCase(Locale.ROOT);
        String[] queryTokens = queryLower.split("\\s+");
        Set<String> trigrams = extractWordTrigrams(queryTokens);

        List<ClientNameSuggestionDTO> allClients = clientRepository.findAllClientNameSuggestions();
        Map<String, ScoredClientSuggestion> deduplicated = new LinkedHashMap<>();

        for (ClientNameSuggestionDTO client : allClients) {
            if (client.getName() == null || client.getName().trim().isEmpty()) {
                continue;
            }
            String trimmedName = client.getName().trim();
            String nameLower = trimmedName.toLowerCase(Locale.ROOT);
            ScoredClientSuggestion scored = scoreCandidate(client, trimmedName, nameLower, queryLower, queryTokens, trigrams);
            if (scored == null) {
                continue;
            }

            ScoredClientSuggestion existing = deduplicated.get(nameLower);
            if (existing == null || (!Boolean.TRUE.equals(client.getArchive()) && Boolean.TRUE.equals(existing.dto.getArchive()))) {
                deduplicated.put(nameLower, scored);
            }
        }

        return deduplicated.values().stream()
                .sorted(Comparator
                        .comparingInt((ScoredClientSuggestion s) -> s.tier)
                        .thenComparing(Comparator.comparingInt((ScoredClientSuggestion s) -> s.matchedTrigrams).reversed())
                        .thenComparing(s -> Boolean.TRUE.equals(s.dto.getArchive()))
                        .thenComparing(s -> s.dto.getName(), String.CASE_INSENSITIVE_ORDER))
                .limit(20)
                .map(s -> s.dto)
                .toList();
    }

    private Set<String> extractWordTrigrams(String[] tokens) {
        Set<String> trigrams = new LinkedHashSet<>();
        for (String token : tokens) {
            if (token.length() < 3) {
                continue;
            }
            for (int i = 0; i <= token.length() - 3; i++) {
                trigrams.add(token.substring(i, i + 3));
            }
        }
        return trigrams;
    }

    private ScoredClientSuggestion scoreCandidate(
            ClientNameSuggestionDTO original,
            String trimmedName,
            String nameLower,
            String queryLower,
            String[] queryTokens,
            Set<String> trigrams) {
        String[] nameWords = nameLower.split("\\s+");
        int matchedTrigrams = countMatchedTrigrams(nameWords, trigrams);

        int tier;
        if (nameLower.equals(queryLower)) {
            tier = 0;
        } else if (nameLower.startsWith(queryLower)) {
            tier = 1;
        } else if (nameLower.contains(queryLower)) {
            tier = 2;
        } else if (allTokensMatch(nameLower, queryTokens)) {
            tier = 3;
        } else if (matchedTrigrams > 0) {
            tier = 4;
        } else {
            return null;
        }

        ClientNameSuggestionDTO normalized = new ClientNameSuggestionDTO(
                original.getClientId(),
                trimmedName,
                Boolean.TRUE.equals(original.getArchive())
        );
        return new ScoredClientSuggestion(normalized, tier, matchedTrigrams);
    }

    private boolean allTokensMatch(String nameLower, String[] queryTokens) {
        if (queryTokens.length <= 1) {
            return false;
        }
        for (String token : queryTokens) {
            if (!token.isEmpty() && !nameLower.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private int countMatchedTrigrams(String[] nameWords, Set<String> trigrams) {
        if (trigrams.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String trigram : trigrams) {
            for (String word : nameWords) {
                if (word.contains(trigram)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private static final class ScoredClientSuggestion {
        private final ClientNameSuggestionDTO dto;
        private final int tier;
        private final int matchedTrigrams;

        private ScoredClientSuggestion(ClientNameSuggestionDTO dto, int tier, int matchedTrigrams) {
            this.dto = dto;
            this.tier = tier;
            this.matchedTrigrams = matchedTrigrams;
        }
    }
}

