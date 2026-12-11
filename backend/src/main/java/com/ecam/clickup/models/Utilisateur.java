package com.ecam.clickup.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
public class Utilisateur {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // PK_id

    @Email
    private String email;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String motDePasse;
    private String role;
    private String pseudo;
    private String anneeEtudes;
    
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }
    public String getMotDePasse() {
        return motDePasse;
    }
    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
    public String getRole() {
        return role;
    }
    public void setRole(String role) {
        this.role = role;
    }
    public String getPseudo(){return pseudo;}
    public void setPseudo(String pseudo) {this.pseudo = pseudo;}

    public String getAnneeEtudes() {
        return anneeEtudes;
    }

    public void setAnneeEtudes(String anneeEtudes) {
        this.anneeEtudes = anneeEtudes;
    }

}
