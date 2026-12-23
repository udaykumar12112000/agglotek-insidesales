package com.agglotek.insidesales.service.impl;

import com.agglotek.insidesales.dto.ClientNameSuggestionDTO;
import com.agglotek.insidesales.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private ClientServiceImpl clientService;

    @Test
    void searchClientNames_matchesCaseInsensitiveAndThreeLetterWordFragments() {
        when(clientRepository.findAllClientNameSuggestions()).thenReturn(List.of(
                new ClientNameSuggestionDTO(1, "AggloTek Engineering", false),
                new ClientNameSuggestionDTO(2, "Global Steel Industries", false),
                new ClientNameSuggestionDTO(3, "Apex Fabricators", true),
                new ClientNameSuggestionDTO(4, "Unrelated Corp", false)
        ));

        List<ClientNameSuggestionDTO> tekResults = clientService.searchClientNames("TEK");
        assertEquals(1, tekResults.size());
        assertEquals("AggloTek Engineering", tekResults.get(0).getName());

        List<ClientNameSuggestionDTO> indResults = clientService.searchClientNames("ind");
        assertEquals(1, indResults.size());
        assertEquals("Global Steel Industries", indResults.get(0).getName());

        // 3-letter trigram matching handles minor spelling differences within words
        List<ClientNameSuggestionDTO> trigramResults = clientService.searchClientNames("aglotek");
        assertFalse(trigramResults.isEmpty());
        assertEquals("AggloTek Engineering", trigramResults.get(0).getName());
    }

    @Test
    void searchClientNames_deduplicatesAndPrefersActiveClients() {
        when(clientRepository.findAllClientNameSuggestions()).thenReturn(List.of(
                new ClientNameSuggestionDTO(1, "Acme Steel", true),
                new ClientNameSuggestionDTO(2, "acme steel", false)
        ));

        List<ClientNameSuggestionDTO> results = clientService.searchClientNames("acm");
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getClientId());
        assertFalse(Boolean.TRUE.equals(results.get(0).getArchive()));
    }

    @Test
    void searchClientNames_returnsEmptyForBlankQuery() {
        assertTrue(clientService.searchClientNames("   ").isEmpty());
        assertTrue(clientService.searchClientNames(null).isEmpty());
    }
}
