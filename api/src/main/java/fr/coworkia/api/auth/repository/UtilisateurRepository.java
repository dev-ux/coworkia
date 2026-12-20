package fr.coworkia.api.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import fr.coworkia.api.auth.domain.Utilisateur;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    /** Recherche insensible à la casse, qui s'appuie sur l'index unique lower(email). */
    @Query("select u from Utilisateur u where lower(u.email) = lower(:email)")
    Optional<Utilisateur> findByEmail(String email);
}
