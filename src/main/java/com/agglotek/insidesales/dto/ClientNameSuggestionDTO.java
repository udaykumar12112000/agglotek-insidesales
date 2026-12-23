package com.agglotek.insidesales.dto;

public class ClientNameSuggestionDTO {

    private Integer clientId;
    private String name;
    private Boolean archive;

    public ClientNameSuggestionDTO() {
    }

    public ClientNameSuggestionDTO(Integer clientId, String name, Boolean archive) {
        this.clientId = clientId;
        this.name = name;
        this.archive = archive;
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Boolean getArchive() {
        return archive;
    }

    public void setArchive(Boolean archive) {
        this.archive = archive;
    }
}
